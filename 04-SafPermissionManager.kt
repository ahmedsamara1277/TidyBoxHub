package com.tidyboxhub.app.security

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * مدير حفظ وصلاحيات الوصول للملفات والمجلدات عبر Android Storage Access Framework (SAF)
 * يضمن الحفاظ على الصلاحيات حتى بعد إغلاق التطبيق وإعادة فتحه
 */
object SafPermissionManager {

    /**
     * حفظ صلاحية الوصول الدائمة للـ Uri المحدد
     */
    fun persistUriPermission(context: Context, uri: Uri, intentFlags: Int) {
        val takeFlags: Int = intentFlags and
                (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)

        try {
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    /**
     * استرجاع كافة الـ URIs الحاصلة على صلاحيات قائمة ودائمة
     */
    fun getPersistedPermissions(context: Context): List<Uri> {
        return context.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission || it.isWritePermission }
            .map { it.uri }
    }

    /**
     * التأكد مما إذا كانت صلاحية Uri معين ما زالت سارية
     */
    fun hasPermission(context: Context, uri: Uri): Boolean {
        return getPersistedPermissions(context).contains(uri)
    }
}
