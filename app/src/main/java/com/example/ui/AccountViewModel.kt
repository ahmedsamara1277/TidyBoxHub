package com.example.ui

import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountRepository
import com.example.data.AccountUiState
import com.example.data.CloudSortingRule
import com.example.data.UserDevice
import com.example.data.UserProfile
import com.example.model.AppLanguage
import com.example.model.RuleType
import com.example.model.SortingRule
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AccountViewModel(
    private val repository: AccountRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String?,
    private val initialLanguage: AppLanguage,
    private val installDeviceId: String
) : ViewModel() {

    private companion object {
        const val TAG = "AccountVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val profileState: StateFlow<AccountUiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, AccountUiState<UserProfile?>> { AccountUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(AccountUiState.Error(root.message ?: "Failed to load account profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AccountUiState.Loading
        )

    val devicesState: StateFlow<AccountUiState<List<UserDevice>>> = repository.observeDevices(currentUserId)
        .map<List<UserDevice>, AccountUiState<List<UserDevice>>> { AccountUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing devices", root)
            emit(AccountUiState.Error(root.message ?: "Failed to load devices"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AccountUiState.Loading
        )

    val cloudRulesState: StateFlow<AccountUiState<List<CloudSortingRule>>> = repository.observeCloudRules(currentUserId)
        .map<List<CloudSortingRule>, AccountUiState<List<CloudSortingRule>>> { AccountUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing cloud rules", root)
            emit(AccountUiState.Error(root.message ?: "Failed to load cloud rules"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AccountUiState.Loading
        )

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        viewModelScope.launch {
            val deviceName = listOf(Build.MANUFACTURER, Build.MODEL)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { "Android Device" }
            repository.ensureUserProfileAndRegisterDevice(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                language = initialLanguage,
                deviceId = installDeviceId,
                deviceName = deviceName,
                appVersion = "1.0"
            ).onFailure { err ->
                _syncMessage.value = err.localizedMessage
            }
        }
    }

    fun syncLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updatePreferredLanguage(currentUserId, language)
        }
    }

    fun pushRules(rules: List<SortingRule>, successText: String) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.pushRulesToCloud(currentUserId, rules)
            _isSyncing.value = false
            _syncMessage.value = res.fold(
                onSuccess = { successText },
                onFailure = { it.localizedMessage ?: "Cloud sync failed" }
            )
        }
    }

    fun removeDevice(deviceId: String) {
        viewModelScope.launch {
            repository.removeDevice(currentUserId, deviceId)
        }
    }

    fun consumeSyncMessage() {
        _syncMessage.value = null
    }

    fun toLocalSortingRules(cloudRules: List<CloudSortingRule>): List<SortingRule> {
        return cloudRules.mapNotNull { cr ->
            val type = enumValues<RuleType>().firstOrNull { it.name == cr.ruleType } ?: return@mapNotNull null
            SortingRule(
                id = cr.id.removePrefix("rule_").ifBlank { java.util.UUID.randomUUID().toString() },
                type = type,
                rawValue = cr.rawValue,
                targetFolder = cr.targetFolder
            )
        }
    }
}
