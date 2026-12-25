package com.droply.app.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.droply.app.BuildConfig
import com.droply.app.R
import com.droply.app.data.local.prefs.UserPreferences
import com.droply.app.data.local.prefs.UserPreferencesRepository
import com.droply.app.domain.model.ThemeMode
import com.droply.app.domain.model.ViewMode
import com.droply.app.domain.usecase.BackupExportUseCase
import com.droply.app.domain.usecase.BackupImportUseCase
import com.droply.app.ui.screens.vault.SetVaultPinDialog
import com.droply.app.ui.screens.vault.sha256Pin
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferencesRepository: UserPreferencesRepository,
    userPreferences: UserPreferences,
    backupExportUseCase: BackupExportUseCase,
    backupImportUseCase: BackupImportUseCase,
    onOpenRules: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenTrash: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showPinDialog by remember { mutableStateOf(false) }

    val backupFailedMsg = stringResource(R.string.settings_backup_failed)
    val pinSavedMsg = stringResource(R.string.vault_pin_saved)
    val context = androidx.compose.ui.platform.LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                backupExportUseCase.exportToUri(uri)
                    .onSuccess { summary ->
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.settings_backup_done, summary.itemsCount)
                        )
                    }
                    .onFailure {
                        snackbarHostState.showSnackbar(backupFailedMsg)
                    }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                backupImportUseCase.importFromUri(uri)
                    .onSuccess { summary ->
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.settings_backup_done, summary.itemsCount)
                        )
                    }
                    .onFailure {
                        snackbarHostState.showSnackbar(backupFailedMsg)
                    }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(DroplySpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Md)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_shell_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. Behavior & Capture
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_behavior)) {
                    SettingToggleRow(
                        title = stringResource(R.string.settings_direct_link_open),
                        subtitle = stringResource(R.string.settings_direct_link_open_desc),
                        checked = userPreferences.directLinkOpen,
                        onCheckedChange = { scope.launch { preferencesRepository.setDirectLinkOpen(it) } }
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingToggleRow(
                        title = stringResource(R.string.settings_auto_archive),
                        subtitle = stringResource(R.string.settings_auto_archive_desc),
                        checked = userPreferences.autoArchiveLinks,
                        onCheckedChange = { scope.launch { preferencesRepository.setAutoArchiveLinks(it) } }
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingToggleRow(
                        title = stringResource(R.string.settings_wifi_only),
                        subtitle = stringResource(R.string.settings_wifi_only_desc),
                        checked = userPreferences.autoArchiveWifiOnly,
                        onCheckedChange = { scope.launch { preferencesRepository.setAutoArchiveWifiOnly(it) } }
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingActionRow(
                        icon = Icons.Rounded.AutoFixHigh,
                        title = stringResource(R.string.settings_manage_rules),
                        subtitle = stringResource(R.string.settings_manage_rules_desc),
                        onClick = onOpenRules
                    )
                }
            }

            // 2. Appearance & Typography
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_appearance)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                    ) {
                        ChoiceChipPill(
                            label = stringResource(R.string.settings_theme_system),
                            selected = userPreferences.themeMode == ThemeMode.SYSTEM,
                            onClick = { scope.launch { preferencesRepository.setThemeMode(ThemeMode.SYSTEM) } },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceChipPill(
                            label = stringResource(R.string.settings_theme_light),
                            selected = userPreferences.themeMode == ThemeMode.LIGHT,
                            onClick = { scope.launch { preferencesRepository.setThemeMode(ThemeMode.LIGHT) } },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceChipPill(
                            label = stringResource(R.string.settings_theme_dark),
                            selected = userPreferences.themeMode == ThemeMode.DARK,
                            onClick = { scope.launch { preferencesRepository.setThemeMode(ThemeMode.DARK) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(DroplySpacing.Xs))
                    Text(
                        text = stringResource(R.string.settings_default_view),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                    ) {
                        ChoiceChipPill(
                            label = stringResource(R.string.view_mode_masonry),
                            selected = userPreferences.viewMode == ViewMode.MASONRY,
                            onClick = { scope.launch { preferencesRepository.setViewMode(ViewMode.MASONRY) } },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceChipPill(
                            label = stringResource(R.string.view_mode_grid),
                            selected = userPreferences.viewMode == ViewMode.GRID,
                            onClick = { scope.launch { preferencesRepository.setViewMode(ViewMode.GRID) } },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceChipPill(
                            label = stringResource(R.string.view_mode_list),
                            selected = userPreferences.viewMode == ViewMode.LIST,
                            onClick = { scope.launch { preferencesRepository.setViewMode(ViewMode.LIST) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(DroplySpacing.Xs))
                    Text(
                        text = stringResource(R.string.settings_font_scale),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                    ) {
                        ChoiceChipPill(
                            label = stringResource(R.string.settings_font_small),
                            selected = userPreferences.fontScale < 0.95f,
                            onClick = { scope.launch { preferencesRepository.setFontScale(0.9f) } },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceChipPill(
                            label = stringResource(R.string.settings_font_normal),
                            selected = userPreferences.fontScale in 0.95f..1.05f,
                            onClick = { scope.launch { preferencesRepository.setFontScale(1.0f) } },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceChipPill(
                            label = stringResource(R.string.settings_font_large),
                            selected = userPreferences.fontScale > 1.05f,
                            onClick = { scope.launch { preferencesRepository.setFontScale(1.15f) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Language
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_language)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                    ) {
                        ChoiceChipPill(
                            label = stringResource(R.string.settings_lang_arabic),
                            selected = userPreferences.languageCode == "ar",
                            onClick = { scope.launch { preferencesRepository.setLanguageCode("ar") } },
                            modifier = Modifier.weight(1f)
                        )
                        ChoiceChipPill(
                            label = stringResource(R.string.settings_lang_english),
                            selected = userPreferences.languageCode == "en",
                            onClick = { scope.launch { preferencesRepository.setLanguageCode("en") } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Privacy & Vault
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_privacy)) {
                    SettingActionRow(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.vault_title),
                        subtitle = stringResource(R.string.vault_locked_desc),
                        onClick = onOpenVault
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingToggleRow(
                        title = stringResource(R.string.settings_biometric_enable),
                        subtitle = stringResource(R.string.settings_biometric_enable_desc),
                        checked = userPreferences.biometricEnabled,
                        onCheckedChange = { scope.launch { preferencesRepository.setBiometricEnabled(it) } }
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingToggleRow(
                        title = stringResource(R.string.settings_block_screenshots),
                        subtitle = stringResource(R.string.settings_block_screenshots_desc),
                        checked = userPreferences.blockVaultScreenshots,
                        onCheckedChange = { scope.launch { preferencesRepository.setBlockVaultScreenshots(it) } }
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingActionRow(
                        icon = Icons.Rounded.Key,
                        title = stringResource(R.string.settings_change_pin),
                        subtitle = stringResource(R.string.vault_pin_hint),
                        onClick = { showPinDialog = true }
                    )
                }
            }

            // 5. Data & Storage
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_data)) {
                    SettingActionRow(
                        icon = Icons.Rounded.Storage,
                        title = stringResource(R.string.settings_storage_analyzer),
                        subtitle = stringResource(R.string.settings_storage_analyzer_desc),
                        onClick = onOpenStorage
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingToggleRow(
                        title = stringResource(R.string.settings_auto_purge),
                        subtitle = stringResource(R.string.settings_auto_purge_desc),
                        checked = userPreferences.autoPurgeReadDays > 0,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                preferencesRepository.setAutoPurgeReadDays(if (enabled) 30 else 0)
                            }
                        }
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingActionRow(
                        icon = Icons.Rounded.CloudUpload,
                        title = stringResource(R.string.settings_backup_export),
                        subtitle = stringResource(R.string.settings_backup_export_desc),
                        onClick = { exportLauncher.launch("droply_backup.zip") }
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingActionRow(
                        icon = Icons.Rounded.CloudDownload,
                        title = stringResource(R.string.settings_backup_restore),
                        subtitle = stringResource(R.string.settings_backup_restore_desc),
                        onClick = { importLauncher.launch(arrayOf("application/zip", "*/*")) }
                    )
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    SettingActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = stringResource(R.string.settings_trash),
                        subtitle = stringResource(R.string.settings_trash_desc),
                        onClick = onOpenTrash
                    )
                }
            }

            // 6. Reminders & About
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_reminders_about)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(DroplySpacing.Sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_widget_guide_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_widget_guide_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = DroplyThemeDefaults.colors.border)
                    Text(
                        text = stringResource(R.string.settings_version_label, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        SetVaultPinDialog(
            onDismiss = { showPinDialog = false },
            onSave = { newPin ->
                scope.launch {
                    preferencesRepository.setVaultPinHash(sha256Pin(newPin))
                    showPinDialog = false
                    snackbarHostState.showSnackbar(pinSavedMsg)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DroplyRadii.Card),
        color = DroplyThemeDefaults.colors.surface1,
        border = BorderStroke(1.dp, DroplyThemeDefaults.colors.border)
    ) {
        Column(
            modifier = Modifier.padding(DroplySpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun ChoiceChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(DroplyRadii.Pill))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(DroplyRadii.Pill),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            DroplyThemeDefaults.colors.surface2
        }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = DroplySpacing.Sm, vertical = DroplySpacing.Sm),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = DroplySpacing.Md)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DroplyRadii.Sm))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(DroplySpacing.Sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
