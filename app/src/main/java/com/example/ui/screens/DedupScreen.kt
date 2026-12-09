package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.model.DedupMode
import com.example.model.ImageSimilarityThreshold
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DedupScreen(
    state: FileCraftUiState,
    strings: AppStrings,
    onSelectMode: (DedupMode) -> Unit,
    onSelectThreshold: (ImageSimilarityThreshold) -> Unit,
    onAddFolder: () -> Unit,
    onAddQuickFolder: (QuickFolderTarget) -> Unit,
    onAddAllFoldersSeq: () -> Unit,
    autoContinuePicking: Boolean,
    onToggleAutoContinue: (Boolean) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickGallery: () -> Unit,
    onPickFiles: () -> Unit,
    onRemovePickedFile: (String) -> Unit,
    onClearPickedFiles: () -> Unit,
    onUpdateOptions: (Boolean?, Boolean?, Boolean?) -> Unit,
    onStartDedup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSimilarMode = state.dedupMode == DedupMode.SIMILAR_IMAGES
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DedupMode.entries.forEach { mode ->
                        val icon = if (mode == DedupMode.EXACT_CONTENT) {
                            Icons.Filled.ContentCopy
                        } else {
                            Icons.Filled.Compare
                        }
                        FilterChip(
                            selected = state.dedupMode == mode,
                            onClick = { if (!state.isBusy) onSelectMode(mode) },
                            enabled = !state.isBusy,
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    text = strings.dedupModeNames[mode] ?: mode.name,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("dedup_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                if (isSimilarMode) {
                    Text(
                        text = strings.similarityThresholdLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ImageSimilarityThreshold.entries.forEach { threshold ->
                            FilterChip(
                                selected = state.similarityThreshold == threshold,
                                onClick = { if (!state.isBusy) onSelectThreshold(threshold) },
                                enabled = !state.isBusy,
                                label = {
                                    Text(
                                        text = strings.similarityThresholdNames[threshold] ?: "${threshold.minPercent}%+",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag("similarity_threshold_${threshold.minPercent}")
                            )
                        }
                    }
                }
            }
        }

        ModuleDescriptionBanner(
            description = if (isSimilarMode) strings.dedupSimilarImagesDesc else strings.dedupDesc
        )

        MultiFolderPickerCard(
            folders = state.folders,
            strings = strings,
            isBusy = state.isBusy,
            onAddFolderClick = onAddFolder,
            onRemoveFolder = onRemoveFolder,
            onClearFolders = onClearFolders,
            onAddQuickFolder = onAddQuickFolder,
            onAddAllFoldersSeq = onAddAllFoldersSeq,
            autoContinuePicking = autoContinuePicking,
            onToggleAutoContinue = onToggleAutoContinue,
            showFilePickers = true,
            pickedFiles = state.pickedFiles,
            onPickPhotos = onPickPhotos,
            onPickGallery = onPickGallery,
            onPickFiles = onPickFiles,
            onRemovePickedFile = onRemovePickedFile,
            onClearPickedFiles = onClearPickedFiles
        )

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.includeSubfolders,
                    checked = state.dedupRecursive,
                    enabled = !state.isBusy,
                    testTag = "dedup_recursive_switch",
                    onCheckedChange = { onUpdateOptions(it, null, null) }
                )
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.dedupAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "dedup_auto_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, it, null) }
                )
                OptionSwitchRow(
                    label = strings.cleanEmptyOnStop,
                    checked = state.dedupEmptyOnStop,
                    enabled = !state.isBusy,
                    testTag = "dedup_stop_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, null, it) }
                )
            }
        }

        Button(
            onClick = onStartDedup,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("start_dedup_button")
        ) {
            Icon(
                imageVector = if (isSimilarMode) Icons.Filled.Compare else Icons.Filled.CleaningServices,
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text(if (isSimilarMode) strings.similarImagesRunBtn else strings.dedupRunBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
