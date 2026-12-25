package com.droply.app.ui.screens.rules

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.droply.app.R
import com.droply.app.data.local.db.DefaultCollectionIds
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.CollectionFolder
import com.droply.app.domain.model.RuleConditionType
import com.droply.app.domain.model.SmartRule
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import java.util.UUID
import kotlinx.coroutines.launch

@Composable
fun SmartRulesScreen(
    repository: DropRepository,
    onBack: () -> Unit
) {
    val rules by repository.observeSmartRules().collectAsState(initial = emptyList())
    val collections by repository.observeCollections().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<SmartRule?>(null) }
    var deleteTarget by remember { mutableStateOf<SmartRule?>(null) }

    val availableFolders = collections.filter { !it.isVaultLocked }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(DroplyRadii.Card)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.rules_add))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DroplySpacing.Sm, vertical = DroplySpacing.Sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.detail_back)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.rules_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.rules_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = DroplySpacing.Lg,
                    end = DroplySpacing.Lg,
                    top = DroplySpacing.Xs,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
            ) {
                items(rules, key = { it.id }) { rule ->
                    val folderName = collections.firstOrNull { it.id == rule.targetCollectionId }?.name
                        ?: DefaultCollectionIds.UNSORTED
                    SmartRuleCard(
                        rule = rule,
                        targetFolderName = folderName,
                        onToggle = { enabled ->
                            scope.launch {
                                repository.upsertSmartRule(rule.copy(isEnabled = enabled))
                            }
                        },
                        onEdit = { editingRule = rule },
                        onDelete = { deleteTarget = rule }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        RuleEditorDialog(
            initialRule = null,
            folders = availableFolders,
            onDismiss = { showCreateDialog = false },
            onSave = { rule ->
                scope.launch {
                    repository.upsertSmartRule(rule)
                    showCreateDialog = false
                }
            }
        )
    }

    editingRule?.let { current ->
        RuleEditorDialog(
            initialRule = current,
            folders = availableFolders,
            onDismiss = { editingRule = null },
            onSave = { updated ->
                scope.launch {
                    repository.upsertSmartRule(updated)
                    editingRule = null
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(target.name) },
            text = { Text(stringResource(R.string.dialog_delete)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        scope.launch {
                            repository.deleteSmartRule(target.id)
                            deleteTarget = null
                        }
                    }
                ) {
                    Text(stringResource(R.string.dialog_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun SmartRuleCard(
    rule: SmartRule,
    targetFolderName: String,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DroplyRadii.Card),
        color = DroplyThemeDefaults.colors.surface1,
        border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
    ) {
        Column(
            modifier = Modifier.padding(DroplySpacing.Md),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(DroplyRadii.Sm))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(DroplySpacing.Sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${conditionLabel(rule.conditionType)}: ${rule.conditionValue}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = onToggle
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                ) {
                    Surface(
                        shape = RoundedCornerShape(DroplyRadii.Pill),
                        color = DroplyThemeDefaults.colors.surface2
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = targetFolderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!rule.autoTag.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "#${rule.autoTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.rules_edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.dialog_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleEditorDialog(
    initialRule: SmartRule?,
    folders: List<CollectionFolder>,
    onDismiss: () -> Unit,
    onSave: (SmartRule) -> Unit
) {
    var name by remember { mutableStateOf(initialRule?.name.orEmpty()) }
    var conditionType by remember {
        mutableStateOf(initialRule?.conditionType ?: RuleConditionType.DOMAIN_CONTAINS)
    }
    var conditionValue by remember { mutableStateOf(initialRule?.conditionValue.orEmpty()) }
    var targetFolderId by remember {
        mutableStateOf(
            initialRule?.targetCollectionId
                ?: folders.firstOrNull()?.id
                ?: DefaultCollectionIds.UNSORTED
        )
    }
    var autoTag by remember { mutableStateOf(initialRule?.autoTag.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (initialRule == null) R.string.rules_add else R.string.rules_edit))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.rules_name_label)) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = stringResource(R.string.rules_condition_type),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                ) {
                    RuleConditionType.entries.forEach { type ->
                        val active = conditionType == type
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(DroplyRadii.Pill))
                                .clickable { conditionType = type },
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            color = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                DroplyThemeDefaults.colors.surface2
                            }
                        ) {
                            Text(
                                text = conditionLabel(type),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = conditionValue,
                    onValueChange = { conditionValue = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.rules_condition_value)) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = stringResource(R.string.rules_target_folder),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
                ) {
                    folders.forEach { folder ->
                        val active = targetFolderId == folder.id
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(DroplyRadii.Pill))
                                .clickable { targetFolderId = folder.id },
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            color = if (active) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                DroplyThemeDefaults.colors.surface2
                            }
                        ) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onSecondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = autoTag,
                    onValueChange = { autoTag = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.rules_auto_tag)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && conditionValue.isNotBlank(),
                onClick = {
                    val saved = SmartRule(
                        id = initialRule?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        conditionType = conditionType,
                        conditionValue = conditionValue.trim(),
                        targetCollectionId = targetFolderId,
                        autoTag = autoTag.trim().takeIf { it.isNotEmpty() },
                        isEnabled = initialRule?.isEnabled ?: true,
                        priority = initialRule?.priority ?: 10,
                        createdAt = initialRule?.createdAt ?: System.currentTimeMillis()
                    )
                    onSave(saved)
                }
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}

@Composable
private fun conditionLabel(type: RuleConditionType): String = when (type) {
    RuleConditionType.PLATFORM_EQUALS -> stringResource(R.string.rules_cond_platform)
    RuleConditionType.DOMAIN_CONTAINS -> stringResource(R.string.rules_cond_domain)
    RuleConditionType.EXTENSION_EQUALS -> stringResource(R.string.rules_cond_extension)
    RuleConditionType.KEYWORD_CONTAINS -> stringResource(R.string.rules_cond_keyword)
    RuleConditionType.CONTENT_TYPE_EQUALS -> stringResource(R.string.rules_cond_type)
}
