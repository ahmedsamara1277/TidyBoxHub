package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.engine.FileCraftEngine
import com.example.model.AppLanguage
import com.example.model.DedupMode
import com.example.model.DryRunAction
import com.example.model.DryRunActionType
import com.example.model.DryRunPlan
import com.example.model.FolderEntry
import com.example.model.ImageSimilarityThreshold
import com.example.model.LogEntry
import com.example.model.LogLevel
import com.example.model.PdfExtractResult
import com.example.model.PickedPdfFile
import com.example.model.PickedSourceFile
import com.example.model.RuleType
import com.example.model.SimilarImageGroup
import com.example.model.SortingRule
import com.example.model.UndoBatch
import com.example.model.UnmatchedPolicy
import com.example.model.WorkspaceTab
import com.example.model.rulesFromJson
import com.example.model.rulesToJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class FileCraftUiState(
    val language: AppLanguage = AppLanguage.ARABIC,
    val selectedTab: WorkspaceTab = WorkspaceTab.DEDUP,
    val dryRunEnabled: Boolean = true,
    val folders: List<FolderEntry> = emptyList(),
    val pickedFiles: List<PickedSourceFile> = emptyList(),
    val isBusy: Boolean = false,
    val progress: Float? = null,
    val progressLabel: String = "",
    val logs: List<LogEntry> = emptyList(),
    val dryRunPlan: DryRunPlan? = null,
    val undoBatches: List<UndoBatch> = emptyList(),
    val snackbarMessage: String? = null,

    // Tab 1: Dedup options & Similar Images
    val dedupMode: DedupMode = DedupMode.EXACT_CONTENT,
    val similarityThreshold: ImageSimilarityThreshold = ImageSimilarityThreshold.HIGH_95,
    val dedupRecursive: Boolean = true,
    val dedupAutoEmpty: Boolean = true,
    val dedupEmptyOnStop: Boolean = false,
    val similarImageGroups: List<SimilarImageGroup> = emptyList(),

    // Tab 2: Sort options
    val sortRecursive: Boolean = true,
    val sortAutoEmpty: Boolean = true,

    // Tab 3: PDF options & Individual PDFs
    val pickedPdfFiles: List<PickedPdfFile> = emptyList(),
    val pdfRecursive: Boolean = true,
    val pdfAutoEmpty: Boolean = true,
    val pdfExtractResults: List<PdfExtractResult> = emptyList(),
    val pendingMergedPdfSaveName: String? = null,

    // Tab 4: Cleanup options
    val cleanupAutoEmpty: Boolean = true,

    // Tab 5: Custom Rules
    val rules: List<SortingRule> = emptyList(),
    val rulesRecursive: Boolean = true,
    val rulesAutoEmpty: Boolean = true,
    val rulesUnmatchedPolicy: UnmatchedPolicy = UnmatchedPolicy.KEEP_IN_PLACE,
    val installDeviceId: String = ""
)

class FileCraftViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = FileCraftEngine(application.applicationContext)
    private val prefs = PreferencesRepository(application.applicationContext)
    private val stopFlag = AtomicBoolean(false)
    private var activeJob: Job? = null
    private var cleanEmptyAfterStopPending = false
    private var pendingMergedPdfTempFile: File? = null

    private val _uiState = MutableStateFlow(FileCraftUiState())
    val uiState: StateFlow<FileCraftUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val lang = prefs.languageFlow.first()
            val dryRun = prefs.dryRunFlow.first()
            val savedRules = prefs.rulesFlow.first()
            val savedUris = prefs.folderUrisFlow.first()
            val savedUndo = prefs.undoBatchesFlow.first()
            val deviceId = prefs.getOrCreateDeviceId()

            val persistedSet = application.contentResolver.persistedUriPermissions
                .filter { it.isReadPermission && it.isWritePermission }
                .map { it.uri.toString() }
                .toSet()

            val validFolders = savedUris.filter { persistedSet.contains(it) }.map { uriStr ->
                val uri = Uri.parse(uriStr)
                FolderEntry(
                    uriString = uriStr,
                    displayName = engine.saf.getTreeDisplayName(uri),
                    hasPermission = true
                )
            }

            _uiState.update {
                it.copy(
                    language = lang,
                    dryRunEnabled = dryRun,
                    rules = savedRules,
                    folders = validFolders,
                    undoBatches = savedUndo,
                    installDeviceId = deviceId
                )
            }
        }
    }

    private fun timeNow(): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    fun appendLog(level: LogLevel, message: String) {
        val prefix = message.substringBefore("]", "").let {
            if (message.startsWith("[") && it.isNotEmpty()) "$it]" else "[•]"
        }
        val entry = LogEntry(
            timestamp = timeNow(),
            prefix = prefix,
            message = message,
            level = level
        )
        _uiState.update { state ->
            val updated = (state.logs + entry).takeLast(400)
            state.copy(logs = updated)
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun selectTab(tab: WorkspaceTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
        _uiState.update { it.copy(language = next) }
        viewModelScope.launch { prefs.setLanguage(next) }
    }

    fun toggleDryRun(enabled: Boolean) {
        _uiState.update { it.copy(dryRunEnabled = enabled) }
        viewModelScope.launch { prefs.setDryRunEnabled(enabled) }
    }

    fun addSafFolder(uri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            resolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // Some providers grant transient permission without persistable flag
        }

        val uriStr = uri.toString()
        if (_uiState.value.folders.any { it.uriString == uriStr }) {
            appendLog(LogLevel.WARN, "[!] المجلد موجود بالفعل في القائمة.")
            return
        }
        val entry = FolderEntry(
            uriString = uriStr,
            displayName = engine.saf.getTreeDisplayName(uri),
            hasPermission = true
        )
        val updated = _uiState.value.folders + entry
        _uiState.update { it.copy(folders = updated) }
        appendLog(LogLevel.INFO, "[+] تمت إضافة المجلد: ${entry.displayName}")
        viewModelScope.launch { prefs.saveFolderUris(updated.map { it.uriString }) }
    }

    fun removeFolder(uriString: String) {
        val updated = _uiState.value.folders.filterNot { it.uriString == uriString }
        _uiState.update { it.copy(folders = updated) }
        viewModelScope.launch { prefs.saveFolderUris(updated.map { it.uriString }) }
    }

    fun clearFolders() {
        _uiState.update { it.copy(folders = emptyList()) }
        viewModelScope.launch { prefs.saveFolderUris(emptyList()) }
    }

    fun addPickedSourceUris(uris: List<Uri>, isPhotoPicker: Boolean) {
        if (uris.isEmpty()) return
        val resolver = getApplication<Application>().contentResolver
        val current = _uiState.value.pickedFiles.toMutableList()
        var addedCount = 0
        for (uri in uris) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    if (!isPhotoPicker) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0
                resolver.takePersistableUriPermission(uri, flags)
            } catch (_: SecurityException) {
            }
            val uriStr = uri.toString()
            if (current.any { it.uriString == uriStr }) continue
            val (name, size, mime) = engine.saf.getSingleDocumentMetaWithMime(uri)
            current.add(
                PickedSourceFile(
                    uriString = uriStr,
                    displayName = name,
                    sizeBytes = size,
                    mimeType = if (isPhotoPicker && mime.isBlank()) "image/*" else mime,
                    isPhotoPicker = isPhotoPicker
                )
            )
            addedCount++
        }
        if (addedCount > 0) {
            _uiState.update { it.copy(pickedFiles = current) }
            val label = if (isPhotoPicker) "صورة" else "ملف"
            appendLog(LogLevel.INFO, "[+] تمت إضافة $addedCount $label للتحديد (الإجمالي: ${current.size}).")
        }
    }

    fun removePickedSourceFile(uriString: String) {
        _uiState.update { state ->
            state.copy(pickedFiles = state.pickedFiles.filterNot { it.uriString == uriString })
        }
    }

    fun clearPickedSourceFiles() {
        _uiState.update { it.copy(pickedFiles = emptyList()) }
    }

    fun addPickedPdfUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = getApplication<Application>().contentResolver
        val current = _uiState.value.pickedPdfFiles.toMutableList()
        var addedCount = 0
        for (uri in uris) {
            try {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
            }
            val uriStr = uri.toString()
            if (current.any { it.uriString == uriStr }) {
                appendLog(LogLevel.WARN, "[!] ملف PDF موجود بالفعل في القائمة.")
                continue
            }
            val (name, size) = engine.saf.getSingleDocumentMeta(uri)
            current.add(PickedPdfFile(uriString = uriStr, displayName = name, sizeBytes = size))
            addedCount++
            appendLog(LogLevel.INFO, "[+] تمت إضافة ملف PDF: $name")
        }
        if (addedCount > 0) {
            _uiState.update { it.copy(pickedPdfFiles = current) }
        }
    }

    fun removePickedPdf(uriString: String) {
        _uiState.update { state ->
            state.copy(pickedPdfFiles = state.pickedPdfFiles.filterNot { it.uriString == uriString })
        }
    }

    fun clearPickedPdfs() {
        _uiState.update { it.copy(pickedPdfFiles = emptyList()) }
    }

    fun updateDedupMode(mode: DedupMode) {
        _uiState.update { it.copy(dedupMode = mode) }
    }

    fun updateSimilarityThreshold(threshold: ImageSimilarityThreshold) {
        _uiState.update { it.copy(similarityThreshold = threshold) }
    }

    fun updateDedupOptions(recursive: Boolean? = null, autoEmpty: Boolean? = null, emptyOnStop: Boolean? = null) {
        _uiState.update {
            it.copy(
                dedupRecursive = recursive ?: it.dedupRecursive,
                dedupAutoEmpty = autoEmpty ?: it.dedupAutoEmpty,
                dedupEmptyOnStop = emptyOnStop ?: it.dedupEmptyOnStop
            )
        }
    }

    fun updateSortOptions(recursive: Boolean? = null, autoEmpty: Boolean? = null) {
        _uiState.update {
            it.copy(
                sortRecursive = recursive ?: it.sortRecursive,
                sortAutoEmpty = autoEmpty ?: it.sortAutoEmpty
            )
        }
    }

    fun updatePdfOptions(recursive: Boolean? = null, autoEmpty: Boolean? = null) {
        _uiState.update {
            it.copy(
                pdfRecursive = recursive ?: it.pdfRecursive,
                pdfAutoEmpty = autoEmpty ?: it.pdfAutoEmpty
            )
        }
    }

    fun updateCleanupOptions(autoEmpty: Boolean) {
        _uiState.update { it.copy(cleanupAutoEmpty = autoEmpty) }
    }

    fun updateRulesOptions(
        recursive: Boolean? = null,
        autoEmpty: Boolean? = null,
        unmatchedPolicy: UnmatchedPolicy? = null
    ) {
        _uiState.update {
            it.copy(
                rulesRecursive = recursive ?: it.rulesRecursive,
                rulesAutoEmpty = autoEmpty ?: it.rulesAutoEmpty,
                rulesUnmatchedPolicy = unmatchedPolicy ?: it.rulesUnmatchedPolicy
            )
        }
    }

    fun addRule(type: RuleType, rawValue: String, targetFolder: String) {
        val cleanVal = rawValue.trim()
        val cleanTarget = targetFolder.trim()
        if (cleanVal.isEmpty() || cleanTarget.isEmpty()) return
        val newRule = SortingRule(type = type, rawValue = cleanVal, targetFolder = cleanTarget)
        val updated = _uiState.value.rules + newRule
        _uiState.update { it.copy(rules = updated) }
        appendLog(LogLevel.INFO, "[+] تمت إضافة قاعدة: ${type.jsonKey} -> $cleanTarget")
        viewModelScope.launch { prefs.saveRules(updated) }
    }

    fun removeRule(ruleId: String) {
        val updated = _uiState.value.rules.filterNot { it.id == ruleId }
        _uiState.update { it.copy(rules = updated) }
        viewModelScope.launch { prefs.saveRules(updated) }
    }

    fun moveRule(index: Int, offset: Int) {
        val list = _uiState.value.rules.toMutableList()
        val newIndex = index + offset
        if (index !in list.indices || newIndex !in list.indices) return
        val item = list.removeAt(index)
        list.add(newIndex, item)
        _uiState.update { it.copy(rules = list) }
        viewModelScope.launch { prefs.saveRules(list) }
    }

    fun clearRules() {
        _uiState.update { it.copy(rules = emptyList()) }
        viewModelScope.launch { prefs.saveRules(emptyList()) }
    }

    fun replaceRulesFromCloud(cloudRules: List<SortingRule>, syncedMsg: String) {
        _uiState.update { it.copy(rules = cloudRules, snackbarMessage = syncedMsg) }
        viewModelScope.launch { prefs.saveRules(cloudRules) }
    }

    fun exportRulesToUri(uri: Uri) {
        val rules = _uiState.value.rules
        if (rules.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "لا توجد قواعد لحفظها / No rules to export") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(rulesToJson(rules).toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                appendLog(LogLevel.SUCCESS, "[✓] تم حفظ ${rules.size} قاعدة بصيغة JSON.")
            } catch (e: Exception) {
                appendLog(LogLevel.ERROR, "[!] تعذر حفظ القواعد: ${e.message}")
            }
        }
    }

    fun importRulesFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonText = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
                val imported = rulesFromJson(jsonText)
                val updated = _uiState.value.rules + imported
                _uiState.update { it.copy(rules = updated) }
                prefs.saveRules(updated)
                appendLog(LogLevel.SUCCESS, "[✓] تم استيراد ${imported.size} قاعدة بنجاح.")
            } catch (e: Exception) {
                appendLog(LogLevel.ERROR, "[!] تعذر استيراد القواعد: ${e.message}")
            }
        }
    }

    fun requestStop() {
        stopFlag.set(true)
        appendLog(LogLevel.WARN, "[⏹] تم طلب الإيقاف... سيتم إنهاء العملية الحالية بأمان.")
        if (cleanEmptyAfterStopPending) {
            val uris = _uiState.value.folders.map { Uri.parse(it.uriString) }
            viewModelScope.launch(Dispatchers.IO) {
                var removed = 0
                uris.forEach { removed += engine.saf.deleteEmptySubdirectories(it, emptySet()) { false } }
                if (removed > 0) {
                    appendLog(LogLevel.INFO, "[🧹] بعد الإيقاف: تم حذف $removed مجلد فارغ.")
                }
                cleanEmptyAfterStopPending = false
            }
        }
    }

    fun resetOperation() {
        if (_uiState.value.isBusy && !stopFlag.get()) {
            appendLog(LogLevel.WARN, "[!] توجد عملية جارية. اضغط إيقاف أولاً.")
            return
        }
        stopFlag.set(false)
        cleanEmptyAfterStopPending = false
        _uiState.update { it.copy(progress = null, progressLabel = "") }
        appendLog(LogLevel.INFO, "[🔄] تمت إعادة التعيين. يمكنك بدء عملية جديدة.")
    }

    fun dismissDryRun() {
        _uiState.update { it.copy(dryRunPlan = null) }
    }

    private fun requireFolders(): List<Uri>? {
        val folders = _uiState.value.folders
        if (folders.isEmpty()) {
            appendLog(LogLevel.ERROR, "[-] يرجى إضافة مجلد واحد صالح على الأقل.")
            _uiState.update { it.copy(snackbarMessage = "يرجى إضافة مجلد واحد على الأقل / Please add at least one folder") }
            return null
        }
        return folders.map { Uri.parse(it.uriString) }
    }

    private fun launchJob(block: suspend () -> Unit) {
        if (_uiState.value.isBusy) {
            appendLog(LogLevel.WARN, "[!] توجد عملية جارية بالفعل.")
            return
        }
        stopFlag.set(false)
        activeJob = viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, progress = null, progressLabel = "") }
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                appendLog(LogLevel.ERROR, "[!] خطأ غير متوقع: ${e.message}")
            } finally {
                if (stopFlag.get()) {
                    appendLog(LogLevel.WARN, "[⏹] تم إيقاف العملية.")
                }
                _uiState.update { it.copy(isBusy = false, progress = null, progressLabel = "") }
            }
        }
    }

    private fun recordUndoBatch(batch: UndoBatch?) {
        if (batch == null) return
        val updated = listOf(batch) + _uiState.value.undoBatches
        _uiState.update { it.copy(undoBatches = updated.take(15)) }
        viewModelScope.launch { prefs.saveUndoBatches(updated.take(15)) }
    }

    // =========================================================================
    // PIPELINE TRIGGERS
    // =========================================================================

    fun startDedup() {
        val state = _uiState.value
        val roots = state.folders.map { Uri.parse(it.uriString) }
        val picked = state.pickedFiles
        if (roots.isEmpty() && picked.size < 2) {
            val msg = if (picked.size == 1) {
                "أضف مجلداً أو اختر ملفين/صورتين على الأقل للمقارنة / Add a folder or pick at least 2 files/photos"
            } else {
                "يرجى إضافة مجلد أو اختيار صور/ملفات أولاً / Add a folder or pick photos/files first"
            }
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }
        cleanEmptyAfterStopPending = state.dedupEmptyOnStop
        if (state.dedupMode == DedupMode.SIMILAR_IMAGES) {
            launchJob {
                val groups = engine.scanSimilarImagesPlan(
                    rootUris = roots,
                    pickedFiles = picked,
                    recursive = state.dedupRecursive,
                    threshold = state.similarityThreshold,
                    isCancelled = { stopFlag.get() },
                    onProgress = { p, lbl -> _uiState.update { it.copy(progress = p, progressLabel = lbl) } },
                    onLog = ::appendLog
                )
                if (stopFlag.get()) return@launchJob
                if (groups.isNotEmpty()) {
                    _uiState.update { it.copy(similarImageGroups = groups) }
                }
            }
            return
        }

        launchJob {
            val (dups, reclaimBytes) = engine.scanDuplicatesPlan(
                rootUris = roots,
                pickedFiles = picked,
                recursive = state.dedupRecursive,
                isCancelled = { stopFlag.get() },
                onProgress = { p, lbl -> _uiState.update { it.copy(progress = p, progressLabel = lbl) } },
                onLog = ::appendLog
            )
            if (stopFlag.get()) return@launchJob
            if (dups.isEmpty()) {
                appendLog(LogLevel.SUCCESS, "[✓] لا توجد ملفات مكررة.")
                return@launchJob
            }

            if (state.dryRunEnabled) {
                val mb = reclaimBytes / (1024.0 * 1024.0)
                val actions = dups.map {
                    DryRunAction(
                        type = DryRunActionType.DELETE_DUPLICATE,
                        fileName = it.name,
                        detail = it.relativePath,
                        sizeBytes = it.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة حذف التكرارات (${dups.size})",
                            summary = "سيتم حذف ${dups.size} ملف مكرر وتوفير ${String.format(Locale.US, "%.2f", mb)} MB.",
                            actions = actions,
                            estimatedReclaimBytes = reclaimBytes,
                            executeAction = {
                                dismissDryRun()
                                launchJob {
                                    engine.executeDeduplication(roots, dups, state.dedupAutoEmpty, { stopFlag.get() }, ::appendLog)
                                }
                            }
                        )
                    )
                }
            } else {
                engine.executeDeduplication(roots, dups, state.dedupAutoEmpty, { stopFlag.get() }, ::appendLog)
            }
        }
    }

    fun toggleSimilarImageSelection(groupId: String, documentId: String) {
        _uiState.update { state ->
            val updatedGroups = state.similarImageGroups.map { group ->
                if (group.groupId != groupId) group
                else group.copy(
                    items = group.items.map { candidate ->
                        if (candidate.file.documentId == documentId) {
                            candidate.copy(selectedForDeletion = !candidate.selectedForDeletion)
                        } else {
                            candidate
                        }
                    }
                )
            }
            state.copy(similarImageGroups = updatedGroups)
        }
    }

    fun dismissSimilarImageReview() {
        _uiState.update { it.copy(similarImageGroups = emptyList()) }
    }

    fun confirmSimilarImageDeletion() {
        val state = _uiState.value
        val roots = state.folders.map { Uri.parse(it.uriString) }
        val selected = state.similarImageGroups
            .flatMap { it.items }
            .filter { it.selectedForDeletion }
            .map { it.file }
        if (selected.isEmpty()) {
            dismissSimilarImageReview()
            return
        }
        dismissSimilarImageReview()
        val reclaimBytes = selected.sumOf { it.sizeBytes }
        if (state.dryRunEnabled) {
            val mb = reclaimBytes / (1024.0 * 1024.0)
            val actions = selected.map {
                DryRunAction(
                    type = DryRunActionType.DELETE_DUPLICATE,
                    fileName = it.name,
                    detail = it.relativePath,
                    sizeBytes = it.sizeBytes
                )
            }
            _uiState.update {
                it.copy(
                    dryRunPlan = DryRunPlan(
                        title = "معاينة حذف الصور المتطابقة (${selected.size})",
                        summary = "سيتم حذف ${selected.size} صورة متكررة وتوفير ${String.format(Locale.US, "%.2f", mb)} MB.",
                        actions = actions,
                        estimatedReclaimBytes = reclaimBytes,
                        executeAction = {
                            dismissDryRun()
                            launchJob {
                                engine.executeDeduplication(roots, selected, state.dedupAutoEmpty, { stopFlag.get() }, ::appendLog)
                            }
                        }
                    )
                )
            }
        } else {
            launchJob {
                engine.executeDeduplication(roots, selected, state.dedupAutoEmpty, { stopFlag.get() }, ::appendLog)
            }
        }
    }

    suspend fun loadThumbnailBitmap(treeUriString: String, documentId: String): Bitmap? =
        withContext(Dispatchers.IO) {
            if (treeUriString.isBlank()) {
                engine.saf.loadThumbnailBitmapDirect(Uri.parse(documentId), maxSizePx = 220)
            } else {
                engine.saf.loadThumbnailBitmap(Uri.parse(treeUriString), documentId, maxSizePx = 220)
            }
        }

    fun startSmartSort() {
        val state = _uiState.value
        val roots = state.folders.map { Uri.parse(it.uriString) }
        if (roots.isEmpty()) {
            val msg = if (state.pickedFiles.isNotEmpty()) {
                "يرجى إضافة مجلد هدف واحد لحفظ الملفات المفرزة داخله / Add a destination folder for sorted files"
            } else {
                "يرجى إضافة مجلد واحد على الأقل / Please add at least one folder"
            }
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }
        launchJob {
            val planned = engine.planSmartSort(roots, state.pickedFiles, state.sortRecursive, { stopFlag.get() }, ::appendLog)
            if (stopFlag.get()) return@launchJob
            if (planned.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لا توجد ملفات جديدة للفرز.")
                return@launchJob
            }
            if (state.dryRunEnabled) {
                val actions = planned.map { (file, folder) ->
                    DryRunAction(
                        type = DryRunActionType.MOVE_FILE,
                        fileName = file.name,
                        detail = "-> $folder",
                        sizeBytes = file.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة الفرز الذكي (${planned.size} ملف)",
                            summary = "سيتم تصنيف ${planned.size} ملف إلى Legal_and_IDs و Media_and_Scans و General_Files.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob {
                                    val batch = engine.executeMovesWithUndo("الفرز الذكي", roots, planned, state.sortAutoEmpty, { stopFlag.get() }, ::appendLog)
                                    recordUndoBatch(batch)
                                }
                            }
                        )
                    )
                }
            } else {
                val batch = engine.executeMovesWithUndo("الفرز الذكي", roots, planned, state.sortAutoEmpty, { stopFlag.get() }, ::appendLog)
                recordUndoBatch(batch)
            }
        }
    }

    fun startPdfMerge() {
        val state = _uiState.value
        val picked = state.pickedPdfFiles
        val roots = state.folders.map { Uri.parse(it.uriString) }
        if (picked.size < 2 && roots.isEmpty()) {
            val msg = if (picked.size == 1) {
                "يرجى إضافة ملف PDF ثانٍ للدمج أو إضافة مجلد / Pick at least 2 PDFs or add a folder"
            } else {
                "يرجى إضافة مجلد أو ملفَي PDF على الأقل / Add a folder or at least 2 PDF files"
            }
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }

        launchJob {
            val groups = if (roots.isNotEmpty()) {
                engine.planPdfMerge(roots, state.pdfRecursive) { stopFlag.get() }
            } else emptyList()

            if (stopFlag.get()) return@launchJob

            val hasPickedMerge = picked.size >= 2
            if (!hasPickedMerge && groups.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لا توجد مجلدات تحتوي على أكثر من ملف PDF للدمج.")
                return@launchJob
            }

            val runMerge: suspend () -> Unit = {
                if (groups.isNotEmpty()) {
                    engine.executePdfMerge(roots, groups, state.pdfAutoEmpty, { stopFlag.get() }, ::appendLog)
                }
                if (hasPickedMerge && !stopFlag.get()) {
                    val tempFile = engine.mergePickedPdfsToTemp(picked, { stopFlag.get() }, ::appendLog)
                    if (tempFile != null) {
                        pendingMergedPdfTempFile?.delete()
                        pendingMergedPdfTempFile = tempFile
                        _uiState.update { it.copy(pendingMergedPdfSaveName = "TidyBoxHub_مدمج.pdf") }
                    }
                }
            }

            if (state.dryRunEnabled) {
                val actions = buildList {
                    groups.forEach { (_, dir, pdfs) ->
                        add(
                            DryRunAction(
                                type = DryRunActionType.MERGE_PDF,
                                fileName = "${dir.name}_مدمج.pdf",
                                detail = "دمج ${pdfs.size} ملف PDF في ${dir.relativePath}"
                            )
                        )
                    }
                    if (hasPickedMerge) {
                        add(
                            DryRunAction(
                                type = DryRunActionType.MERGE_PDF,
                                fileName = "TidyBoxHub_مدمج.pdf",
                                detail = "دمج ${picked.size} ملف PDF محدد فرديًا"
                            )
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة دمج PDF (${actions.size})",
                            summary = "سيتم إنشاء ${actions.size} ملف PDF مدمج محليًا.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob { runMerge() }
                            }
                        )
                    )
                }
            } else {
                runMerge()
            }
        }
    }

    fun startPdfToTxt() {
        val state = _uiState.value
        val picked = state.pickedPdfFiles
        val roots = state.folders.map { Uri.parse(it.uriString) }
        if (picked.isEmpty() && roots.isEmpty()) {
            val msg = "يرجى إضافة ملف PDF واحد أو مجلد على الأقل / Pick a PDF file or add a folder"
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }

        launchJob {
            val folderPdfs = if (roots.isNotEmpty()) {
                engine.planPdfToTxt(roots, state.pdfRecursive) { stopFlag.get() }
            } else emptyList()

            if (stopFlag.get()) return@launchJob
            if (picked.isEmpty() && folderPdfs.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لم يتم العثور على ملفات PDF.")
                return@launchJob
            }

            val runExtract: suspend () -> Unit = {
                if (folderPdfs.isNotEmpty()) {
                    engine.executePdfToTxt(roots, folderPdfs, state.pdfAutoEmpty, { stopFlag.get() }, ::appendLog)
                }
                if (picked.isNotEmpty() && !stopFlag.get()) {
                    val extracted = engine.extractSinglePickedPdfs(
                        pickedPdfs = picked,
                        isCancelled = { stopFlag.get() },
                        onProgress = { p, lbl -> _uiState.update { it.copy(progress = p, progressLabel = lbl) } },
                        onLog = ::appendLog
                    )
                    if (extracted.isNotEmpty()) {
                        _uiState.update { it.copy(pdfExtractResults = extracted) }
                    }
                }
            }

            if (state.dryRunEnabled) {
                val actions = buildList {
                    picked.forEach { p ->
                        add(
                            DryRunAction(
                                type = DryRunActionType.EXTRACT_TXT,
                                fileName = p.displayName.substringBeforeLast('.') + ".txt",
                                detail = "استخراج نص من ملف محدد: ${p.displayName}",
                                sizeBytes = p.sizeBytes
                            )
                        )
                    }
                    folderPdfs.forEach { pdf ->
                        add(
                            DryRunAction(
                                type = DryRunActionType.EXTRACT_TXT,
                                fileName = pdf.name.substringBeforeLast('.') + ".txt",
                                detail = "استخراج نص من ${pdf.name}",
                                sizeBytes = pdf.sizeBytes
                            )
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة استخراج النصوص (${actions.size} ملف)",
                            summary = "سيتم استخراج النصوص من ${actions.size} ملف PDF بصيغة UTF-8.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob { runExtract() }
                            }
                        )
                    )
                }
            } else {
                runExtract()
            }
        }
    }

    fun saveExtractedTxtToUri(result: PdfExtractResult, destUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = engine.writeTextToUri(result.text, destUri)
            if (ok) {
                appendLog(LogLevel.SUCCESS, "[✓] تم حفظ الملف النصي: ${result.suggestedTxtName}")
                _uiState.update { it.copy(snackbarMessage = "تم حفظ ${result.suggestedTxtName}") }
            } else {
                appendLog(LogLevel.ERROR, "[!] تعذر حفظ: ${result.suggestedTxtName}")
            }
        }
    }

    fun saveAllExtractedTxtToFolder(treeUri: Uri) {
        val results = _uiState.value.pdfExtractResults
        if (results.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val saved = engine.writeExtractedResultsToFolder(results, treeUri, ::appendLog)
            _uiState.update { it.copy(snackbarMessage = "تم حفظ $saved/${results.size} ملف TXT") }
        }
    }

    fun dismissPdfExtractResults() {
        _uiState.update { it.copy(pdfExtractResults = emptyList()) }
    }

    fun saveMergedPdfToUri(destUri: Uri) {
        val tempFile = pendingMergedPdfTempFile
        pendingMergedPdfTempFile = null
        _uiState.update { it.copy(pendingMergedPdfSaveName = null) }
        if (tempFile == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val ok = engine.writeTempFileToUri(tempFile, destUri)
            if (ok) {
                appendLog(LogLevel.SUCCESS, "[🎉] تم حفظ ملف PDF المدمج بنجاح.")
                _uiState.update { it.copy(snackbarMessage = "تم حفظ ملف PDF المدمج") }
            } else {
                appendLog(LogLevel.ERROR, "[!] تعذر حفظ ملف PDF المدمج.")
            }
        }
    }

    fun cancelPendingMergedPdf() {
        pendingMergedPdfTempFile?.delete()
        pendingMergedPdfTempFile = null
        _uiState.update { it.copy(pendingMergedPdfSaveName = null) }
    }

    fun showCopiedMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun startFlatten() {
        val roots = requireFolders() ?: return
        val state = _uiState.value
        launchJob {
            val files = engine.planFlatten(roots) { stopFlag.get() }
            if (stopFlag.get()) return@launchJob
            if (files.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لا توجد ملفات متداخلة للتسطيح.")
                return@launchJob
            }
            if (state.dryRunEnabled) {
                val actions = files.map { f ->
                    DryRunAction(
                        type = DryRunActionType.MOVE_FILE,
                        fileName = f.name,
                        detail = "سحب من ${f.relativePath} إلى الجذر",
                        sizeBytes = f.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة تسطيح المجلدات (${files.size} ملف)",
                            summary = "سيتم نقل ${files.size} ملف من المجلدات الفرعية إلى المجلد الرئيسي.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob {
                                    val batch = engine.executeFlatten(roots, files, state.cleanupAutoEmpty, { stopFlag.get() }, ::appendLog)
                                    recordUndoBatch(batch)
                                }
                            }
                        )
                    )
                }
            } else {
                val batch = engine.executeFlatten(roots, files, state.cleanupAutoEmpty, { stopFlag.get() }, ::appendLog)
                recordUndoBatch(batch)
            }
        }
    }

    fun startCleanEmptyDirs() {
        val roots = requireFolders() ?: return
        launchJob {
            engine.executeCleanEmptyDirs(roots, { stopFlag.get() }, ::appendLog)
        }
    }

    fun startCustomRulesSort() {
        val state = _uiState.value
        val roots = state.folders.map { Uri.parse(it.uriString) }
        if (roots.isEmpty()) {
            val msg = if (state.pickedFiles.isNotEmpty()) {
                "يرجى إضافة مجلد هدف واحد لحفظ الملفات المفرزة داخله / Add a destination folder for sorted files"
            } else {
                "يرجى إضافة مجلد واحد على الأقل / Please add at least one folder"
            }
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }
        if (state.rules.isEmpty()) {
            appendLog(LogLevel.ERROR, "[-] لا توجد قواعد. أضف قاعدة واحدة على الأقل قبل بدء الفرز.")
            _uiState.update { it.copy(snackbarMessage = "أضف قاعدة واحدة على الأقل / Add at least one rule") }
            return
        }
        launchJob {
            val planned = engine.planCustomRulesSort(
                rootUris = roots,
                pickedFiles = state.pickedFiles,
                rules = state.rules,
                recursive = state.rulesRecursive,
                unmatchedPolicy = state.rulesUnmatchedPolicy,
                isCancelled = { stopFlag.get() }
            )
            if (stopFlag.get()) return@launchJob
            if (planned.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لم تطابق أي ملفات القواعد المحددة.")
                return@launchJob
            }
            if (state.dryRunEnabled) {
                val actions = planned.map { (file, folder) ->
                    DryRunAction(
                        type = DryRunActionType.MOVE_FILE,
                        fileName = file.name,
                        detail = "-> $folder",
                        sizeBytes = file.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة فرز القواعد (${planned.size} ملف)",
                            summary = "سيتم نقل ${planned.size} ملف وفق ${state.rules.size} قاعدة.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob {
                                    val batch = engine.executeMovesWithUndo("فرز القواعد المخصصة", roots, planned, state.rulesAutoEmpty, { stopFlag.get() }, ::appendLog)
                                    recordUndoBatch(batch)
                                }
                            }
                        )
                    )
                }
            } else {
                val batch = engine.executeMovesWithUndo("فرز القواعد المخصصة", roots, planned, state.rulesAutoEmpty, { stopFlag.get() }, ::appendLog)
                recordUndoBatch(batch)
            }
        }
    }

    fun undoBatch(batch: UndoBatch) {
        launchJob {
            engine.executeUndoBatch(batch, { stopFlag.get() }, ::appendLog)
            val remaining = _uiState.value.undoBatches.filterNot { it.id == batch.id }
            _uiState.update { it.copy(undoBatches = remaining) }
            prefs.saveUndoBatches(remaining)
        }
    }
}
