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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.model.RuleType
import com.example.model.UnmatchedPolicy
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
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
    onAddRule: (RuleType, String, String) -> Unit,
    onRemoveRule: (String) -> Unit,
    onMoveRule: (Int, Int) -> Unit,
    onClearRules: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onUpdateOptions: (Boolean?, Boolean?, UnmatchedPolicy?) -> Unit,
    onStartRulesSort: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedType by remember { mutableStateOf(RuleType.FILENAME_KEYWORDS) }
    var valuesInput by remember { mutableStateOf("") }
    var targetInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleDescriptionBanner(description = strings.rulesDesc)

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

        // Rule Builder Card
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.ruleTypeLabel,
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RuleType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = {
                                Text(
                                    text = strings.ruleTypeNames[type] ?: type.jsonKey,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("rule_type_${type.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = valuesInput,
                    onValueChange = { valuesInput = it },
                    label = { Text(strings.ruleValuesLabel) },
                    placeholder = { Text(strings.ruleHints[selectedType] ?: "") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rule_values_input")
                )

                OutlinedTextField(
                    value = targetInput,
                    onValueChange = { targetInput = it },
                    label = { Text(strings.ruleTargetLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rule_target_input")
                )

                Button(
                    onClick = {
                        if (valuesInput.isNotBlank() && targetInput.isNotBlank()) {
                            onAddRule(selectedType, valuesInput, targetInput)
                            valuesInput = ""
                            targetInput = ""
                        }
                    },
                    enabled = !state.isBusy && valuesInput.isNotBlank() && targetInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_rule_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addRuleBtn)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.addRuleBtn)
                }
            }
        }

        // Rules Priority List & JSON Preset Toolbar
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.rulesListTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.width(8.dp))
                        Badge { Text("${state.rules.size}") }
                    }
                    if (state.rules.isNotEmpty()) {
                        TextButton(
                            onClick = onClearRules,
                            enabled = !state.isBusy,
                            modifier = Modifier.testTag("clear_rules_button")
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.clearRulesBtn)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onImportJson,
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("import_rules_json_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.importJsonBtn)
                    }
                    OutlinedButton(
                        onClick = onExportJson,
                        enabled = !state.isBusy && state.rules.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_rules_json_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportJsonBtn)
                    }
                }

                if (state.rules.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.rulesEmptyTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    state.rules.forEachIndexed { idx, rule ->
                        ElevatedCard(
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${strings.ruleTypeNames[rule.type] ?: rule.type.jsonKey} → ${rule.targetFolder}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = rule.rawValue,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveRule(idx, -1) },
                                    enabled = !state.isBusy && idx > 0
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move Up")
                                }
                                IconButton(
                                    onClick = { onMoveRule(idx, 1) },
                                    enabled = !state.isBusy && idx < state.rules.lastIndex
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move Down")
                                }
                                IconButton(
                                    onClick = { onRemoveRule(rule.id) },
                                    enabled = !state.isBusy
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete Rule",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Options & Unmatched Policy
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.includeSubfolders,
                    checked = state.rulesRecursive,
                    enabled = !state.isBusy,
                    testTag = "rules_recursive_switch",
                    onCheckedChange = { onUpdateOptions(it, null, null) }
                )
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.rulesAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "rules_auto_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, it, null) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text(
                    text = strings.unmatchedLabel,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
                UnmatchedPolicy.entries.forEach { policy ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        RadioButton(
                            selected = state.rulesUnmatchedPolicy == policy,
                            onClick = { if (!state.isBusy) onUpdateOptions(null, null, policy) },
                            enabled = !state.isBusy
                        )
                        Text(
                            text = strings.unmatchedNames[policy] ?: policy.name,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        Button(
            onClick = onStartRulesSort,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("start_rules_sort_button")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.rulesRunBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
