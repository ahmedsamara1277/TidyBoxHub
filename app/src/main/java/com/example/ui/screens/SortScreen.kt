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
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SortScreen(
    state: FileCraftUiState,
    strings: AppStrings,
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
    onUpdateOptions: (Boolean?, Boolean?) -> Unit,
    onStartSort: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleDescriptionBanner(description = strings.sortDesc)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistChip(
                onClick = {},
                label = { Text("Legal_and_IDs", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = { Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {},
                label = { Text("Media_and_Scans", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = { Icon(Icons.Filled.PermMedia, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {},
                label = { Text("General_Files", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = { Icon(Icons.Filled.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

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
                    label = strings.sortSubfoldersDesc,
                    checked = state.sortRecursive,
                    enabled = !state.isBusy,
                    testTag = "sort_recursive_switch",
                    onCheckedChange = { onUpdateOptions(it, null) }
                )
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.sortAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "sort_auto_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, it) }
                )
            }
        }

        Button(
            onClick = onStartSort,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("start_sort_button")
        ) {
            Icon(Icons.Filled.AutoAwesomeMotion, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.sortRunBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
