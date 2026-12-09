package com.example.model

import java.util.UUID

enum class WorkspaceTab {
    DEDUP,
    SORT,
    PDF,
    CLEANUP,
    RULES
}

enum class AppLanguage {
    ARABIC,
    ENGLISH
}

enum class RuleType(val jsonKey: String) {
    FILENAME_KEYWORDS("كلمات مفتاحية في الاسم"),
    FILE_EXTENSIONS("امتدادات الملفات"),
    PATH_FRAGMENT("جزء من المسار");

    companion object {
        fun fromJsonKey(key: String): RuleType? = entries.firstOrNull { it.jsonKey == key.trim() }
    }
}

enum class UnmatchedPolicy {
    KEEP_IN_PLACE,
    MOVE_TO_OTHER_FILES
}

data class SortingRule(
    val id: String = UUID.randomUUID().toString(),
    val type: RuleType,
    val rawValue: String,
    val targetFolder: String
) {
    fun compileTokens(): List<String> {
        val tokens = rawValue.replace("،", ",")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return when (type) {
            RuleType.FILE_EXTENSIONS -> tokens.map { tok ->
                val lower = tok.lowercase()
                if (lower.startsWith(".")) lower else ".$lower"
            }.distinct()
            RuleType.PATH_FRAGMENT -> tokens.map { it.lowercase().replace("\\", "/") }
            RuleType.FILENAME_KEYWORDS -> tokens.map { it.lowercase() }
        }
    }

    fun matches(fileName: String, relativePath: String): Boolean {
        val compiled = compileTokens()
        if (compiled.isEmpty()) return false
        return when (type) {
            RuleType.FILE_EXTENSIONS -> {
                val dotIdx = fileName.lastIndexOf('.')
                val ext = if (dotIdx >= 0) fileName.substring(dotIdx).lowercase() else ""
                ext.isNotEmpty() && compiled.contains(ext)
            }
            RuleType.PATH_FRAGMENT -> {
                val norm = relativePath.replace("\\", "/").lowercase()
                compiled.any { frag -> norm.contains(frag) }
            }
            RuleType.FILENAME_KEYWORDS -> {
                val lowerName = fileName.lowercase()
                compiled.any { kw -> lowerName.contains(kw) }
            }
        }
    }
}

