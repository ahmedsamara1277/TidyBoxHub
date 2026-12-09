package com.tidyboxhub.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.tidyboxhub.app.R
import com.tidyboxhub.app.security.SafPermissionManager
import com.tidyboxhub.app.selection.SelectedItem
import com.tidyboxhub.app.selection.SelectionManager

/**
 * النشاط الرئيسي للنافذة الموحدة ومدير الملفات داخل TidyBoxHub
 */
class TidyBoxHubActivity : AppCompatActivity() {

    private val selectionManager = SelectionManager()
    private lateinit var adapter: FileExplorerAdapter
    private lateinit var summaryTextView: TextView
    private lateinit var confirmButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tidy_box_hub)

        setupRecyclerView()
        setupSelectionObserver()

        confirmButton.setOnClickListener {
            onConfirmProcessing()
        }
    }

    private fun setupRecyclerView() {
        val recyclerView: RecyclerView = findViewById(R.id.recycler_view_files)
        summaryTextView = findViewById(R.id.text_selection_summary)
        confirmButton = findViewById(R.id.button_confirm_selection)

        adapter = FileExplorerAdapter(selectionManager) { clickedItem ->
            if (clickedItem.isDirectory) {
                // التنقل داخل المجلد مع الحفاظ على التحديدات السابقة
                navigateToFolder(clickedItem.uri)
            }
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupSelectionObserver() {
        // مراقبة التغييرات وتحديث واجهة المستخدم فوراً عند إضافة/حذف أي عنصر
        selectionManager.selectedItemsLiveData.observe(this) { selectedList ->
            val count = selectedList.size
            if (count > 0) {
                summaryTextView.text = "تم تحديد $count عنصر/عناصر"
                confirmButton.visibility = View.VISIBLE
                confirmButton.text = "تأكيد ومعالجة ($count)"
            } else {
                summaryTextView.text = "لم يتم تحديد أي عناصر"
                confirmButton.visibility = View.GONE
            }
        }
    }

    private fun navigateToFolder(folderUri: Uri) {
        // قراءة محتويات المجلد المحدد وتحديث الـ Adapter
        // التحديدات السابقة تظل محفوظة داخل selectionManager
    }

    /**
     * معالجة العناصر المحددة فعلياً بعد ضغط المستخدم على زر التأكيد
     */
    private fun onConfirmProcessing() {
        val finalSelectedItems = selectionManager.getSelectedList()
        if (finalSelectedItems.isEmpty()) return

        // حفظ الصلاحيات لكافة العناصر المحددة
        for (item in finalSelectedItems) {
            SafPermissionManager.persistUriPermission(
                this,
                item.uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }

        // إرسال قائمة العناصر إلى محرك المعالجة الحقيقي للتطبيق
        startProcessingEngine(finalSelectedItems)
    }

    private fun startProcessingEngine(items: List<SelectedItem>) {
        // تنفيذ عملية التنظيف والترتيب وإزالة المكررات بناءً على الاختيار المتعدد الحقيقي
    }
}
