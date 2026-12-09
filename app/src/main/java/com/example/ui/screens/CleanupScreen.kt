package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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

@Composable
fun CleanupScreen(
    state: FileCraftUiState,
    strings: AppStrings,
    onAddFolder: () -> Unit,
    onAddQuickFolder: (QuickFolderTarget) -> Unit,
    onAddAllFoldersSeq: () -> Unit,
    autoContinuePicking: Boolean,
    onToggleAutoContinue: (Boolean) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onUpdateAutoEmpty: (Boolean) -> Unit,
    onFlatten: () -> Unit,
    onCleanEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleDescriptionBanner(description = strings.cleanupDesc)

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
            onToggleAutoContinue = onToggleAutoContinue
        )

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.cleanupAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "cleanup_auto_empty_switch",
                    onCheckedChange = onUpdateAutoEmpty
                )
            }
        }

        Button(
            onClick = onFlatten,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("flatten_folders_button")
        ) {
            Icon(Icons.Filled.LayersClear, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.flattenBtn)
        }

        FilledTonalButton(
            onClick = onCleanEmpty,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("clean_empty_dirs_button")
        ) {
            Icon(Icons.Filled.FolderDelete, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.cleanEmptyBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
