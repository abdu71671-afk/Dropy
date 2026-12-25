package com.droply.app.ui.screens.vault

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.droply.app.R
import com.droply.app.data.local.db.DefaultCollectionIds
import com.droply.app.data.local.prefs.UserPreferences
import com.droply.app.data.local.prefs.UserPreferencesRepository
import com.droply.app.data.repository.DropRepository
import com.droply.app.domain.model.DropItem
import com.droply.app.ui.components.DualSourceBadge
import com.droply.app.ui.components.RenameDropDialog
import com.droply.app.ui.theme.DroplyRadii
import com.droply.app.ui.theme.DroplySpacing
import com.droply.app.ui.theme.DroplyThemeDefaults
import java.security.MessageDigest
import kotlinx.coroutines.launch

@Composable
fun PrivateVaultScreen(
    repository: DropRepository,
    preferencesRepository: UserPreferencesRepository,
    userPreferences: UserPreferences,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val fragmentActivity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val vaultItems by repository.observeVaultDrops().collectAsState(initial = emptyList())
    var isUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DropItem?>(null) }

    val vaultTitle = stringResource(R.string.vault_title)
    val biometricSubtitle = stringResource(R.string.vault_locked_desc)
    val pinSavedMsg = stringResource(R.string.vault_pin_saved)

    // Apply FLAG_SECURE while Vault is visible when blockVaultScreenshots is true, clear on exit
    DisposableEffect(userPreferences.blockVaultScreenshots) {
        val window = activity?.window
        if (userPreferences.blockVaultScreenshots && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val launchBiometric: () -> Unit = {
        if (fragmentActivity != null) {
            val bm = BiometricManager.from(fragmentActivity)
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            val canAuth = bm.canAuthenticate(authenticators)
            if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                val executor = ContextCompat.getMainExecutor(fragmentActivity)
                val prompt = BiometricPrompt(
                    fragmentActivity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            isUnlocked = true
                        }
                    }
                )
                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(vaultTitle)
                    .setSubtitle(biometricSubtitle)
                    .setAllowedAuthenticators(authenticators)
                    .build()
                prompt.authenticate(promptInfo)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Deep Teal Vault Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E5C5E))
                    .padding(horizontal = DroplySpacing.Sm, vertical = DroplySpacing.Sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.detail_back),
                        tint = Color.White
                    )
                }
                Icon(
                    imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(DroplySpacing.Xs))
                Text(
                    text = vaultTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                if (isUnlocked) {
                    IconButton(onClick = { showSetPinDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = stringResource(R.string.vault_set_pin_title),
                            tint = Color.White
                        )
                    }
                }
            }

            if (!isUnlocked) {
                // Locked Gate
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(DroplySpacing.Xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(DroplyRadii.Sheet))
                            .background(Color(0xFF1E5C5E).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFF1E5C5E),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(DroplySpacing.Lg))
                    Text(
                        text = vaultTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(DroplySpacing.Xs))
                    Text(
                        text = biometricSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(DroplySpacing.Xl))

                    Button(
                        onClick = launchBiometric,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E5C5E)),
                        shape = RoundedCornerShape(DroplyRadii.Pill),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.vault_unlock_biometric))
                    }

                    Spacer(modifier = Modifier.height(DroplySpacing.Lg))

                    if (userPreferences.vaultPinHash.isNotBlank()) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                pinInput = it.filter { ch -> ch.isDigit() }.take(8)
                                pinError = false
                            },
                            label = { Text(stringResource(R.string.vault_enter_pin)) },
                            placeholder = { Text(stringResource(R.string.vault_pin_hint)) },
                            singleLine = true,
                            isError = pinError,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (pinError) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.vault_pin_wrong),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(DroplySpacing.Sm))
                        OutlinedButton(
                            onClick = {
                                if (sha256Pin(pinInput) == userPreferences.vaultPinHash) {
                                    isUnlocked = true
                                    pinInput = ""
                                    pinError = false
                                } else {
                                    pinError = true
                                }
                            },
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.vault_unlock_btn))
                        }
                    } else {
                        OutlinedButton(
                            onClick = { isUnlocked = true },
                            shape = RoundedCornerShape(DroplyRadii.Pill),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.vault_unlock_btn))
                        }
                    }
                }
            } else if (vaultItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.vault_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(DroplySpacing.Lg),
                    verticalArrangement = Arrangement.spacedBy(DroplySpacing.Sm)
                ) {
                    items(vaultItems, key = { it.id }) { item ->
                        VaultItemCard(
                            item = item,
                            onOpen = { onOpenDetail(item.id) },
                            onOpenLink = {
                                item.url?.let { url ->
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            },
                            onRename = { renameTarget = item },
                            onMoveOut = {
                                scope.launch {
                                    repository.moveDropToCollection(
                                        item.id,
                                        DefaultCollectionIds.UNSORTED
                                    )
                                }
                            },
                            onDelete = {
                                scope.launch { repository.softDeleteDrop(item.id) }
                            }
                        )
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        RenameDropDialog(
            currentTitle = target.title,
            onDismiss = { renameTarget = null },
            onConfirm = { newTitle ->
                scope.launch { repository.renameDrop(target.id, newTitle) }
                renameTarget = null
            }
        )
    }

    if (showSetPinDialog) {
        SetVaultPinDialog(
            onDismiss = { showSetPinDialog = false },
            onSave = { newPin ->
                scope.launch {
                    preferencesRepository.setVaultPinHash(sha256Pin(newPin))
                    showSetPinDialog = false
                    snackbarHostState.showSnackbar(pinSavedMsg)
                }
            }
        )
    }
}

@Composable
private fun VaultItemCard(
    item: DropItem,
    onOpen: () -> Unit,
    onOpenLink: () -> Unit,
    onRename: () -> Unit,
    onMoveOut: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DroplyRadii.Card),
        color = DroplyThemeDefaults.colors.surface1,
        border = BorderStroke(1.dp, Color(0xFF1E5C5E).copy(alpha = 0.35f)),
        onClick = onOpen
    ) {
        Column(
            modifier = Modifier.padding(DroplySpacing.Md),
            verticalArrangement = Arrangement.spacedBy(DroplySpacing.Xs)
        ) {
            DualSourceBadge(
                platform = item.sourcePlatform,
                contentType = item.contentType,
                showLabels = true
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onMoveOut) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.vault_move_out))
                }
                Row {
                    if (!item.url.isNullOrBlank()) {
                        IconButton(onClick = onOpenLink, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = onRename, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SetVaultPinDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.vault_set_pin_title)) },
        text = {
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(8) },
                label = { Text(stringResource(R.string.vault_pin_hint)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                enabled = pin.length >= 4,
                onClick = { onSave(pin) }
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

fun sha256Pin(pin: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("droply_vault:$pin".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}