private object MiniJson {
    fun escape(s: String): String {
        val sb = StringBuilder(s.length + 8)
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u%04x".format(ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    class Parser(private val src: String) {
        private var pos = 0

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumberOrLiteral()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            val map = linkedMapOf<String, Any?>()
            pos++ // '{'
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (pos < src.length && src[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            pos++ // '['
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            if (pos < src.length && src[pos] == '"') pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') break
                if (c == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumberOrLiteral(): String {
            val start = pos
            while (pos < src.length && src[pos] !in charArrayOf(',', '}', ']', ' ', '\n', '\r', '\t')) {
                pos++
            }
            return src.substring(start, pos)
        }
    }
}

fun rulesToJson(rules: List<SortingRule>): String {
    if (rules.isEmpty()) return "[]"
    val items = rules.joinToString(",\n") { r ->
        "  {\n" +
            "    \"type\": ${MiniJson.escape(r.type.jsonKey)},\n" +
            "    \"value\": ${MiniJson.escape(r.rawValue)},\n" +
            "    \"target\": ${MiniJson.escape(r.targetFolder)}\n" +
            "  }"
    }
    return "[\n$items\n]"
}

@Suppress("UNCHECKED_CAST")
fun rulesFromJson(jsonString: String): List<SortingRule> {
    if (jsonString.isBlank()) return emptyList()
    val parsed = MiniJson.Parser(jsonString).parseValue() as? List<*> ?: return emptyList()
    val result = mutableListOf<SortingRule>()
    for (entry in parsed) {
        val map = entry as? Map<String, Any?> ?: continue
        val type = RuleType.fromJsonKey(map["type"]?.toString().orEmpty()) ?: continue
        val value = map["value"]?.toString()?.trim().orEmpty()
        val target = map["target"]?.toString()?.trim().orEmpty()
        if (value.isNotEmpty() && target.isNotEmpty()) {
            result.add(SortingRule(type = type, rawValue = value, targetFolder = target))
        }
    }
    return result
}

data class FolderEntry(
    val uriString: String,
    val displayName: String,
    val hasPermission: Boolean = true
)

data class PickedPdfFile(
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long
)

data class PickedSourceFile(
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val isPhotoPicker: Boolean = false
)

data class PdfExtractResult(
    val sourceUriString: String,
    val sourceName: String,
    val suggestedTxtName: String,
    val pageCount: Int,
    val text: String
)

enum class DedupMode {
    EXACT_CONTENT,
    SIMILAR_IMAGES
}

enum class ImageSimilarityThreshold(val maxHammingDistance: Int, val minPercent: Int) {
    STRICT_98(1, 98),
    HIGH_95(3, 95),
    MEDIUM_90(6, 90),
    LOOSE_85(10, 85)
}

data class SimilarImageCandidate(
    val file: SafFileItem,
    val dHash: Long,
    val width: Int,
    val height: Int,
    val similarityPercent: Int,
    val isBestOriginal: Boolean,
    val selectedForDeletion: Boolean
)

data class SimilarImageGroup(
    val groupId: String = UUID.randomUUID().toString(),
    val items: List<SimilarImageCandidate>
)

data class SafFileItem(
    val treeUriString: String,
    val documentId: String,
    val parentDocumentId: String,
    val name: String,
    val relativePath: String,
    val sizeBytes: Long,
    val mimeType: String
)

enum class DryRunActionType {
    DELETE_DUPLICATE,
    MOVE_FILE,
    MERGE_PDF,
    EXTRACT_TXT,
    DELETE_EMPTY_DIR
}

data class DryRunAction(
    val type: DryRunActionType,
    val fileName: String,
    val detail: String,
    val sizeBytes: Long = 0L
)

data class DryRunPlan(
    val operationId: String = UUID.randomUUID().toString(),
    val title: String,
    val summary: String,
    val actions: List<DryRunAction>,
    val estimatedReclaimBytes: Long = 0L,
    val executeAction: () -> Unit
)

data class UndoMoveEntry(
    val treeUriString: String,
    val currentParentDocId: String,
    val originalParentDocId: String,
    val originalName: String,
    val currentName: String
)

data class UndoBatch(
    val id: String = UUID.randomUUID().toString(),
    val timestampLabel: String,
    val operationName: String,
    val entries: List<UndoMoveEntry>
)

fun undoBatchesToJson(batches: List<UndoBatch>): String {
    if (batches.isEmpty()) return "[]"
    val items = batches.joinToString(",") { batch ->
        val entriesJson = batch.entries.joinToString(",") { e ->
            "{\"treeUriString\":${MiniJson.escape(e.treeUriString)}," +
                "\"currentParentDocId\":${MiniJson.escape(e.currentParentDocId)}," +
                "\"originalParentDocId\":${MiniJson.escape(e.originalParentDocId)}," +
                "\"originalName\":${MiniJson.escape(e.originalName)}," +
                "\"currentName\":${MiniJson.escape(e.currentName)}}"
        }
        "{\"id\":${MiniJson.escape(batch.id)}," +
            "\"timestampLabel\":${MiniJson.escape(batch.timestampLabel)}," +
            "\"operationName\":${MiniJson.escape(batch.operationName)}," +
            "\"entries\":[$entriesJson]}"
    }
    return "[$items]"
}

@Suppress("UNCHECKED_CAST")
fun undoBatchesFromJson(jsonString: String): List<UndoBatch> {
    if (jsonString.isBlank()) return emptyList()
    val parsed = MiniJson.Parser(jsonString).parseValue() as? List<*> ?: return emptyList()
    val result = mutableListOf<UndoBatch>()
    for (item in parsed) {
        val obj = item as? Map<String, Any?> ?: continue
        val entriesRaw = obj["entries"] as? List<*> ?: continue
        val entries = entriesRaw.mapNotNull { rawEntry ->
            val e = rawEntry as? Map<String, Any?> ?: return@mapNotNull null
            UndoMoveEntry(
                treeUriString = e["treeUriString"]?.toString().orEmpty(),
                currentParentDocId = e["currentParentDocId"]?.toString().orEmpty(),
                originalParentDocId = e["originalParentDocId"]?.toString().orEmpty(),
                originalName = e["originalName"]?.toString().orEmpty(),
                currentName = e["currentName"]?.toString().orEmpty()
            )
        }
        if (entries.isNotEmpty()) {
            result.add(
                UndoBatch(
                    id = obj["id"]?.toString().orEmpty(),
                    timestampLabel = obj["timestampLabel"]?.toString().orEmpty(),
                    operationName = obj["operationName"]?.toString().orEmpty(),
                    entries = entries
                )
            )
        }
    }
    return result
}

enum class LogLevel {
    INFO,
    SUCCESS,
    WARN,
    ERROR,
    PROGRESS
}

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val prefix: String,
    val message: String,
    val level: LogLevel
)
