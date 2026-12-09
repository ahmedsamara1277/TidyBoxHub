package com.example.engine

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import com.example.model.SafFileItem
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

enum class QuickFolderTarget(val docPath: String) {
    CAMERA("DCIM/Camera"),
    DCIM("DCIM"),
    PICTURES("Pictures"),
    DOCUMENTS("Documents"),
    DOWNLOADS("Download")
}

data class SafDirNode(
    val documentId: String,
    val parentDocumentId: String?,
    val name: String,
    val relativePath: String
)

object HashingEngine {

    fun partialHash(input: InputStream, sizeBytes: Long): String {
        val digest = MessageDigest.getInstance("MD5")
        val buffer = ByteArray(8192)
        val read = input.read(buffer)
        if (read > 0) {
            digest.update(buffer, 0, read)
        }
        digest.update(sizeBytes.toString().toByteArray(Charsets.UTF_8))
        return digest.digest().toHexString()
    }

    fun fullContentHash(input: InputStream, isCancelled: () -> Boolean): String? {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(1024 * 1024)
        while (true) {
            if (isCancelled()) return null
            val read = input.read(buffer)
            if (read == -1) break
            if (read > 0) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHexString()
    }

    fun shortPathHash(path: String): String {
        val digest = MessageDigest.getInstance("MD5")
        val bytes = digest.digest(path.toByteArray(Charsets.UTF_8))
        return bytes.toHexString().take(6)
    }

    /**
     * Computes a 64-bit Difference Hash (dHash) from a 9x8 grayscale luminance array.
     * Row-major order: index = y * 9 + x, for y in 0..7 and x in 0..8.
     */
    fun computeDHashFromLuminance(luma9x8: IntArray): Long {
        require(luma9x8.size == 72) { "Expected 9x8 (72) luminance samples" }
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            val rowOffset = y * 9
            for (x in 0 until 8) {
                if (luma9x8[rowOffset + x] > luma9x8[rowOffset + x + 1]) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        return hash
    }

    fun hammingDistance(hashA: Long, hashB: Long): Int {
        return java.lang.Long.bitCount(hashA xor hashB)
    }

    fun similarityPercent(hashA: Long, hashB: Long): Int {
        val dist = hammingDistance(hashA, hashB)
        return (((64 - dist) / 64.0) * 100.0).roundToInt().coerceIn(0, 100)
    }

    private fun ByteArray.toHexString(): String {
        val sb = StringBuilder(size * 2)
        for (b in this) {
            val i = b.toInt() and 0xFF
            if (i < 16) sb.append('0')
            sb.append(i.toString(16))
        }
        return sb.toString()
    }
}

class SafFileSystem(private val context: Context) {

    private val resolver: ContentResolver = context.contentResolver

    companion object {
        fun buildQuickFolderInitialUri(target: QuickFolderTarget): Uri? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
            return runCatching {
                DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:${target.docPath}"
                )
            }.getOrNull()
        }
    }

    fun getTreeDisplayName(treeUri: Uri): String {
        return try {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            resolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
            treeDocId.substringAfterLast(':').ifBlank { treeUri.lastPathSegment ?: "Folder" }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed to read display name for $treeUri", e)
            treeUri.lastPathSegment ?: "Folder"
        }
    }

