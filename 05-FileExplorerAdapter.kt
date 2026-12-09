package com.tidyboxhub.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.tidyboxhub.app.R
import com.tidyboxhub.app.selection.SelectedItem
import com.tidyboxhub.app.selection.SelectionManager

/**
 * Adapter مخصص لإظهار مدير الملفات الموحد مع مربعات التحديد الحقيقية
 */
class FileExplorerAdapter(
    private val selectionManager: SelectionManager,
    private val onItemClick: (SelectedItem) -> Unit
) : RecyclerView.Adapter<FileExplorerAdapter.FileViewHolder>() {

    private var itemList: List<SelectedItem> = emptyList()

    fun submitList(newList: List<SelectedItem>) {
        itemList = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_file_entry, parent, false)
        return FileViewHolder(view)
    }

    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        val item = itemList[position]
        holder.bind(item, selectionManager, onItemClick)
    }

    override fun getItemCount(): Int = itemList.size

    class FileViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconView: ImageView = itemView.findViewById(R.id.icon_file_type)
        private val nameTextView: TextView = itemView.findViewById(R.id.text_item_name)
        private val pathTextView: TextView = itemView.findViewById(R.id.text_item_path)
        private val checkBox: CheckBox = itemView.findViewById(R.id.checkbox_select)

        fun bind(
            item: SelectedItem,
            selectionManager: SelectionManager,
            onItemClick: (SelectedItem) -> Unit
        ) {
            nameTextView.text = item.name
            pathTextView.text = item.displayPath

            // ضبط حالة CheckBox بناءً على SelectionManager المركزي وليس الحالة المحلية للـ View
            checkBox.isChecked = selectionManager.isSelected(item.uri)

            // مستمع تغيير حالة مربع التحديد
            checkBox.setOnClickListener {
                selectionManager.toggleSelection(item)
            }

            // مستمع النقر على العنصر للتنقل (إذا كان مجلداً) أو الفتح
            itemView.setOnClickListener {
                onItemClick(item)
            }
        }
    }
}
