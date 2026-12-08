package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val planTier: String = "FREE",
    val preferredLanguage: String = "ENGLISH",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserDevice(
    @DocumentId val id: String = "",
    val deviceName: String = "",
    val platform: String = "ANDROID",
    val appVersion: String = "1.0",
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSortingRule(
    @DocumentId val id: String = "",
    val ruleType: String = "FILENAME_KEYWORDS",
    val rawValue: String = "",
    val targetFolder: String = "",
    val priorityOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface AccountUiState<out T> {
    data object Loading : AccountUiState<Nothing>
    data class Success<T>(val data: T) : AccountUiState<T>
    data class Error(val message: String) : AccountUiState<Nothing>
}