    fun listImmediateChildren(
        treeUri: Uri,
        parentDocId: String
    ): List<Triple<String, String, Triple<String, Long, Boolean>>> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )
        val items = mutableListOf<Triple<String, String, Triple<String, Long, Boolean>>>()
        try {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) ?: continue else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: continue else continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    items.add(Triple(docId, name, Triple(mime, size, isDir)))
                }
            }
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Error listing children for $parentDocId", e)
        }
        return items
    }

    fun scanFiles(
        treeUri: Uri,
        recursive: Boolean,
        isCancelled: () -> Boolean,
        onVisitedCount: ((Int) -> Unit)? = null
    ): List<SafFileItem> {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = getTreeDisplayName(treeUri)
        val result = mutableListOf<SafFileItem>()
        val stack = ArrayDeque<Pair<String, String>>()
        stack.addLast(rootDocId to rootName)

        var visited = 0
        while (stack.isNotEmpty()) {
            if (isCancelled()) break
            val (currentDocId, currentPath) = stack.removeLast()
            val children = listImmediateChildren(treeUri, currentDocId)
            for ((docId, name, meta) in children) {
                if (isCancelled()) break
                val (mime, size, isDir) = meta
                val relPath = "$currentPath/$name"
                if (isDir) {
                    if (recursive) {
                        stack.addLast(docId to relPath)
                    }
                } else {
                    result.add(
                        SafFileItem(
                            treeUriString = treeUri.toString(),
                            documentId = docId,
                            parentDocumentId = currentDocId,
                            name = name,
                            relativePath = relPath,
                            sizeBytes = size,
                            mimeType = mime
                        )
                    )
                    visited++
                    if (onVisitedCount != null && visited % 250 == 0) {
                        onVisitedCount(visited)
                    }
                }
            }
        }
        return result
    }

    fun scanDirectoriesBottomUp(
        treeUri: Uri,
        recursive: Boolean,
        isCancelled: () -> Boolean
    ): List<SafDirNode> {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = getTreeDisplayName(treeUri)
        val allDirs = mutableListOf<SafDirNode>()
        val queue = ArrayDeque<SafDirNode>()
        val rootNode = SafDirNode(rootDocId, null, rootName, rootName)
        queue.addLast(rootNode)
        allDirs.add(rootNode)

        while (queue.isNotEmpty()) {
            if (isCancelled()) break
            val current = queue.removeFirst()
            if (!recursive && current.documentId != rootDocId) continue
            val children = listImmediateChildren(treeUri, current.documentId)
            for ((docId, name, meta) in children) {
                if (isCancelled()) break
                if (meta.third) {
                    val childNode = SafDirNode(
                        documentId = docId,
                        parentDocumentId = current.documentId,
                        name = name,
                        relativePath = "${current.relativePath}/$name"
                    )
                    allDirs.add(childNode)
                    if (recursive) {
                        queue.addLast(childNode)
                    }
                }
            }
        }
        return allDirs
    }

    fun findOrCreateSubfolder(
        treeUri: Uri,
        parentDocId: String,
        folderPathName: String
    ): String? {
        val segments = folderPathName.replace("\\", "/")
            .split("/")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        var currentParent = parentDocId
        for (segment in segments) {
            val existing = listImmediateChildren(treeUri, currentParent)
                .firstOrNull { (_, name, meta) -> meta.third && name == segment }
            if (existing != null) {
                currentParent = existing.first
            } else {
                val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, currentParent)
                val createdUri = try {
                    DocumentsContract.createDocument(
                        resolver,
                        parentUri,
                        DocumentsContract.Document.MIME_TYPE_DIR,
                        segment
                    )
                } catch (e: Exception) {
                    Log.e("SafFileSystem", "Failed to create folder $segment", e)
                    null
                } ?: return null
                currentParent = DocumentsContract.getDocumentId(createdUri)
            }
        }
        return currentParent
    }

    fun findChildByName(treeUri: Uri, parentDocId: String, name: String): String? {
        return listImmediateChildren(treeUri, parentDocId)
            .firstOrNull { (_, childName, _) -> childName == name }
            ?.first
    }

    fun resolveCollisionFreeName(
        treeUri: Uri,
        dstParentDocId: String,
        originalName: String,
        uniqueKey: String
    ): String {
        val existingNames = listImmediateChildren(treeUri, dstParentDocId).map { it.second }.toSet()
        if (!existingNames.contains(originalName)) return originalName
        val dotIdx = originalName.lastIndexOf('.')
        val base = if (dotIdx > 0) originalName.substring(0, dotIdx) else originalName
        val ext = if (dotIdx > 0) originalName.substring(dotIdx) else ""
        val suffix = HashingEngine.shortPathHash(uniqueKey)
        var candidate = "${base}_$suffix$ext"
        var counter = 1
        while (existingNames.contains(candidate)) {
            candidate = "${base}_${suffix}_$counter$ext"
            counter++
        }
        return candidate
    }

    fun moveFile(
        treeUri: Uri,
        fileDocId: String,
        srcParentDocId: String,
        dstParentDocId: String,
        currentName: String,
        desiredName: String,
        mimeType: String
    ): Boolean {
        if (srcParentDocId == dstParentDocId && currentName == desiredName) return true
        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, fileDocId)
        val srcParentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, srcParentDocId)
        val dstParentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, dstParentDocId)

        // Try native SAF moveDocument first when name does not need to change
        if (currentName == desiredName) {
            try {
                val movedUri = DocumentsContract.moveDocument(
                    resolver,
                    fileUri,
                    srcParentUri,
                    dstParentUri
                )
                if (movedUri != null) return true
            } catch (_: Exception) {
                // Fallback to stream copy + delete
            }
        }

        val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
        val newUri = try {
            DocumentsContract.createDocument(resolver, dstParentUri, resolvedMime, desiredName)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Create destination doc failed: $desiredName", e)
            null
        } ?: return false

        val copied = try {
            resolver.openInputStream(fileUri)?.use { input ->
                resolver.openOutputStream(newUri)?.use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                    true
                } ?: false
            } ?: false
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Copy failed for $currentName", e)
            false
        }

        if (!copied) {
            try {
                DocumentsContract.deleteDocument(resolver, newUri)
            } catch (_: Exception) {
            }
            return false
        }

        return try {
            DocumentsContract.deleteDocument(resolver, fileUri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Delete source after copy failed for $currentName", e)
            false
        }
    }

    fun deleteFile(treeUri: Uri, docId: String): Boolean {
        return try {
            val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            DocumentsContract.deleteDocument(resolver, uri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Delete failed for $docId", e)
            false
        }
    }

    fun deleteEmptySubdirectories(
        treeUri: Uri,
        keepDocIds: Set<String>,
        isCancelled: () -> Boolean
    ): Int {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val allDirs = scanDirectoriesBottomUp(treeUri, recursive = true, isCancelled = isCancelled)
        // Deepest paths first
        val sortedDirs = allDirs
            .filter { it.documentId != rootDocId }
            .sortedByDescending { it.relativePath.count { ch -> ch == '/' } }

        var deleted = 0
        for (dir in sortedDirs) {
            if (isCancelled()) break
            if (keepDocIds.contains(dir.documentId)) continue
            val children = listImmediateChildren(treeUri, dir.documentId)
            if (children.isEmpty()) {
                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, dir.documentId)
                try {
                    if (DocumentsContract.deleteDocument(resolver, uri)) {
                        deleted++
                    }
                } catch (_: Exception) {
                }
            }
        }
        return deleted
    }

    fun createNewFileAndWrite(
        treeUri: Uri,
        parentDocId: String,
        mimeType: String,
        displayName: String,
        writer: (OutputStream) -> Unit
    ): Boolean {
        val existingId = findChildByName(treeUri, parentDocId, displayName)
        if (existingId != null) {
            deleteFile(treeUri, existingId)
        }
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val docUri = try {
            DocumentsContract.createDocument(resolver, parentUri, mimeType, displayName)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed to create $displayName", e)
            null
        } ?: return false

        return try {
            resolver.openOutputStream(docUri)?.use { out ->
                writer(out)
                out.flush()
                true
            } ?: false
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed to write $displayName", e)
            false
        }
    }

    fun openInputStream(treeUri: Uri, docId: String): InputStream? {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        return try {
            resolver.openInputStream(docUri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Cannot open stream for $docId", e)
            null
        }
    }

    fun openDirectInputStream(uri: Uri): InputStream? {
        return try {
            resolver.openInputStream(uri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Cannot open direct input stream for $uri", e)
            null
        }
    }

    fun openDirectOutputStream(uri: Uri): OutputStream? {
        return try {
            resolver.openOutputStream(uri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Cannot open direct output stream for $uri", e)
            null
        }
    }

    fun getSingleDocumentMeta(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "document.pdf"
        var size = 0L
        try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        val queriedName = cursor.getString(nameIdx)
                        if (!queriedName.isNullOrBlank()) name = queriedName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed querying metadata for $uri", e)
        }
        return name to size
    }

    fun decodeImageBoundsAndDHash(treeUri: Uri, docId: String): Triple<Long, Int, Int>? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openInputStream(treeUri, docId)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > 128 && origH / sampleSize > 128) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openInputStream(treeUri, docId)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        return try {
            val scaled = Bitmap.createScaledBitmap(decoded, 9, 8, true)
            if (scaled !== decoded) {
                decoded.recycle()
            }
            try {
                val pixels = IntArray(72)
                scaled.getPixels(pixels, 0, 9, 0, 0, 9, 8)
                val luma = IntArray(72) { idx ->
                    val c = pixels[idx]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    ((299 * r + 587 * g + 114 * b) / 1000)
                }
                val dHash = HashingEngine.computeDHashFromLuminance(luma)
                Triple(dHash, origW, origH)
            } finally {
                scaled.recycle()
            }
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed computing dHash for $docId", e)
            null
        }
    }

    fun loadThumbnailBitmap(treeUri: Uri, docId: String, maxSizePx: Int = 240): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openInputStream(treeUri, docId)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        val maxDim = max(origW, origH)
        while (maxDim / sampleSize > maxSizePx * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return try {
            openInputStream(treeUri, docId)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed loading thumbnail for $docId", e)
            null
        }
    }

    fun getSingleDocumentMetaWithMime(uri: Uri): Triple<String, Long, String> {
        val mime = runCatching { resolver.getType(uri) }.getOrNull().orEmpty()
        var name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null }
            ?: if (mime.startsWith("image/", ignoreCase = true)) "photo.jpg" else "file"
        var size = 0L
        try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        val queriedName = cursor.getString(nameIdx)
                        if (!queriedName.isNullOrBlank()) name = queriedName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed querying metadata for $uri", e)
        }
        if (size <= 0L) {
            size = runCatching {
                openDirectInputStream(uri)?.use { input ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val r = input.read(buf)
                        if (r <= 0) break
                        total += r
                    }
                    total
                } ?: 0L
            }.getOrDefault(0L)
        }
        return Triple(name, size, mime)
    }

    fun decodeImageBoundsAndDHashDirect(uri: Uri): Triple<Long, Int, Int>? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openDirectInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > 128 && origH / sampleSize > 128) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openDirectInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        return try {
            val scaled = Bitmap.createScaledBitmap(decoded, 9, 8, true)
            if (scaled !== decoded) decoded.recycle()
            try {
                val pixels = IntArray(72)
                scaled.getPixels(pixels, 0, 9, 0, 0, 9, 8)
                val luma = IntArray(72) { idx ->
                    val c = pixels[idx]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    ((299 * r + 587 * g + 114 * b) / 1000)
                }
                val dHash = HashingEngine.computeDHashFromLuminance(luma)
                Triple(dHash, origW, origH)
            } finally {
                scaled.recycle()
            }
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed computing direct dHash for $uri", e)
            null
        }
    }

    fun loadThumbnailBitmapDirect(uri: Uri, maxSizePx: Int = 240): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openDirectInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        val maxDim = max(origW, origH)
        while (maxDim / sampleSize > maxSizePx * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return try {
            openDirectInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed loading direct thumbnail for $uri", e)
            null
        }
    }

    fun deleteDirectUri(uri: Uri): Boolean {
        if (DocumentsContract.isDocumentUri(context, uri)) {
            val deletedDoc = runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)
            if (deletedDoc) return true
        }
        return runCatching { resolver.delete(uri, null, null) > 0 }.getOrDefault(false)
    }

    fun copyDirectUriToFolder(
        srcUri: Uri,
        dstTreeUri: Uri,
        dstParentDocId: String,
        desiredName: String,
        mimeType: String
    ): Boolean {
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(dstTreeUri, dstParentDocId)
        val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
        val newUri = try {
            DocumentsContract.createDocument(resolver, parentUri, resolvedMime, desiredName)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed creating dest file $desiredName", e)
            null
        } ?: return false

        val copied = try {
            openDirectInputStream(srcUri)?.use { input ->
                resolver.openOutputStream(newUri)?.use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                    true
                } ?: false
            } ?: false
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed copying direct file $desiredName", e)
            false
        }
        if (!copied) {
            runCatching { DocumentsContract.deleteDocument(resolver, newUri) }
        }
        return copied
    }
}
