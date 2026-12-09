package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.engine.QuickFolderTarget
import com.example.engine.SafFileSystem
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppLanguage
import com.example.model.PdfExtractResult
import com.example.model.WorkspaceTab
import com.example.ui.components.ConsoleLogDock
import com.example.ui.components.DryRunPreviewDialog
import com.example.ui.components.PdfExtractResultsSheet
import com.example.ui.components.SimilarImagesReviewDialog
import com.example.ui.components.UndoJournalSheet
import com.example.ui.screens.CleanupScreen
import com.example.ui.screens.DedupScreen
import com.example.ui.screens.PdfScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SortScreen
import com.example.ui.strings.stringsFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileCraftApp(
    viewModel: FileCraftViewModel = viewModel(),
    onOpenAccount: () -> Unit = {},
    onLanguageSynced: (AppLanguage) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(state.language)
    val layoutDirection = if (state.language == AppLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    var consoleExpanded by rememberSaveable { mutableStateOf(false) }
    var showUndoSheet by rememberSaveable { mutableStateOf(false) }
    var autoContinuePicking by rememberSaveable { mutableStateOf(true) }
    var pendingSaveTxtResult by remember { mutableStateOf<PdfExtractResult?>(null) }
    var pendingFolderSequence by remember { mutableStateOf<List<QuickFolderTarget>>(emptyList()) }
    var activePickMode by remember { mutableStateOf<PickContinueMode?>(null) }
    var queuedReopenAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(queuedReopenAction) {
        val action = queuedReopenAction ?: return@LaunchedEffect
        queuedReopenAction = null
        action()
    }

    lateinit var launchFolderUri: (Uri?) -> Unit
    lateinit var launchPickPhotos: () -> Unit
    lateinit var launchPickGallery: () -> Unit
    lateinit var launchPickFiles: () -> Unit

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.addSafFolder(uri)
            if (pendingFolderSequence.isNotEmpty()) {
                val nextTarget = pendingFolderSequence.first()
                pendingFolderSequence = pendingFolderSequence.drop(1)
                queuedReopenAction = {
                    // Re-launch next mobile subfolder automatically
                    launchFolderUri(SafFileSystem.buildQuickFolderInitialUri(nextTarget))
                }
            } else if (autoContinuePicking && activePickMode == PickContinueMode.FOLDER) {
                queuedReopenAction = { launchFolderUri(null) }
            } else {
                activePickMode = null
            }
        } else {
            pendingFolderSequence = emptyList()
            activePickMode = null
        }
    }
    launchFolderUri = { initialUri -> folderPickerLauncher.launch(initialUri) }

    val pickPhotosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedSourceUris(uris, isPhotoPicker = true)
            if (autoContinuePicking && activePickMode == PickContinueMode.PHOTOS) {
                queuedReopenAction = { launchPickPhotos() }
            } else {
                activePickMode = null
            }
        } else {
            activePickMode = null
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = remember { OpenGalleryImagesContract() }
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedSourceUris(uris, isPhotoPicker = true)
            if (autoContinuePicking && activePickMode == PickContinueMode.GALLERY) {
                queuedReopenAction = { launchPickGallery() }
            } else {
                activePickMode = null
            }
        } else {
            activePickMode = null
        }
    }

    val pickAnyFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedSourceUris(uris, isPhotoPicker = false)
            if (autoContinuePicking && activePickMode == PickContinueMode.FILES) {
                queuedReopenAction = { launchPickFiles() }
            } else {
                activePickMode = null
            }
        } else {
            activePickMode = null
        }
    }

    launchPickPhotos = {
        activePickMode = PickContinueMode.PHOTOS
        pickPhotosLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }
    launchPickGallery = {
        activePickMode = PickContinueMode.GALLERY
        pickGalleryLauncher.launch(strings.pickGalleryBtn)
    }
    launchPickFiles = {
        activePickMode = PickContinueMode.FILES
        pickAnyFilesLauncher.launch(arrayOf("*/*"))
    }

    val launchAddFolder: () -> Unit = {
        pendingFolderSequence = emptyList()
        activePickMode = PickContinueMode.FOLDER
        folderPickerLauncher.launch(null)
    }
    val launchQuickFolder: (QuickFolderTarget) -> Unit = { target ->
        pendingFolderSequence = emptyList()
        activePickMode = PickContinueMode.FOLDER
        folderPickerLauncher.launch(SafFileSystem.buildQuickFolderInitialUri(target))
    }
    val launchAllFoldersSequence: () -> Unit = {
        pendingFolderSequence = listOf(
            QuickFolderTarget.PICTURES,
            QuickFolderTarget.DOCUMENTS,
            QuickFolderTarget.DOWNLOADS
        )
        activePickMode = null
        folderPickerLauncher.launch(SafFileSystem.buildQuickFolderInitialUri(QuickFolderTarget.CAMERA))
    }

    val pickPdfFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedPdfUris(uris)
        }
    }

    val saveTxtTargetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        val target = pendingSaveTxtResult
        pendingSaveTxtResult = null
        if (uri != null && target != null) {
            viewModel.saveExtractedTxtToUri(target, uri)
        }
    }

    val saveAllTxtFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.saveAllExtractedTxtToFolder(uri)
        }
    }

    val saveMergedPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.saveMergedPdfToUri(uri)
        } else {
            viewModel.cancelPendingMergedPdf()
        }
    }

    val exportRulesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportRulesToUri(uri)
        }
    }

    val importRulesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importRulesFromUri(uri)
        }
    }

    LaunchedEffect(state.pendingMergedPdfSaveName) {
        val name = state.pendingMergedPdfSaveName
        if (!name.isNullOrBlank()) {
            saveMergedPdfLauncher.launch(name)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Back handler returns from secondary tabs to Dedup Home tab
    BackHandler(enabled = state.selectedTab != WorkspaceTab.DEDUP) {
        viewModel.selectTab(WorkspaceTab.DEDUP)
    }

    val navItems = listOf(
        Triple(WorkspaceTab.DEDUP, Icons.Filled.ContentCopy, strings.tabNames[WorkspaceTab.DEDUP]!!),
        Triple(WorkspaceTab.SORT, Icons.Filled.FolderCopy, strings.tabNames[WorkspaceTab.SORT]!!),
        Triple(WorkspaceTab.PDF, Icons.Filled.PictureAsPdf, strings.tabNames[WorkspaceTab.PDF]!!),
        Triple(WorkspaceTab.CLEANUP, Icons.Filled.CleaningServices, strings.tabNames[WorkspaceTab.CLEANUP]!!),
        Triple(WorkspaceTab.RULES, Icons.AutoMirrored.Filled.Rule, strings.tabNames[WorkspaceTab.RULES]!!)
    )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_tidyboxhub_mark),
                                        contentDescription = strings.appTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column {
                                        Text(
                                            text = strings.appTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.appSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showUndoSheet = true },
                                    modifier = Modifier.testTag("open_undo_sheet_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (state.undoBatches.isNotEmpty()) {
                                                Badge { Text("${state.undoBatches.size}") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Undo,
                                            contentDescription = strings.undoJournal
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val nextLang = if (state.language == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
                                        viewModel.toggleLanguage()
                                        onLanguageSynced(nextLang)
                                    },
                                    modifier = Modifier.testTag("toggle_language_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Language,
                                        contentDescription = "Switch Language"
                                    )
                                }
                                IconButton(
                                    onClick = onOpenAccount,
                                    modifier = Modifier.testTag("open_account_sheet_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountCircle,
                                        contentDescription = strings.accountMenuDesc
                                    )
                                }
                            }
                        )

                        // Studio Status & Safety Control Strip
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = state.dryRunEnabled,
                                    onClick = { viewModel.toggleDryRun(!state.dryRunEnabled) },
                                    label = {
                                        Text(
                                            text = if (state.dryRunEnabled) strings.dryRunBadgeOn else strings.dryRunBadgeOff,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Preview,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    ),
                                    modifier = Modifier.testTag("dry_run_toggle_chip")
                                )

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.localOnlyBadge,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                Spacer(Modifier.weight(1f))

                                if (state.isBusy) {
                                    FilledTonalButton(
                                        onClick = { viewModel.requestStop() },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        ),
                                        modifier = Modifier.testTag("stop_process_button")
                                    ) {
                                        Icon(Icons.Filled.Stop, contentDescription = strings.stopProcess, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.stopProcess, style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    IconButton(
                                        onClick = { viewModel.resetOperation() },
                                        modifier = Modifier.testTag("reset_operation_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = strings.resetOperation
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ConsoleLogDock(
                            logs = state.logs,
                            isBusy = state.isBusy,
                            progress = state.progress,
                            progressLabel = state.progressLabel,
                            expanded = consoleExpanded,
                            strings = strings,
                            onToggleExpand = { consoleExpanded = !consoleExpanded },
                            onClearLogs = { viewModel.clearLogs() }
                        )
                        if (!isWideScreen) {
                            NavigationBar {
                                navItems.forEach { (tab, icon, label) ->
                                    NavigationBarItem(
                                        selected = state.selectedTab == tab,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            navItems.forEach { (tab, icon, label) ->
                                NavigationRailItem(
                                    selected = state.selectedTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier.widthIn(max = 760.dp)
                        when (state.selectedTab) {
                            WorkspaceTab.DEDUP -> DedupScreen(
                                state = state,
                                strings = strings,
                                onSelectMode = viewModel::updateDedupMode,
                                onSelectThreshold = viewModel::updateSimilarityThreshold,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onPickPhotos = launchPickPhotos,
                                onPickGallery = launchPickGallery,
                                onPickFiles = launchPickFiles,
                                onRemovePickedFile = viewModel::removePickedSourceFile,
                                onClearPickedFiles = viewModel::clearPickedSourceFiles,
                                onUpdateOptions = viewModel::updateDedupOptions,
                                onStartDedup = viewModel::startDedup,
                                modifier = contentModifier
                            )
                            WorkspaceTab.SORT -> SortScreen(
                                state = state,
                                strings = strings,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onPickPhotos = launchPickPhotos,
                                onPickGallery = launchPickGallery,
                                onPickFiles = launchPickFiles,
                                onRemovePickedFile = viewModel::removePickedSourceFile,
                                onClearPickedFiles = viewModel::clearPickedSourceFiles,
                                onUpdateOptions = viewModel::updateSortOptions,
                                onStartSort = viewModel::startSmartSort,
                                modifier = contentModifier
                            )
                            WorkspaceTab.PDF -> PdfScreen(
                                state = state,
                                strings = strings,
                                onPickPdfFiles = { pickPdfFilesLauncher.launch(arrayOf("application/pdf")) },
                                onRemovePickedPdf = viewModel::removePickedPdf,
                                onClearPickedPdfs = viewModel::clearPickedPdfs,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onUpdateOptions = viewModel::updatePdfOptions,
                                onMergePdfs = viewModel::startPdfMerge,
                                onExtractTxt = viewModel::startPdfToTxt,
                                modifier = contentModifier
                            )
                            WorkspaceTab.CLEANUP -> CleanupScreen(
                                state = state,
                                strings = strings,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onUpdateAutoEmpty = viewModel::updateCleanupOptions,
                                onFlatten = viewModel::startFlatten,
                                onCleanEmpty = viewModel::startCleanEmptyDirs,
                                modifier = contentModifier
                            )
                            WorkspaceTab.RULES -> RulesScreen(
                                state = state,
                                strings = strings,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onPickPhotos = launchPickPhotos,
                                onPickGallery = launchPickGallery,
                                onPickFiles = launchPickFiles,
                                onRemovePickedFile = viewModel::removePickedSourceFile,
                                onClearPickedFiles = viewModel::clearPickedSourceFiles,
                                onAddRule = viewModel::addRule,
                                onRemoveRule = viewModel::removeRule,
                                onMoveRule = viewModel::moveRule,
                                onClearRules = viewModel::clearRules,
                                onExportJson = { exportRulesLauncher.launch("tidyboxhub_rules.json") },
                                onImportJson = { importRulesLauncher.launch(arrayOf("application/json", "*/*")) },
                                onUpdateOptions = viewModel::updateRulesOptions,
                                onStartRulesSort = viewModel::startCustomRulesSort,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }

            state.dryRunPlan?.let { plan ->
                DryRunPreviewDialog(
                    plan = plan,
                    strings = strings,
                    onDismiss = viewModel::dismissDryRun
                )
            }

            if (state.similarImageGroups.isNotEmpty()) {
                SimilarImagesReviewDialog(
                    groups = state.similarImageGroups,
                    strings = strings,
                    loadThumbnail = viewModel::loadThumbnailBitmap,
                    onToggleSelection = viewModel::toggleSimilarImageSelection,
                    onConfirmDelete = viewModel::confirmSimilarImageDeletion,
                    onDismiss = viewModel::dismissSimilarImageReview
                )
            }

            if (state.pdfExtractResults.isNotEmpty()) {
                PdfExtractResultsSheet(
                    results = state.pdfExtractResults,
                    strings = strings,
                    onCopyText = { text ->
                        clipboardManager.setText(AnnotatedString(text))
                        viewModel.showCopiedMessage(strings.pdfCopiedMsg)
                    },
                    onSaveSingleTxt = { res ->
                        pendingSaveTxtResult = res
                        saveTxtTargetLauncher.launch(res.suggestedTxtName)
                    },
                    onSaveAllToFolder = {
                        saveAllTxtFolderLauncher.launch(null)
                    },
                    onDismiss = viewModel::dismissPdfExtractResults
                )
            }

            if (showUndoSheet) {
                UndoJournalSheet(
                    batches = state.undoBatches,
                    strings = strings,
                    isBusy = state.isBusy,
                    onUndoBatch = { batch ->
                        showUndoSheet = false
                        viewModel.undoBatch(batch)
                    },
                    onDismiss = { showUndoSheet = false }
                )
            }
        }
    }
}

private enum class PickContinueMode {
    FOLDER,
    PHOTOS,
    GALLERY,
    FILES
}

private class OpenGalleryImagesContract : ActivityResultContract<String, List<Uri>>() {
    override fun createIntent(context: Context, input: String): Intent {
        val galleryPickIntent = Intent(Intent.ACTION_PICK).apply {
            setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        val canHandlePick = context.packageManager.resolveActivity(galleryPickIntent, 0) != null
        val getContentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        return if (canHandlePick) {
            Intent.createChooser(galleryPickIntent, input).apply {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(getContentIntent))
            }
        } else {
            Intent.createChooser(getContentIntent, input)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val result = LinkedHashSet<Uri>()
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { result.add(it) }
            }
        }
        intent.data?.let { result.add(it) }
        return result.toList()
    }
}
