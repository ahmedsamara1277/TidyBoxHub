package com.tidyboxhub.app

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.text.method.ScrollingMovementMethod
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class MainActivity : Activity() {

    private lateinit var logView: TextView
    private lateinit var folderLabel: TextView
    private lateinit var rulesInput: EditText
    private lateinit var prefs: SharedPreferences
    private var root: DocumentFile? = null
    private var busy = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    companion object {
        val LEGAL_KEYWORDS = listOf(
            "حكم", "طعن", "قضية", "استئناف", "نقض", "دعوى", "عقد", "هوية", "جواز", "توكيل", "مذكرة"
        )
        val MEDIA_EXTS = setOf("jpg", "jpeg", "png", "bmp", "tif", "tiff", "mp4", "mp3", "wav")
        val SCAN_WORDS = listOf("scan", "صورة")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        setContentView(R.layout.activity_main)
        logView = findViewById(R.id.logView)
        logView.movementMethod = ScrollingMovementMethod()
        folderLabel = findViewById(R.id.folderLabel)
        rulesInput = findViewById(R.id.rulesInput)
        prefs = getPreferences(MODE_PRIVATE)

        findViewById<Button>(R.id.pickBtn).setOnClickListener { pickFolder() }
        findViewById<Button>(R.id.sortBtn).setOnClickListener { runTask { sortFixed(it) } }
        findViewById<Button>(R.id.rulesBtn).setOnClickListener { runTask { rulesSort(it) } }
        findViewById<Button>(R.id.dedupBtn).setOnClickListener { runTask { dedup(it) } }
        findViewById<Button>(R.id.emptyBtn).setOnClickListener { runTask { removeEmpty(it) } }

        val saved = prefs.getString("tree", null)
        if (saved != null) {
            try {
                root = DocumentFile.fromTreeUri(this, Uri.parse(saved))
                folderLabel.text = "📁 ${root?.name}"
                log("[+] تم استرجاع المجلد المحفوظ: ${root?.name}")
            } catch (e: Exception) {
                log("[!] تعذر استرجاع المجلد المحفوظ، أعد اختياره.", err = true)
            }
        }
    }

    private fun pickFolder() {
        try {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 11)
        } catch (e: Exception) {
            log("[!] تعذر فتح منتقي المجلدات: ${e.message}", err = true)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 11 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (e: SecurityException) {
                // some providers do not support persisting; continue anyway
            }
            prefs.edit().putString("tree", uri.toString()).apply()
            root = DocumentFile.fromTreeUri(this, uri)
            folderLabel.text = "📁 ${root?.name}"
            log("[+] تم اختيار المجلد: ${root?.name}")
        }
    }

    private fun log(msg: String, err: Boolean = false) {
        runOnUiThread { logView.append((if (err) "[!] " else "") + msg + "\n") }
    }

    private fun runTask(block: suspend (DocumentFile) -> Unit) {
        val r = root
        if (r == null) {
            log("[-] اختر مجلدًا أولًا.", err = true)
            return
        }
        if (busy) {
            log("[!] توجد عملية جارية بالفعل. انتظر انتهاءها.", err = true)
            return
        }
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block(r) }
            } catch (e: Exception) {
                log("[!] خطأ: ${e.message}", err = true)
            } finally {
                busy = false
            }
        }
    }

    private fun extOf(name: String): String = name.substringAfterLast('.', "").lowercase()

    private fun ensureDir(parent: DocumentFile, name: String): DocumentFile {
        parent.listFiles().firstOrNull { it.isDirectory && it.name == name }?.let { return it }
        return parent.createDirectory(name)
            ?: throw IllegalStateException("تعذر إنشاء المجلد: $name")
    }

    private fun processTree(
        dir: DocumentFile,
        skip: Set<Uri>,
        rel: String,
        action: (DocumentFile, String) -> Unit
    ) {
        for (f in dir.listFiles()) {
            if (f.isDirectory) {
                if (f.uri !in skip) processTree(f, skip, "$rel/${f.name}", action)
            } else {
                action(f, rel)
            }
        }
    }

    private fun moveInto(file: DocumentFile, destDir: DocumentFile) {
        var name = file.name ?: return
        if (destDir.findFile(name) != null) {
            val dot = name.lastIndexOf('.')
            val base = if (dot > 0) name.substring(0, dot) else name
            val ext = if (dot > 0) name.substring(dot) else ""
            name = "${base}_${(0..0xFFFF).random().toString(16)}$ext"
        }
        try {
            val parent = file.parentFile
            if (parent != null && Build.VERSION.SDK_INT >= 24) {
                val moved = DocumentsContract.moveDocument(
                    contentResolver, file.uri, parent.uri, destDir.uri
                )
                if (moved != null) return
            }
        } catch (e: Exception) {
            // fall through to copy+delete
        }
        try {
            val target = destDir.createFile(file.type ?: "application/octet-stream", name)
                ?: throw IllegalStateException("تعذر إنشاء الملف")
            contentResolver.openInputStream(file.uri)?.use { ins ->
                contentResolver.openOutputStream(target.uri)?.use { outs -> ins.copyTo(outs) }
            }
            file.delete()
        } catch (e: Exception) {
            log("[!] فشل نقل ${file.name}: ${e.message}", err = true)
        }
    }

    private suspend fun sortFixed(root: DocumentFile) = withContext(Dispatchers.IO) {
        log("[+] بدء الفرز التلقائي في: ${root.name}")
        val legal = ensureDir(root, "Legal_and_IDs")
        val media = ensureDir(root, "Media_and_Scans")
        val general = ensureDir(root, "General_Files")
        val skip = setOf(legal.uri, media.uri, general.uri)
        var moved = 0
        processTree(root, skip, "") { file, _ ->
            val name = file.name ?: return@processTree
            val lower = name.lowercase()
            val target = when {
                LEGAL_KEYWORDS.any { lower.contains(it) } -> legal
                extOf(name) in MEDIA_EXTS || SCAN_WORDS.any { lower.contains(it) } -> media
                else -> general
            }
            if (file.parentFile?.uri != target.uri) {
                moveInto(file, target)
                moved++
                if (moved % 20 == 0) log("[…] تم نقل $moved ملف حتى الآن")
            }
        }
        log("[✓] تم فرز $moved ملف في: ${root.name}")
    }

    private suspend fun rulesSort(root: DocumentFile) = withContext(Dispatchers.IO) {
        val lines = rulesInput.text.toString()
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains("=>") }
        if (lines.isEmpty()) {
            log("[-] أضف قاعدة واحدة على الأقل بالصيغة: كلمة => اسم_المجلد", err = true)
            return@withContext
        }
        val rules = lines.map { line ->
            val parts = line.split("=>", limit = 2)
            val keys = parts[0].trim().split(",", "،").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            keys to parts[1].trim()
        }
        val other = ensureDir(root, "Other_Files")
        val dirCache = HashMap<String, DocumentFile>()
        fun dirFor(name: String): DocumentFile = dirCache.getOrPut(name) { ensureDir(root, name) }
        var moved = 0
        log("[+] بدء الفرز وفق ${rules.size} قاعدة في: ${root.name}")
        processTree(root, emptySet<Uri>(), "") { file, relPath ->
            val name = file.name ?: return@processTree
            val lower = name.lowercase()
            val relLower = relPath.lowercase()
            val ext = "." + extOf(name)
            var target: DocumentFile? = null
            for ((keys, dest) in rules) {
                val hit = keys.any { k ->
                    when {
                        k.startsWith(".") -> ext == k
                        k.startsWith("/") -> relLower.contains(k.removePrefix("/"))
                        else -> lower.contains(k)
                    }
                }
                if (hit) {
                    target = dirFor(dest)
                    break
                }
            }
            val t = target ?: other
            if (file.parentFile?.uri != t.uri) {
                moveInto(file, t)
                moved++
                if (moved % 20 == 0) log("[…] تم نقل $moved ملف حتى الآن")
            }
        }
        log("[✓] تم فرز $moved ملف وفق ${rules.size} قاعدة.")
    }

    private fun hashOf(f: DocumentFile): String? = try {
        val md = MessageDigest.getInstance("SHA-256")
        val ins = contentResolver.openInputStream(f.uri) ?: return null
        ins.use {
            val buf = ByteArray(1 shl 16)
            while (true) {
                val n = it.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        null
    }

    private suspend fun dedup(root: DocumentFile) = withContext(Dispatchers.IO) {
        log("[+] بدء فحص التكرارات في: ${root.name}")
        val bySize = HashMap<Long, MutableList<DocumentFile>>()
        var total = 0
        processTree(root, emptySet<Uri>(), "") { f, _ ->
            val len = f.length()
            if (len > 0) {
                bySize.getOrPut(len) { mutableListOf() }.add(f)
                total++
            }
        }
        log("[+] فحص $total ملف...")
        val toDelete = ArrayList<DocumentFile>()
        for ((_, list) in bySize) {
            if (list.size < 2) continue
            val hashes = HashMap<String, DocumentFile>()
            for (f in list) {
                val h = hashOf(f) ?: continue
                val prev = hashes[h]
                if (prev == null) {
                    hashes[h] = f
                } else {
                    val keep = if (f.uri.toString().length < prev.uri.toString().length) f else prev
                    val drop = if (keep == f) prev else f
                    toDelete.add(drop)
                }
            }
        }
        var freed = 0L
        for (f in toDelete) {
            freed += f.length()
            f.delete()
        }
        if (toDelete.isEmpty()) log("[✓] لا توجد ملفات مكررة.")
        else log("[✓] تم حذف ${toDelete.size} ملف مكرر واستعادة ${freed / 1048576} MB.")
    }

    private suspend fun removeEmpty(root: DocumentFile) = withContext(Dispatchers.IO) {
        log("[+] بدء فحص المجلدات الفارغة في: ${root.name}")
        var removed = 0
        fun clean(dir: DocumentFile): Boolean {
            var empty = true
            for (f in dir.listFiles()) {
                if (f.isDirectory) {
                    if (!clean(f)) empty = false
                } else {
                    empty = false
                }
            }
            if (empty && dir.uri != root.uri) {
                if (dir.delete()) removed++
                return true
            }
            return false
        }
        clean(root)
        log("[✓] تم حذف $removed مجلد فارغ.")
    }
}
