package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AccountRepository
import com.example.data.signOutWithCleanup
import com.example.model.AppLanguage
import com.example.ui.components.AccountSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.strings.stringsFor
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun TidyBoxHubRoot(
    authOverride: FirebaseAuth? = null,
    fileCraftViewModel: FileCraftViewModel = viewModel()
) {
    val context = LocalContext.current
    val auth = remember(authOverride, context) {
        authOverride ?: runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        }.getOrNull()
    }

    val fileState by fileCraftViewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(fileState.language)
    val layoutDirection = if (fileState.language == AppLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    var currentUser by remember(auth) { mutableStateOf(auth?.currentUser) }
    var continueOffline by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(auth) {
        if (auth == null) {
            currentUser = null
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        val user = currentUser
        if (auth == null || (user == null && continueOffline)) {
            FileCraftApp(
                viewModel = fileCraftViewModel,
                onOpenAccount = {
                    if (auth == null) {
                        fileCraftViewModel.showCopiedMessage(strings.cloudSyncUnavailableMsg)
                    } else {
                        continueOffline = false
                    }
                }
            )
        } else if (user == null) {
            AuthScreen(
                strings = strings,
                onToggleLanguage = fileCraftViewModel::toggleLanguage,
                onAuthSuccess = { currentUser = auth.currentUser },
                onContinueOffline = { continueOffline = true }
            )
        } else if (fileState.installDeviceId.isNotBlank()) {
            val uid = user.uid
            key(uid) {
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                val accountViewModel: AccountViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            AccountViewModel(
                                repository = AccountRepository(db, auth),
                                currentUserId = uid,
                                initialDisplayName = user.displayName ?: "TidyBoxHub User",
                                initialEmail = user.email,
                                initialLanguage = fileState.language,
                                installDeviceId = fileState.installDeviceId
                            )
                        }
                    }
                )

                val profileState by accountViewModel.profileState.collectAsStateWithLifecycle()
                val devicesState by accountViewModel.devicesState.collectAsStateWithLifecycle()
                val cloudRulesState by accountViewModel.cloudRulesState.collectAsStateWithLifecycle()
                val isSyncing by accountViewModel.isSyncing.collectAsStateWithLifecycle()
                val syncMessage by accountViewModel.syncMessage.collectAsStateWithLifecycle()
                var showAccountSheet by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(syncMessage) {
                    val msg = syncMessage
                    if (!msg.isNullOrBlank()) {
                        fileCraftViewModel.showCopiedMessage(msg)
                        accountViewModel.consumeSyncMessage()
                    }
                }

                FileCraftApp(
                    viewModel = fileCraftViewModel,
                    onOpenAccount = { showAccountSheet = true },
                    onLanguageSynced = { nextLang -> accountViewModel.syncLanguage(nextLang) }
                )

                if (showAccountSheet) {
                    AccountSheet(
                        profileState = profileState,
                        devicesState = devicesState,
                        cloudRulesState = cloudRulesState,
                        isSyncing = isSyncing,
                        strings = strings,
                        onPushRules = {
                            accountViewModel.pushRules(fileState.rules, strings.syncSuccessMsg)
                        },
                        onPullRules = { cloudRules ->
                            val localRules = accountViewModel.toLocalSortingRules(cloudRules)
                            fileCraftViewModel.replaceRulesFromCloud(localRules, strings.syncSuccessMsg)
                        },
                        onRemoveDevice = accountViewModel::removeDevice,
                        onSignOut = {
                            showAccountSheet = false
                            signOutWithCleanup(credentialManager, scope) {
                                currentUser = null
                            }
                        },
                        onDismiss = { showAccountSheet = false }
                    )
                }
            }
        }
    }
}
