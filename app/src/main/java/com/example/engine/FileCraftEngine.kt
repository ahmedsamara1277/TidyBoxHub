package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.model.DryRunAction
import com.example.model.DryRunActionType
import com.example.model.DryRunPlan
import com.example.model.ImageSimilarityThreshold
import com.example.model.LogLevel
import com.example.model.PdfExtractResult
import com.example.model.PickedPdfFile
import com.example.model.PickedSourceFile
import com.example.model.SafFileItem
import com.example.model.SimilarImageCandidate
import com.example.model.SimilarImageGroup
import com.example.model.SortingRule
import com.example.model.UndoBatch
import com.example.model.UndoMoveEntry
import com.example.model.UnmatchedPolicy
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FileCraftEngine(private val context: Context) {

    val saf = SafFileSystem(context)

    @Volatile
    private var pdfBoxInitialized = false

    private fun ensurePdfBox() {
        if (!pdfBoxInitialized) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfBoxInitialized = true
        }
    }

    private fun nowStamp(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    companion object {
        val LEGAL_KEYWORDS = listOf(
            "حكم", "طعن", "قضية", "استئناف", "نقض", "دعوى",
            "عقد", "هوية", "جواز", "توكيل", "مذكرة"
        )
        val MEDIA_EXTENSIONS = setOf(
            ".jpg", ".jpeg", ".png", ".webp", ".heic", ".bmp", ".tif", ".tiff", ".mp4", ".mp3", ".wav"
        )
        val IMAGE_EXTENSIONS = setOf(
            ".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif", ".heic", ".heif", ".tif", ".tiff"
        )

        data class HashedImageSample(
            val file: SafFileItem,
            val dHash: Long,
            val width: Int,
            val height: Int
        )

        fun isImageFile(name: String, mimeType: String): Boolean {
            if (mimeType.startsWith("image/", ignoreCase = true)) return true
            val dotIdx = name.lastIndexOf('.')
            val ext = if (dotIdx >= 0) name.substring(dotIdx).lowercase() else ""
            return ext in IMAGE_EXTENSIONS
        }

        fun clusterSimilarImages(
            samples: List<HashedImageSample>,
            threshold: ImageSimilarityThreshold
        ): List<SimilarImageGroup> {
            if (samples.size < 2) return emptyList()
            // Sort highest-resolution & largest file first so each cluster chooses the best anchor
            val ordered = samples.sortedWith(
                compareByDescending<HashedImageSample> { it.width.toLong() * it.height.toLong() }
                    .thenByDescending { it.file.sizeBytes }
                    .thenBy { it.file.relativePath.length }
                    .thenBy { it.file.relativePath }
            )
            val assigned = BooleanArray(ordered.size)
            val groups = mutableListOf<SimilarImageGroup>()
            val maxDist = threshold.maxHammingDistance

            for (i in ordered.indices) {
                if (assigned[i]) continue
                val anchor = ordered[i]
                val members = mutableListOf<HashedImageSample>()
                for (j in i until ordered.size) {
                    if (assigned[j]) continue
                    val candidate = ordered[j]
                    val dist = HashingEngine.hammingDistance(anchor.dHash, candidate.dHash)
                    if (dist <= maxDist) {
                        assigned[j] = true
                        members.add(candidate)
                    }
                }
                if (members.size > 1) {
                    val candidates = members.mapIndexed { idx, sample ->
                        val simPct = HashingEngine.similarityPercent(anchor.dHash, sample.dHash)
                        SimilarImageCandidate(
                            file = sample.file,
                            dHash = sample.dHash,
                            width = sample.width,
                            height = sample.height,
                            similarityPercent = simPct,
                            isBestOriginal = idx == 0,
                            selectedForDeletion = idx != 0
                        )
                    }
                    groups.add(SimilarImageGroup(items = candidates))
                } else {
                    assigned[i] = true
                }
            }
            return groups
        }
    }

    // =========================================================================
    // 1. MULTI-STAGE DEDUPLICATION (Size -> Partial Hash -> Full Content Hash)
    // =========================================================================
    suspend fun scanDuplicatesPlan(
        rootUris: List<Uri>,
        pickedFiles: List<PickedSourceFile> = emptyList(),
        recursive: Boolean,
        isCancelled: () -> Boolean,
        onProgress: (Float?, String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): Pair<List<SafFileItem>, Long> = coroutineScope {
        onLog(LogLevel.INFO, "[+] بدء فحص التكرارات عبر ${rootUris.size} مجلد و ${pickedFiles.size} ملف محدد...")
        val allFiles = mutableListOf<SafFileItem>()
        for (uri in rootUris) {
            if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L
            onLog(LogLevel.INFO, "    • ${saf.getTreeDisplayName(uri)}")
            val scanned = saf.scanFiles(uri, recursive, isCancelled) { count ->
                onLog(LogLevel.PROGRESS, "[…] مسح الملفات: $count ملف...")
            }
            allFiles.addAll(scanned)
        }
        for (picked in pickedFiles) {
            if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L
            val resolvedSize = if (picked.sizeBytes > 0L) picked.sizeBytes
            else saf.getSingleDocumentMetaWithMime(Uri.parse(picked.uriString)).second
            allFiles.add(
                SafFileItem(
                    treeUriString = "",
                    documentId = picked.uriString,
                    parentDocumentId = "",
                    name = picked.displayName,
                    relativePath = "Picked/${picked.displayName}",
                    sizeBytes = resolvedSize,
                    mimeType = picked.mimeType
                )
            )
        }
        onLog(LogLevel.SUCCESS, "[✓] تم مسح ${allFiles.size} ملف.")
        if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L

        // Stage 1: Group by file size (> 0)
        val sizeGroups = allFiles.filter { it.sizeBytes > 0 }.groupBy { it.sizeBytes }
        val candidates = sizeGroups.values.filter { it.size > 1 }.flatten()
        if (candidates.isEmpty()) {
            onLog(LogLevel.SUCCESS, "[✓] لا توجد أي ملفات مكررة (لا يوجد ملفان بنفس الحجم).")
            return@coroutineScope emptyList<SafFileItem>() to 0L
        }

        // Stage 2: Parallel partial hash (first 8KB + size)
        onLog(LogLevel.PROGRESS, "[…] البصمة السريعة لـ ${candidates.size} مرشح محتمل...")
        val semaphore = Semaphore(4)
        var donePartial = 0
        val partialPairs = candidates.map { item ->
            async(Dispatchers.IO) {
                if (isCancelled()) return@async item to null
                semaphore.withPermit {
                    val stream = if (item.treeUriString.isBlank()) {
                        saf.openDirectInputStream(Uri.parse(item.documentId))
                    } else {
                        saf.openInputStream(Uri.parse(item.treeUriString), item.documentId)
                    }
                    val hash = stream?.use { HashingEngine.partialHash(it, item.sizeBytes) }
                    donePartial++
                    if (donePartial % 100 == 0 || donePartial == candidates.size) {
                        onProgress(0.4f * donePartial / candidates.size, "[…] بصمة سريعة: $donePartial/${candidates.size}")
                    }
                    item to hash
                }
            }
        }.awaitAll()

        if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L

        val fullCandidates = partialPairs
            .filter { it.second != null }
            .groupBy { it.second!! }
            .values
            .filter { it.size > 1 }
            .flatten()
            .map { it.first }

        if (fullCandidates.isEmpty()) {
            onLog(LogLevel.SUCCESS, "[✓] لا توجد مكررات حقيقية (المرشحون اختلفوا في المحتوى).")
            return@coroutineScope emptyList<SafFileItem>() to 0L
        }

        // Stage 3: Parallel full content hash (SHA-256)
        onLog(LogLevel.PROGRESS, "[…] البصمة الكاملة للمحتوى لـ ${fullCandidates.size} ملف...")
        var doneFull = 0
        val fullPairs = fullCandidates.map { item ->
            async(Dispatchers.IO) {
                if (isCancelled()) return@async item to null
                semaphore.withPermit {
                    val stream = if (item.treeUriString.isBlank()) {
                        saf.openDirectInputStream(Uri.parse(item.documentId))
                    } else {
                        saf.openInputStream(Uri.parse(item.treeUriString), item.documentId)
                    }
                    val hash = stream?.use { HashingEngine.fullContentHash(it, isCancelled) }
                    doneFull++
                    if (doneFull % 50 == 0 || doneFull == fullCandidates.size) {
                        onProgress(0.4f + 0.5f * doneFull / fullCandidates.size, "[…] بصمة كاملة: $doneFull/${fullCandidates.size}")
                    }
                    item to hash
                }
            }
        }.awaitAll()

        if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L

        val duplicatesToDelete = mutableListOf<SafFileItem>()
        var reclaimBytes = 0L
        fullPairs.filter { it.second != null }
            .groupBy { it.second!! }
            .values
            .filter { it.size > 1 }
            .forEach { group ->
                val sorted = group.map { it.first }
                    .sortedWith(compareBy({ it.treeUriString.isBlank() }, { it.relativePath.length }, { it.relativePath }))
                sorted.drop(1).forEach { dup ->
                    duplicatesToDelete.add(dup)
                    reclaimBytes += dup.sizeBytes
                }
            }

        onProgress(1f, "")
        return@coroutineScope duplicatesToDelete to reclaimBytes
    }

    fun executeDeduplication(
        rootUris: List<Uri>,
        duplicates: List<SafFileItem>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ) {
        var deletedCount = 0
        var reclaimedBytes = 0L
        var readOnlySkipped = 0
        for (dup in duplicates) {
            if (isCancelled()) break
            val ok = if (dup.treeUriString.isBlank()) {
                saf.deleteDirectUri(Uri.parse(dup.documentId))
            } else {
                saf.deleteFile(Uri.parse(dup.treeUriString), dup.documentId)
            }
            if (ok) {
                deletedCount++
                reclaimedBytes += dup.sizeBytes
                onLog(LogLevel.WARN, "[-] تم حذف المكرر: ${dup.name}")
            } else {
                if (dup.treeUriString.isBlank()) {
                    readOnlySkipped++
                    onLog(LogLevel.WARN, "[!] ${dup.name} محمي للقراءة فقط من منتقي الصور.")
                } else {
                    onLog(LogLevel.ERROR, "[!] تعذر حذف: ${dup.name}")
                }
            }
        }
        val savedMb = reclaimedBytes / (1024.0 * 1024.0)
        onLog(
            LogLevel.SUCCESS,
            "[🎉] اكتملت إزالة التكرارات: حذف $deletedCount ملف وتوفير ${String.format(Locale.US, "%.2f", savedMb)} MB."
        )
        if (readOnlySkipped > 0) {
            onLog(
                LogLevel.INFO,
                "[💡] تم تخطي $readOnlySkipped عنصر محمي؛ أضف مجلد Pictures أو DCIM عبر الاختصارات لتفعيل الحذف المباشر."
            )
        }
        if (autoCleanEmpty && !isCancelled()) {
            var emptyRemoved = 0
            rootUris.forEach { uri ->
                emptyRemoved += saf.deleteEmptySubdirectories(uri, emptySet(), isCancelled)
            }
            if (emptyRemoved > 0) {
                onLog(LogLevel.INFO, "[🧹] تم حذف $emptyRemoved مجلد فارغ بعد إزالة المكررات.")
            }
        }
    }

    // =========================================================================
    // 1B. PERCEPTUAL SIMILAR IMAGES DETECTION (dHash 64-bit + Hamming Distance)
    // =========================================================================
    suspend fun scanSimilarImagesPlan(
        rootUris: List<Uri>,
        pickedFiles: List<PickedSourceFile> = emptyList(),
        recursive: Boolean,
        threshold: ImageSimilarityThreshold,
        isCancelled: () -> Boolean,
        onProgress: (Float?, String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): List<SimilarImageGroup> = coroutineScope {
        onLog(
            LogLevel.INFO,
            "[🖼️] بدء فحص الصور المتشابهة بصريًا (${threshold.minPercent}%+) عبر ${rootUris.size} مجلد و ${pickedFiles.size} ملف..."
        )
        val imageFiles = mutableListOf<SafFileItem>()
        for (uri in rootUris) {
            if (isCancelled()) return@coroutineScope emptyList()
            onLog(LogLevel.INFO, "    • ${saf.getTreeDisplayName(uri)}")
            val scanned = saf.scanFiles(uri, recursive, isCancelled) { count ->
                onLog(LogLevel.PROGRESS, "[…] مسح الملفات: $count ملف...")
            }
            imageFiles.addAll(scanned.filter { it.sizeBytes > 0 && isImageFile(it.name, it.mimeType) })
        }
        for (picked in pickedFiles) {
            if (isCancelled()) return@coroutineScope emptyList()
            if (picked.isPhotoPicker || isImageFile(picked.displayName, picked.mimeType)) {
                val resolvedSize = if (picked.sizeBytes > 0L) picked.sizeBytes
                else saf.getSingleDocumentMetaWithMime(Uri.parse(picked.uriString)).second
                imageFiles.add(
                    SafFileItem(
                        treeUriString = "",
                        documentId = picked.uriString,
                        parentDocumentId = "",
                        name = picked.displayName,
                        relativePath = "Picked/${picked.displayName}",
                        sizeBytes = resolvedSize,
                        mimeType = picked.mimeType.ifBlank { "image/*" }
                    )
                )
            }
        }

        if (isCancelled()) return@coroutineScope emptyList()
        if (imageFiles.size < 2) {
            onLog(LogLevel.SUCCESS, "[✓] تم العثور على ${imageFiles.size} صورة فقط — لا توجد صور كافية للمقارنة.")
            return@coroutineScope emptyList()
        }

        onLog(LogLevel.PROGRESS, "[…] حساب البصمة الإدراكية (dHash) لـ ${imageFiles.size} صورة...")
        val semaphore = Semaphore(4)
        var done = 0
        val samples = imageFiles.map { item ->
            async(Dispatchers.IO) {
                if (isCancelled()) return@async null
                semaphore.withPermit {
                    val decoded = if (item.treeUriString.isBlank()) {
                        saf.decodeImageBoundsAndDHashDirect(Uri.parse(item.documentId))
                    } else {
                        saf.decodeImageBoundsAndDHash(Uri.parse(item.treeUriString), item.documentId)
                    }
                    done++
                    if (done % 25 == 0 || done == imageFiles.size) {
                        onProgress(0.85f * done / imageFiles.size, "[…] تحليل الصور: $done/${imageFiles.size}")
                    }
                    decoded?.let { (dHash, w, h) ->
                        HashedImageSample(file = item, dHash = dHash, width = w, height = h)
                    }
                }
            }
        }.awaitAll().filterNotNull()

        if (isCancelled()) return@coroutineScope emptyList()

        onProgress(0.92f, "[…] تجميع الصور المتشابهة...")
        val groups = clusterSimilarImages(samples, threshold)
        onProgress(1f, "")
        if (groups.isEmpty()) {
            onLog(LogLevel.SUCCESS, "[✓] لم يتم العثور على صور متشابهة عند عتبة ${threshold.minPercent}%.")
        } else {
            val totalDupCandidates = groups.sumOf { g -> g.items.count { it.selectedForDeletion } }
            onLog(
                LogLevel.SUCCESS,
                "[✓] تم اكتشاف ${groups.size} مجموعة صور متشابهة ($totalDupCandidates صورة مرشحة للحذف)."
            )
        }
        return@coroutineScope groups
    }

    // =========================================================================
    // 2. SMART CATEGORIZATION (Legal_and_IDs, Media_and_Scans, General_Files)
    // =========================================================================
    fun planSmartSort(
        rootUris: List<Uri>,
        pickedFiles: List<PickedSourceFile> = emptyList(),
        recursive: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): List<Pair<SafFileItem, String>> {
        val plan = mutableListOf<Pair<SafFileItem, String>>()
        val targetFolders = setOf("Legal_and_IDs", "Media_and_Scans", "General_Files")
        fun classify(name: String, mimeType: String, isPhotoPicker: Boolean): String {
            val lowerName = name.lowercase()
            val dotIdx = lowerName.lastIndexOf('.')
            val ext = if (dotIdx >= 0) lowerName.substring(dotIdx) else ""
            return when {
                LEGAL_KEYWORDS.any { lowerName.contains(it) } -> "Legal_and_IDs"
                isPhotoPicker || mimeType.startsWith("image/", true) || mimeType.startsWith("video/", true) ||
                    MEDIA_EXTENSIONS.contains(ext) ||
                    lowerName.contains("scan") ||
                    lowerName.contains("صورة") -> "Media_and_Scans"
                else -> "General_Files"
            }
        }
        for (uri in rootUris) {
            if (isCancelled()) break
            val rootName = saf.getTreeDisplayName(uri)
            val files = saf.scanFiles(uri, recursive, isCancelled)
            for (file in files) {
                if (isCancelled()) break
                // Skip files already inside target category folders
                val relAfterRoot = file.relativePath.removePrefix("$rootName/")
                val topSeg = relAfterRoot.substringBefore('/')
                if (relAfterRoot.contains('/') && targetFolders.contains(topSeg)) {
                    continue
                }
                plan.add(file to classify(file.name, file.mimeType, false))
            }
        }
        val destTree = rootUris.firstOrNull()?.toString().orEmpty()
        if (destTree.isNotEmpty()) {
            for (picked in pickedFiles) {
                if (isCancelled()) break
                val item = SafFileItem(
                    treeUriString = destTree,
                    documentId = picked.uriString,
                    parentDocumentId = "", // marker: direct picked URI
                    name = picked.displayName,
                    relativePath = "Picked/${picked.displayName}",
                    sizeBytes = picked.sizeBytes,
                    mimeType = picked.mimeType
                )
                plan.add(item to classify(picked.displayName, picked.mimeType, picked.isPhotoPicker))
            }
        }
        onLog(LogLevel.INFO, "[✓] تم تحليل ${plan.size} ملف للفرز الذكي.")
        return plan
    }

    fun executeMovesWithUndo(
        operationName: String,
        rootUris: List<Uri>,
        plannedMoves: List<Pair<SafFileItem, String>>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): UndoBatch? {
        val createdTargetDocIds = mutableMapOf<Pair<String, String>, String>()
        val undoEntries = mutableListOf<UndoMoveEntry>()
        var movedCount = 0

        for ((file, targetFolderName) in plannedMoves) {
            if (isCancelled()) break
            val treeUri = Uri.parse(file.treeUriString)
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val key = file.treeUriString to targetFolderName
            val dstParentDocId = createdTargetDocIds.getOrPut(key) {
                saf.findOrCreateSubfolder(treeUri, rootDocId, targetFolderName) ?: ""
            }
            if (dstParentDocId.isEmpty()) {
                onLog(LogLevel.ERROR, "[!] تعذر إنشاء مجلد الهدف: $targetFolderName")
                continue
            }
            if (file.parentDocumentId == dstParentDocId) continue

            val desiredName = saf.resolveCollisionFreeName(
                treeUri = treeUri,
                dstParentDocId = dstParentDocId,
                originalName = file.name,
                uniqueKey = file.relativePath
            )
            if (file.parentDocumentId.isEmpty()) {
                val srcUri = Uri.parse(file.documentId)
                val copied = saf.copyDirectUriToFolder(srcUri, treeUri, dstParentDocId, desiredName, file.mimeType)
                if (copied) {
                    movedCount++
                    saf.deleteDirectUri(srcUri)
                } else {
                    onLog(LogLevel.ERROR, "[!] تعذر فرز الملف المحدد: ${file.name}")
                }
            } else {
                val ok = saf.moveFile(
                    treeUri = treeUri,
                    fileDocId = file.documentId,
                    srcParentDocId = file.parentDocumentId,
                    dstParentDocId = dstParentDocId,
                    currentName = file.name,
                    desiredName = desiredName,
                    mimeType = file.mimeType
                )
                if (ok) {
                    movedCount++
                    undoEntries.add(
                        UndoMoveEntry(
                            treeUriString = file.treeUriString,
                            currentParentDocId = dstParentDocId,
                            originalParentDocId = file.parentDocumentId,
                            originalName = file.name,
                            currentName = desiredName
                        )
                    )
                } else {
                    onLog(LogLevel.ERROR, "[!] خطأ في نقل ${file.name}")
                }
            }
        }

        onLog(LogLevel.SUCCESS, "[✓] تم نقل $movedCount ملف بنجاح ($operationName).")

        if (autoCleanEmpty && !isCancelled()) {
            val keepIds = createdTargetDocIds.values.toSet()
            var removed = 0
            rootUris.forEach { uri ->
                removed += saf.deleteEmptySubdirectories(uri, keepIds, isCancelled)
            }
            if (removed > 0) {
                onLog(LogLevel.INFO, "[🧹] تم حذف $removed مجلد فارغ.")
            }
        }

        return if (undoEntries.isNotEmpty()) {
            UndoBatch(
                timestampLabel = nowStamp(),
                operationName = operationName,
                entries = undoEntries
            )
        } else null
    }

    // =========================================================================
    // 3. PDF PROCESSING (Merge per subfolder + Extract Text to UTF-8 TXT)
    // =========================================================================
    fun planPdfMerge(
        rootUris: List<Uri>,
        recursive: Boolean,
        isCancelled: () -> Boolean
    ): List<Triple<Uri, SafDirNode, List<SafFileItem>>> {
        val groups = mutableListOf<Triple<Uri, SafDirNode, List<SafFileItem>>>()
        for (uri in rootUris) {
            if (isCancelled()) break
            val dirs = saf.scanDirectoriesBottomUp(uri, recursive, isCancelled)
            for (dir in dirs) {
                if (isCancelled()) break
                val children = saf.listImmediateChildren(uri, dir.documentId)
                val pdfs = children
                    .filter { (_, name, meta) ->
                        !meta.third &&
                            name.lowercase().endsWith(".pdf") &&
                            !name.endsWith("_مدمج.pdf")
                    }
                    .sortedBy { it.second.lowercase() }
                    .map { (docId, name, meta) ->
                        SafFileItem(
                            treeUriString = uri.toString(),
                            documentId = docId,
                            parentDocumentId = dir.documentId,
                            name = name,
                            relativePath = "${dir.relativePath}/$name",
                            sizeBytes = meta.second,
                            mimeType = meta.first
                        )
                    }
                if (pdfs.size > 1) {
                    groups.add(Triple(uri, dir, pdfs))
                }
            }
        }
        return groups
    }

    fun executePdfMerge(
        rootUris: List<Uri>,
        groups: List<Triple<Uri, SafDirNode, List<SafFileItem>>>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ) {
        ensurePdfBox()
        var mergedCount = 0
        for ((treeUri, dir, pdfs) in groups) {
            if (isCancelled()) break
            val mergedName = "${dir.name}_مدمج.pdf"
            val tempOut = File.createTempFile("filecraft_merge_", ".pdf", context.cacheDir)
            try {
                val merger = PDFMergerUtility()
                merger.destinationFileName = tempOut.absolutePath
                val tempInputs = mutableListOf<File>()
                try {
                    for (pdf in pdfs) {
                        if (isCancelled()) break
                        val tmpIn = File.createTempFile("filecraft_src_", ".pdf", context.cacheDir)
                        saf.openInputStream(treeUri, pdf.documentId)?.use { input ->
                            tmpIn.outputStream().use { out -> input.copyTo(out) }
                        }
                        tempInputs.add(tmpIn)
                        merger.addSource(tmpIn)
                    }
                    if (!isCancelled()) {
                        merger.mergeDocuments(null)
                        val written = saf.createNewFileAndWrite(
                            treeUri = treeUri,
                            parentDocId = dir.documentId,
                            mimeType = "application/pdf",
                            displayName = mergedName
                        ) { out ->
                            tempOut.inputStream().use { inp -> inp.copyTo(out) }
                        }
                        if (written) {
                            mergedCount++
                            onLog(LogLevel.SUCCESS, "[✓] تم إنشاء ملف مدمج: $mergedName (${pdfs.size} ملفات)")
                        } else {
                            onLog(LogLevel.ERROR, "[!] تعذر حفظ الملف المدمج: $mergedName")
                        }
                    }
                } finally {
                    tempInputs.forEach { it.delete() }
                }
            } catch (e: Exception) {
                onLog(LogLevel.ERROR, "[!] خطأ أثناء دمج $mergedName: ${e.message}")
            } finally {
                tempOut.delete()
            }
        }
        onLog(LogLevel.SUCCESS, "[🎉] اكتمل دمج الـ PDF: $mergedCount ملف مجمع.")
        if (autoCleanEmpty && !isCancelled()) {
            var removed = 0
            rootUris.forEach { removed += saf.deleteEmptySubdirectories(it, emptySet(), isCancelled) }
            if (removed > 0) onLog(LogLevel.INFO, "[🧹] تم حذف $removed مجلد فارغ.")
        }
    }

    fun planPdfToTxt(
        rootUris: List<Uri>,
        recursive: Boolean,
        isCancelled: () -> Boolean
    ): List<SafFileItem> {
        val pdfs = mutableListOf<SafFileItem>()
        for (uri in rootUris) {
            if (isCancelled()) break
            val files = saf.scanFiles(uri, recursive, isCancelled)
            pdfs.addAll(files.filter { it.name.lowercase().endsWith(".pdf") })
        }
        return pdfs
    }

    fun executePdfToTxt(
        rootUris: List<Uri>,
        pdfs: List<SafFileItem>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ) {
        ensurePdfBox()
        var converted = 0
        val stripper = PDFTextStripper()
        for (pdf in pdfs) {
            if (isCancelled()) break
            val treeUri = Uri.parse(pdf.treeUriString)
            val txtName = pdf.name.substringBeforeLast('.') + ".txt"
            try {
                val extractedText = saf.openInputStream(treeUri, pdf.documentId)?.use { input ->
                    PDDocument.load(input).use { doc ->
                        stripper.getText(doc)
                    }
                } ?: ""
                val written = saf.createNewFileAndWrite(
                    treeUri = treeUri,
                    parentDocId = pdf.parentDocumentId,
                    mimeType = "text/plain",
                    displayName = txtName
                ) { out ->
                    out.write(extractedText.toByteArray(Charsets.UTF_8))
                }
                if (written) {
                    converted++
                    onLog(LogLevel.SUCCESS, "[✓] تم استخراج النص: $txtName")
                } else {
                    onLog(LogLevel.ERROR, "[!] تعذر كتابة: $txtName")
                }
            } catch (e: Exception) {
                onLog(LogLevel.ERROR, "[!] تعذر تحويل ${pdf.name}: ${e.message}")
            }
        }
        onLog(LogLevel.SUCCESS, "[✓] اكتمل استخراج النصوص: تم تحويل $converted ملف PDF إلى TXT.")
        if (autoCleanEmpty && !isCancelled()) {
            var removed = 0
            rootUris.forEach { removed += saf.deleteEmptySubdirectories(it, emptySet(), isCancelled) }
            if (removed > 0) onLog(LogLevel.INFO, "[🧹] تم حذف $removed مجلد فارغ.")
        }
    }

    // =========================================================================
    // 3B. INDIVIDUAL / PICKED PDF FILES PROCESSING (Single or Multiple PDFs)
    // =========================================================================
    fun extractSinglePickedPdfs(
        pickedPdfs: List<PickedPdfFile>,
        isCancelled: () -> Boolean,
        onProgress: (Float?, String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): List<PdfExtractResult> {
        ensurePdfBox()
        val results = mutableListOf<PdfExtractResult>()
        val stripper = PDFTextStripper()
        val total = pickedPdfs.size
        for ((idx, picked) in pickedPdfs.withIndex()) {
            if (isCancelled()) break
            onProgress(
                (idx + 0.5f) / total.coerceAtLeast(1),
                "[…] استخراج النص: ${picked.displayName} (${idx + 1}/$total)"
            )
            val uri = Uri.parse(picked.uriString)
            try {
                var pageCount = 0
                val text = saf.openDirectInputStream(uri)?.use { input ->
                    PDDocument.load(input).use { doc ->
                        pageCount = doc.numberOfPages
                        stripper.getText(doc)
                    }
                } ?: ""
                val txtName = picked.displayName.substringBeforeLast('.') + ".txt"
                if (text.isBlank()) {
                    onLog(
                        LogLevel.WARN,
                        "[!] الملف ${picked.displayName} لا يحتوي على طبقة نصية (قد يكون صورة ممسوحة ضوئيًا)."
                    )
                } else {
                    onLog(
                        LogLevel.SUCCESS,
                        "[✓] تم استخراج ${text.length} حرف ($pageCount صفحة) من ${picked.displayName}"
                    )
                }
                results.add(
                    PdfExtractResult(
                        sourceUriString = picked.uriString,
                        sourceName = picked.displayName,
                        suggestedTxtName = txtName,
                        pageCount = pageCount,
                        text = text
                    )
                )
            } catch (e: Exception) {
                onLog(LogLevel.ERROR, "[!] تعذر قراءة ${picked.displayName}: ${e.message}")
            }
        }
        onProgress(1f, "")
        return results
    }

    fun mergePickedPdfsToTemp(
        pickedPdfs: List<PickedPdfFile>,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): File? {
        if (pickedPdfs.size < 2) return null
        ensurePdfBox()
        val tempOut = File.createTempFile("filecraft_picked_merge_", ".pdf", context.cacheDir)
        val tempInputs = mutableListOf<File>()
        return try {
            val merger = PDFMergerUtility()
            merger.destinationFileName = tempOut.absolutePath
            for (pdf in pickedPdfs) {
                if (isCancelled()) break
                val tmpIn = File.createTempFile("filecraft_picked_src_", ".pdf", context.cacheDir)
                val copied = saf.openDirectInputStream(Uri.parse(pdf.uriString))?.use { input ->
                    tmpIn.outputStream().use { out -> input.copyTo(out) }
                    true
                } ?: false
                if (copied) {
                    tempInputs.add(tmpIn)
                    merger.addSource(tmpIn)
                } else {
                    tmpIn.delete()
                    onLog(LogLevel.ERROR, "[!] تعذر قراءة ${pdf.displayName}")
                }
            }
            if (isCancelled() || tempInputs.size < 2) {
                tempOut.delete()
                null
            } else {
                merger.mergeDocuments(null)
                onLog(LogLevel.SUCCESS, "[✓] تم دمج ${tempInputs.size} ملف PDF محليًا — جاهز للحفظ.")
                tempOut
            }
        } catch (e: Exception) {
            tempOut.delete()
            onLog(LogLevel.ERROR, "[!] تعذر دمج الملفات المحددة: ${e.message}")
            null
        } finally {
            tempInputs.forEach { it.delete() }
        }
    }

    fun writeTextToUri(text: String, destUri: Uri): Boolean {
        return try {
            saf.openDirectOutputStream(destUri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
                true
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun writeTempFileToUri(tempFile: File, destUri: Uri): Boolean {
        return try {
            saf.openDirectOutputStream(destUri)?.use { out ->
                tempFile.inputStream().use { inp -> inp.copyTo(out) }
                out.flush()
                true
            } ?: false
        } catch (_: Exception) {
            false
        } finally {
            tempFile.delete()
        }
    }

    fun writeExtractedResultsToFolder(
        results: List<PdfExtractResult>,
        treeUri: Uri,
        onLog: (LogLevel, String) -> Unit
    ): Int {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        var saved = 0
        for (res in results) {
            val ok = saf.createNewFileAndWrite(
                treeUri = treeUri,
                parentDocId = rootDocId,
                mimeType = "text/plain",
                displayName = res.suggestedTxtName
            ) { out ->
                out.write(res.text.toByteArray(Charsets.UTF_8))
            }
            if (ok) {
                saved++
                onLog(LogLevel.SUCCESS, "[✓] تم حفظ: ${res.suggestedTxtName}")
            } else {
                onLog(LogLevel.ERROR, "[!] تعذر حفظ: ${res.suggestedTxtName}")
            }
        }
        return saved
    }

    // =========================================================================
    // 4. CLEANUP & FLATTENING
    // =========================================================================
    fun planFlatten(
        rootUris: List<Uri>,
        isCancelled: () -> Boolean
    ): List<SafFileItem> {
        val toMove = mutableListOf<SafFileItem>()
        for (uri in rootUris) {
            if (isCancelled()) break
            val rootDocId = DocumentsContract.getTreeDocumentId(uri)
            val files = saf.scanFiles(uri, recursive = true, isCancelled = isCancelled)
            toMove.addAll(files.filter { it.parentDocumentId != rootDocId })
        }
        return toMove
    }

    fun executeFlatten(
        rootUris: List<Uri>,
        filesToFlatten: List<SafFileItem>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): UndoBatch? {
        val undoEntries = mutableListOf<UndoMoveEntry>()
        var moved = 0
        for (file in filesToFlatten) {
            if (isCancelled()) break
            val treeUri = Uri.parse(file.treeUriString)
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val desiredName = saf.resolveCollisionFreeName(
                treeUri = treeUri,
                dstParentDocId = rootDocId,
                originalName = file.name,
                uniqueKey = file.relativePath
            )
            val ok = saf.moveFile(
                treeUri = treeUri,
                fileDocId = file.documentId,
                srcParentDocId = file.parentDocumentId,
                dstParentDocId = rootDocId,
                currentName = file.name,
                desiredName = desiredName,
                mimeType = file.mimeType
            )
            if (ok) {
                moved++
                undoEntries.add(
                    UndoMoveEntry(
                        treeUriString = file.treeUriString,
                        currentParentDocId = rootDocId,
                        originalParentDocId = file.parentDocumentId,
                        originalName = file.name,
                        currentName = desiredName
                    )
                )
            }
        }
        onLog(LogLevel.SUCCESS, "[✓] تم تسطيح ونقل $moved ملف إلى المجلدات الرئيسية.")
        if (autoCleanEmpty && !isCancelled()) {
            var removed = 0
            rootUris.forEach { removed += saf.deleteEmptySubdirectories(it, emptySet(), isCancelled) }
            if (removed > 0) onLog(LogLevel.INFO, "[🧹] تم حذف $removed مجلد فارغ بعد التسطيح.")
        }
        return if (undoEntries.isNotEmpty()) {
            UndoBatch(
                timestampLabel = nowStamp(),
                operationName = "تسطيح المجلدات",
                entries = undoEntries
            )
        } else null
    }

    fun executeCleanEmptyDirs(
        rootUris: List<Uri>,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ) {
        var total = 0
        for (uri in rootUris) {
            if (isCancelled()) break
            total += saf.deleteEmptySubdirectories(uri, emptySet(), isCancelled)
        }
        onLog(LogLevel.SUCCESS, "[✓] تم حذف $total مجلد فارغ في المجموع.")
    }

    // =========================================================================
    // 5. CUSTOM RULES SORTING
    // =========================================================================
    fun planCustomRulesSort(
        rootUris: List<Uri>,
        pickedFiles: List<PickedSourceFile> = emptyList(),
        rules: List<SortingRule>,
        recursive: Boolean,
        unmatchedPolicy: UnmatchedPolicy,
        isCancelled: () -> Boolean
    ): List<Pair<SafFileItem, String>> {
        val plan = mutableListOf<Pair<SafFileItem, String>>()
        val targetSet = rules.map { it.targetFolder.trim() }.toMutableSet()
        if (unmatchedPolicy == UnmatchedPolicy.MOVE_TO_OTHER_FILES) {
            targetSet.add("Other_Files")
        }

        for (uri in rootUris) {
            if (isCancelled()) break
            val rootName = saf.getTreeDisplayName(uri)
            val files = saf.scanFiles(uri, recursive, isCancelled)
            for (file in files) {
                if (isCancelled()) break
                val relAfterRoot = file.relativePath.removePrefix("$rootName/")
                val topSeg = relAfterRoot.substringBefore('/')
                if (relAfterRoot.contains('/') && targetSet.contains(topSeg)) {
                    continue
                }
                val matchedRule = rules.firstOrNull { it.matches(file.name, file.relativePath) }
                val destFolder = matchedRule?.targetFolder
                    ?: if (unmatchedPolicy == UnmatchedPolicy.MOVE_TO_OTHER_FILES) "Other_Files" else null
                if (destFolder != null) {
                    plan.add(file to destFolder)
                }
            }
        }
        val destTree = rootUris.firstOrNull()?.toString().orEmpty()
        if (destTree.isNotEmpty()) {
            for (picked in pickedFiles) {
                if (isCancelled()) break
                val relPath = "Picked/${picked.displayName}"
                val matchedRule = rules.firstOrNull { it.matches(picked.displayName, relPath) }
                val destFolder = matchedRule?.targetFolder
                    ?: if (unmatchedPolicy == UnmatchedPolicy.MOVE_TO_OTHER_FILES) "Other_Files" else null
                if (destFolder != null) {
                    val item = SafFileItem(
                        treeUriString = destTree,
                        documentId = picked.uriString,
                        parentDocumentId = "",
                        name = picked.displayName,
                        relativePath = relPath,
                        sizeBytes = picked.sizeBytes,
                        mimeType = picked.mimeType
                    )
                    plan.add(item to destFolder)
                }
            }
        }
        return plan
    }

    // =========================================================================
    // UNDO JOURNAL RESTORATION
    // =========================================================================
    fun executeUndoBatch(
        batch: UndoBatch,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): Int {
        var restored = 0
        for (entry in batch.entries.reversed()) {
            if (isCancelled()) break
            val treeUri = Uri.parse(entry.treeUriString)
            val currentDocId = saf.findChildByName(treeUri, entry.currentParentDocId, entry.currentName)
            if (currentDocId == null) {
                onLog(LogLevel.WARN, "[!] تعذر العثور على ${entry.currentName} للتراجع.")
                continue
            }
            val ok = saf.moveFile(
                treeUri = treeUri,
                fileDocId = currentDocId,
                srcParentDocId = entry.currentParentDocId,
                dstParentDocId = entry.originalParentDocId,
                currentName = entry.currentName,
                desiredName = entry.originalName,
                mimeType = "application/octet-stream"
            )
            if (ok) restored++
        }
        onLog(LogLevel.SUCCESS, "[↩️] تم التراجع عن ${batch.operationName}: استعادة $restored/${batch.entries.size} ملف.")
        return restored
    }
}
