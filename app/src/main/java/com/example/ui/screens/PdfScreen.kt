package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfScreen(
    state: FileCraftUiState,
    strings: AppStrings,
    onPickPdfFiles: () -> Unit,
    onRemovePickedPdf: (String) -> Unit,
    onClearPickedPdfs: () -> Unit,
    onAddFolder: () -> Unit,
    onAddQuickFolder: (QuickFolderTarget) -> Unit,
    onAddAllFoldersSeq: () -> Unit,
    autoContinuePicking: Boolean,
    onToggleAutoContinue: (Boolean) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onUpdateOptions: (Boolean?, Boolean?) -> Unit,
    onMergePdfs: () -> Unit,
    onExtractTxt: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleDescriptionBanner(description = strings.pdfDesc)

        // Single or Multiple Individual PDF File Picker
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("picked_pdfs_card"),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.pdfSingleFilesHeader,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (state.pickedPdfFiles.isNotEmpty()) {
                        TextButton(
                            onClick = onClearPickedPdfs,
                            enabled = !state.isBusy,
                            modifier = Modifier.testTag("clear_picked_pdfs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = strings.pdfClearFiles,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.pdfClearFiles, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (state.pickedPdfFiles.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.pdfSingleFilesEmptyTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        state.pickedPdfFiles.forEach { pdf ->
                            val sizeLabel = if (pdf.sizeBytes >= 1024 * 1024) {
                                String.format(Locale.US, " (%.1f MB)", pdf.sizeBytes / (1024.0 * 1024.0))
                            } else if (pdf.sizeBytes > 0) {
                                String.format(Locale.US, " (%.0f KB)", pdf.sizeBytes / 1024.0)
                            } else ""
                            InputChip(
                                selected = true,
                                onClick = { if (!state.isBusy) onRemovePickedPdf(pdf.uriString) },
                                label = {
                                    Text(
                                        text = "${pdf.displayName}$sizeLabel",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove ${pdf.displayName}",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                FilledTonalButton(
                    onClick = onPickPdfFiles,
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pick_single_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NoteAdd,
                        contentDescription = strings.pdfAddSingleFile
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.pdfAddSingleFile)
                }
            }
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
            onToggleAutoContinue = onToggleAutoContinue
        )

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.includeSubfolders,
                    checked = state.pdfRecursive,
                    enabled = !state.isBusy,
                    testTag = "pdf_recursive_switch",
                    onCheckedChange = { onUpdateOptions(it, null) }
                )
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.pdfAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "pdf_auto_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, it) }
                )
            }
        }

        Button(
            onClick = onMergePdfs,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("pdf_merge_button")
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.pdfMergeBtn)
        }

        FilledTonalButton(
            onClick = onExtractTxt,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("pdf_extract_txt_button")
        ) {
            Icon(Icons.Filled.Description, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.pdfToTxtBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
