package com.tidyboxhub.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.text.method.ScrollingMovementMethod
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class MainActivity : Activity() {

    private lateinit var logView: TextView
    private lateinit var folderLabel: TextView
    private lateinit var selectedLabel: TextView
    private lateinit var permBtn: Button
    private lateinit var permHint: TextView
    private lateinit var rulesInput: EditText
    private lateinit var listContainer: LinearLayout
    private var currentDir: File = Environment.getExternalStorageDirectory()
    private val selected = LinkedHashSet<String>()
    private var busy = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    companion object {
        const val REQ_LEGACY_STORAGE = 21
        val LEGAL_KEYWORDS = listOf(
            "حكم", "طعن", "قضية", "استئناف", "نقض", "دعوى", "عقد", "هوية", "جواز", "توكيل", "مذكرة"
        )
        val MEDIA_EXTS = setOf("jpg", "jpeg", "png", "bmp", "tif", "tiff", "mp4", "mp3", "wav")
        val SCAN_WORDS = listOf("scan", "صورة")
        const val TRASH_NAME = "TidyBoxHub_SafeTrash"
        val SYSTEM_DIRS = setOf(
            "\$recycle.bin", "system volume information", "lost.dir", ".trash", ".trashes",
            ".spotlight-v100", ".fseventsd", ".thumbnails", ".android_secure", "appdata",
            "proc", "sys", "dev", "cores"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        setContentView(R.layout.activity_main)
        logView = findViewById(R.id.logView)
        logView.movementMethod = ScrollingMovementMethod()
        folderLabel = findViewById(R.id.folderLabel)
        selectedLabel = findViewById(R.id.selectedLabel)
        permBtn = findViewById(R.id.permBtn)
        permHint = findViewById(R.id.permHint)
        rulesInput = findViewById(R.id.rulesInput)
        listContainer = findViewById(R.id.folderList)

        findViewById<Button>(R.id.selectAllBtn).setOnClickListener { setAllVisible(true) }
        findViewById<Button>(R.id.clearSelBtn).setOnClickListener { setAllVisible(false) }
        findViewById<Button>(R.id.upBtn).setOnClickListener { goUp() }
        findViewById<Button>(R.id.dedupBtn).setOnClickListener {
            confirmThen("إزالة المكررات", "سيتم نقل الملفات المكررة إلى سلة الأمان (قابلة للاسترجاع). هل تريد البدء؟") { runTask { dedup(it) } }
        }
        findViewById<Button>(R.id.sortBtn).setOnClickListener {
            confirmThen("الفرز والتصنيف", "سيتم تصنيف الملفات ونقلها إلى مجلدات حسب النوع. هل تريد البدء؟") { runTask { sortFixed(it) } }
        }
        findViewById<Button>(R.id.rulesBtn).setOnClickListener {
            confirmThen("فرز وفق القواعد", "سيتم نقل الملفات وفق القواعد المدخلة. هل تريد البدء؟") { runTask { rulesSort(it) } }
        }
        findViewById<Button>(R.id.emptyBtn).setOnClickListener {
            confirmThen("حذف المجلدات الفارغة", "سيتم حذف المجلدات الفارغة فقط (لا يُحذف أي ملف). هل تريد البدء؟") { runTask { removeEmpty(it) } }
        }
        findViewById<Button>(R.id.restoreBtn).setOnClickListener { runTask { restoreTrash(it) } }
        findViewById<Button>(R.id.purgeBtn).setOnClickListener {
            confirmThen("حذف نهائي", "سيتم حذف جميع ملفات سلة الأمان في المجلدات المحددة نهائيًا ولا يمكن التراجع! هل أنت متأكد؟") { runTask { purgeTrash(it) } }
        }
        permBtn.setOnClickListener { requestAllFiles() }

        refreshPermUi()
        refreshList()
        log("[+] مرحبًا! علّم المجلدات المطلوبة من القائمة (أو اضغط اختيار الكل) ثم شغّل إحدى العمليات.")
        log("[i] اضغط على اسم المجلد للدخول إليه، وزر الرجوع للصعود للمجلد الأعلى.")
    }

    override fun onResume() {
        super.onResume()
        refreshPermUi()
        refreshList()
    }

    private fun hasAllFiles(): Boolean =
        if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    private fun requestAllFiles() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            } else {
                requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), REQ_LEGACY_STORAGE)
            }
        } catch (e: Exception) {
            try {
                if (Build.VERSION.SDK_INT >= 30) {
                    startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                }
            } catch (e2: Exception) {
                log("[!] تعذر فتح إعدادات الصلاحيات.", err = true)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_LEGACY_STORAGE) {
            refreshPermUi()
            refreshList()
        }
    }

    private fun refreshPermUi() {
        val ok = hasAllFiles()
        permBtn.visibility = if (ok) View.GONE else View.VISIBLE
        permHint.visibility = if (ok) View.GONE else View.VISIBLE
    }

    private fun refreshList() {
        folderLabel.text = "المسار الحالي: ${currentDir.absolutePath}"
        selectedLabel.text = "المجلدات المحددة للمعالجة: ${selected.size}"
        listContainer.removeAllViews()
        val dirs = currentDir.listFiles { f -> f.isDirectory }
            ?.sortedBy { it.name.lowercase() }
        if (dirs == null) {
            log("[!] لا يمكن قراءة هذا المسار. تأكد من منح صلاحية الوصول لكل الملفات.", err = true)
            return
        }
        if (dirs.isEmpty()) {
            val t = TextView(this)
            t.text = "(لا توجد مجلدات فرعية هنا)"
            t.setTextColor(0xFF64748B.toInt())
            listContainer.addView(t)
            return
        }
        for (d in dirs) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(0, 8, 0, 8)
            val cb = CheckBox(this)
            cb.isChecked = selected.contains(d.absolutePath)
            cb.setOnCheckedChangeListener { _, checked ->
                if (checked) selected.add(d.absolutePath) else selected.remove(d.absolutePath)
                selectedLabel.text = "المجلدات المحددة للمعالجة: ${selected.size}"
            }
            val name = TextView(this)
            name.text = "📁 ${d.name}"
            name.setTextColor(0xFF38BDF8.toInt())
            name.textSize = 16f
            name.setPadding(12, 0, 12, 0)
            name.setOnClickListener {
                if (d.canRead()) {
                    currentDir = d
                    refreshList()
                } else {
                    log("[!] لا يمكن قراءة هذا المجلد (محمي بالنظام).", err = true)
                }
            }
            row.addView(cb)
            row.addView(name)
            listContainer.addView(row)
        }
    }

    private fun setAllVisible(checked: Boolean) {
        for (i in 0 until listContainer.childCount) {
            val row = listContainer.getChildAt(i) as? LinearLayout ?: continue
            val cb = row.getChildAt(0) as? CheckBox ?: continue
            cb.isChecked = checked
        }
        log(if (checked) "[+] تم اختيار كل مجلدات المسار الحالي." else "[+] تم إلغاء تحديد كل المجلدات.")
    }

    private fun goUp() {
        val parent = currentDir.parentFile
        if (parent != null && parent.canRead()) {
            currentDir = parent
            refreshList()
        } else {
            log("[!] وصلت لأعلى مستوى متاح.", err = true)
        }
    }

    private fun log(msg: String, err: Boolean = false) {
        runOnUiThread { logView.append((if (err) "[!] " else "") + msg + "\n") }
    }

    private fun runTask(block: suspend (List<File>) -> Unit) {
        if (!hasAllFiles()) {
            log("[-] امنح صلاحية الوصول لكل الملفات أولًا (الزر أعلى الشاشة).", err = true)
            return
        }
        val roots = selected.map { File(it) }.filter { it.isDirectory }
        if (roots.isEmpty()) {
            log("[-] علّم مجلدًا واحدًا على الأقل من القائمة.", err = true)
            return
        }
        if (busy) {
            log("[!] توجد عملية جارية بالفعل. انتظر انتهاءها.", err = true)
            return
        }
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block(roots) }
            } catch (e: Exception) {
                log("[!] خطأ: ${e.message}", err = true)
            } finally {
                busy = false
            }
        }
    }

    private fun extOf(name: String): String = name.substringAfterLast('.', "").lowercase()

    private fun ensureDir(parent: File, name: String): File {
        val d = File(parent, name)
        if (!d.exists()) d.mkdirs()
        return d
    }

    private fun walkFiles(dir: File, rel: String, skip: Set<File>, action: (File, String) -> Unit) {
        val children = dir.listFiles() ?: return
        for (f in children) {
            if (f.isDirectory) {
                if (f !in skip && !isProtectedDir(f)) walkFiles(f, "$rel/${f.name}", skip, action)
            } else {
                action(f, rel)
            }
        }
    }

    private fun isProtectedDir(d: File): Boolean {
        val name = d.name.lowercase()
        if (name == TRASH_NAME || name in SYSTEM_DIRS) return true
        if (name == "Android" && listOf("data", "obb").any { File(d, it).isDirectory }) return true
        return false
    }

    private fun confirmThen(title: String, message: String, onYes: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("بدء ✅") { _, _ -> onYes() }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun moveToTrash(file: File, root: File, stamp: String): Boolean {
        val batch = File(File(root, TRASH_NAME), stamp)
        val rel = file.relativeTo(root)
        var dest = File(batch, rel)
        var n = 2
        while (dest.exists()) {
            dest = File(batch, "${rel}__$n")
            n++
        }
        dest.parentFile?.mkdirs()
        return if (file.renameTo(dest)) {
            true
        } else {
            try {
                file.copyTo(dest, overwrite = false)
                file.delete()
                true
            } catch (e: Exception) {
                log("[!] فشل نقل ${file.name} إلى سلة الأمان: ${e.message}", err = true)
                false
            }
        }
    }

    private fun moveInto(file: File, destDir: File) {
        var name = file.name
        if (File(destDir, name).exists()) {
            val dot = name.lastIndexOf('.')
            val base = if (dot > 0) name.substring(0, dot) else name
            val ext = if (dot > 0) name.substring(dot) else ""
            name = "${base}_${(0..0xFFFF).random().toString(16)}$ext"
        }
        val target = File(destDir, name)
        if (!file.renameTo(target)) {
            try {
                file.copyTo(target, overwrite = false)
                file.delete()
            } catch (e: Exception) {
                log("[!] فشل نقل ${file.name}: ${e.message}", err = true)
            }
        }
    }

    private suspend fun sortFixed(roots: List<File>) = withContext(Dispatchers.IO) {
        var moved = 0
        for (root in roots) {
            log("[+] الفرز التلقائي في: ${root.absolutePath}")
            val legal = ensureDir(root, "Legal_and_IDs")
            val media = ensureDir(root, "Media_and_Scans")
            val general = ensureDir(root, "General_Files")
            val skip = setOf(legal, media, general)
            walkFiles(root, "", skip) { file, _ ->
                val lower = file.name.lowercase()
                val target = when {
                    LEGAL_KEYWORDS.any { lower.contains(it) } -> legal
                    extOf(file.name) in MEDIA_EXTS || SCAN_WORDS.any { lower.contains(it) } -> media
                    else -> general
                }
                if (file.parentFile != target) {
                    moveInto(file, target)
                    moved++
                    if (moved % 20 == 0) log("[…] تم نقل $moved ملف حتى الآن")
                }
            }
        }
        log("[✓] تم فرز $moved ملف.")
    }

    private suspend fun rulesSort(roots: List<File>) = withContext(Dispatchers.IO) {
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
            val keys = parts[0].trim().lowercase()
                .split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
            keys to parts[1].trim()
        }
        var moved = 0
        for (root in roots) {
            log("[+] الفرز وفق ${rules.size} قاعدة في: ${root.absolutePath}")
            val dirCache = HashMap<String, File>()
            fun dirFor(name: String): File = dirCache.getOrPut(name) { ensureDir(root, name) }
            val other = ensureDir(root, "Other_Files")
            walkFiles(root, "", emptySet()) { file, rel ->
                val lower = file.name.lowercase()
                val relLower = rel.lowercase()
                val ext = "." + extOf(file.name)
                var target: File? = null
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
                if (file.parentFile != t) {
                    moveInto(file, t)
                    moved++
                    if (moved % 20 == 0) log("[…] تم نقل $moved ملف حتى الآن")
                }
            }
        }
        log("[✓] تم فرز $moved ملف وفق ${rules.size} قاعدة.")
    }

    private fun hashOf(f: File): String? = try {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { ins ->
            val buf = ByteArray(1 shl 16)
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        null
    }

    private suspend fun dedup(roots: List<File>) = withContext(Dispatchers.IO) {
        log("[+] فحص التكرارات عبر ${roots.size} مجلد مضمّنة معًا (كأنها مجلد واحد)")
        val bySize = HashMap<Long, MutableList<File>>()
        val rootOf = HashMap<File, File>()
        var count = 0
        for (root in roots) {
            walkFiles(root, "", emptySet()) { f, _ ->
                if (f.length() > 0) {
                    bySize.getOrPut(f.length()) { mutableListOf() }.add(f)
                    rootOf[f] = root
                    count++
                }
            }
        }
        log("[+] فحص $count ملف...")
        val toDelete = ArrayList<Pair<File, File>>()
        for ((_, list) in bySize) {
            if (list.size < 2) continue
            val hashes = HashMap<String, File>()
            for (f in list) {
                val h = hashOf(f) ?: continue
                val prev = hashes[h]
                if (prev == null) {
                    hashes[h] = f
                } else {
                    val dup = if (keep == f) prev else f
                    toDelete.add(dup to (rootOf[dup] ?: roots.first()))
                }
            }
        }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
        var freed = 0L
        var moved = 0
        for ((f, root) in toDelete) {
            freed += f.length()
            if (moveToTrash(f, root, stamp)) moved++
            else log("[!] تعذر النقل إلى السلة: ${f.absolutePath}", err = true)
        }
        if (toDelete.isEmpty()) log("[✓] لا توجد ملفات مكررة.")
        else {
            log("[✓] تم نقل $moved ملف مكرر إلى سلة الأمان واستعادة ${freed / 1048576} MB.")
            log("[↩️] للاسترجاع: زر «استرجاع من سلة الأمان».")
        }
    }

    private suspend fun restoreTrash(roots: List<File>) = withContext(Dispatchers.IO) {
        var restored = 0
        for (root in roots) {
            val trash = File(root, TRASH_NAME)
            if (!trash.isDirectory) continue
            trash.listFiles()?.filter { it.isDirectory }?.forEach { batch ->
                batch.walkTopDown().filter { it.isFile && it.name != "manifest.tsv" }.forEach { f ->
                    val rel = f.relativeTo(batch)
                    var target = File(root, rel)
                    var n = 2
                    while (target.exists()) {
                        target = File(root, "${rel}__مسترجع$n")
                        n++
                    }
                    target.parentFile?.mkdirs()
                    if (f.renameTo(target) || runCatching { f.copyTo(target, overwrite = false); f.delete() }.isSuccess) {
                        restored++
                    } else {
                        log("[!] تعذّر استرجاع: ${f.name}", err = true)
                    }
                }
            }
            trash.deleteRecursively()
        }
        log("[↩️] اكتمل الاسترجاع: $restored ملف عاد إلى مكانه الأصلي.")
    }

    private suspend fun purgeTrash(roots: List<File>) = withContext(Dispatchers.IO) {
        var purged = 0
        for (root in roots) {
            val trash = File(root, TRASH_NAME)
            if (trash.isDirectory && trash.deleteRecursively()) purged++
        }
        log("[🗑️] تم الحذف النهائي لسلة الأمان في $purged مجلد.")
    }

    private suspend fun removeEmpty(roots: List<File>) = withContext(Dispatchers.IO) {
        var removed = 0
        for (root in roots) {
            fun clean(dir: File): Boolean {
                if (isProtectedDir(dir)) return false
                val children = dir.listFiles() ?: return false
                var empty = true
                for (f in children) {
                    if (f.isDirectory) {
                        if (!clean(f)) empty = false
                    } else {
                        empty = false
                    }
                }
                if (empty && dir != root) {
                    if (dir.delete()) removed++
                    return true
                }
                return false
            }
            clean(root)
        }
        log("[✓] تم حذف $removed مجلد فارغ.")
    }
}
