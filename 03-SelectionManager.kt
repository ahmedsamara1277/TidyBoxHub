package com.tidyboxhub.app.selection

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

/**
 * تمثيل عنصر محدد داخل مدير الملفات
 * @param uri المعرف الفريد للملف أو المجلد
 * @param name اسم الملف أو المجلد
 * @param displayPath المسار الظاهري الكامل لإظهاره للمستخدم
 * @param isDirectory هل العنصر مجلد أم ملف
 * @param sizeBytes حجم الملف بالبايت
 */
data class SelectedItem(
    val uri: Uri,
    val name: String,
    val displayPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L
)

/**
 * مدير الاختيار المركزي لتطبيق TidyBoxHub
 * يحافظ على الاختيارات عند التنقل، يمنع التكرار، ويتيح إزالة العناصر وتصفيتها
 */
class SelectionManager {
    // LinkedHashMap يضمن فرادة العناصر بحسب الـ Uri والاحتفاظ بترتيب الاختيار
    private val selectedItemsMap = LinkedHashMap<String, SelectedItem>()

    private val _selectedItemsLiveData = MutableLiveData<List<SelectedItem>>()
    val selectedItemsLiveData: LiveData<List<SelectedItem>> = _selectedItemsLiveData

    /**
     * تبديل حالة تحديد عنصر (تحديد / إلغاء تحديد)
     * يمنع تكرار الإضافة تلقائياً
     */
    fun toggleSelection(item: SelectedItem): Boolean {
        val key = item.uri.toString()
        val isAdded = if (selectedItemsMap.containsKey(key)) {
            selectedItemsMap.remove(key)
            false
        } else {
            selectedItemsMap[key] = item
            true
        }
        notifyChanges()
        return isAdded
    }

    /**
     * التحقق مما إذا كان العنصر محدداً حالياً
     */
    fun isSelected(uri: Uri): Boolean {
        return selectedItemsMap.containsKey(uri.toString())
    }

    /**
     * إزالة عنصر محدد بعينه من القائمة قبل التأكيد
     */
    fun removeItem(uri: Uri) {
        if (selectedItemsMap.remove(uri.toString()) != null) {
            notifyChanges()
        }
    }

    /**
     * مسح كافة التحديدات
     */
    fun clearAll() {
        selectedItemsMap.clear()
        notifyChanges()
    }

    /**
     * الحصول على القائمة الحالية للعناصر المحددة لمعالجتها
     */
    fun getSelectedList(): List<SelectedItem> = selectedItemsMap.values.toList()

    /**
     * الحصول على عدد العناصر المحددة
     */
    fun getSelectedCount(): Int = selectedItemsMap.size

    private fun notifyChanges() {
        _selectedItemsLiveData.postValue(getSelectedList())
    }
}
