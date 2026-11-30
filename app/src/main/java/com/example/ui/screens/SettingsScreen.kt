package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.StudioSettingsSnapshot
import com.example.data.model.GitHubConnection
import com.example.ui.AccountSecurityUiState
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberBuild
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldForge

@Composable
fun SettingsScreen(
    settings: StudioSettingsSnapshot,
    githubConnection: GitHubConnection,
    accountSecurityState: AccountSecurityUiState,
    onUpdateBaseUrl: (String) -> Unit,
    onSyncSupabaseConfig: () -> Unit,
    onUpdateAccountSecurityFields: (pendingNewEmail: String?, otpCode: String?) -> Unit,
    onResetEmailChangeDialog: () -> Unit,
    onRequestEmailChangeOtp: () -> Unit,
    onConfirmEmailChangeOtp: (onDone: () -> Unit) -> Unit,
    onUpdatePassword: (newPassword: String, onDone: () -> Unit) -> Unit,
    onToggleDefaultDeveloperMode: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onConnectGitHub: () -> Unit,
    onDisconnectGitHub: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showBaseUrlDialog by remember { mutableStateOf(false) }
    var showChangeEmailDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "CONFIGURATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldForge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Studio Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Account Summary + Email/Password OTP Security Actions
            StudioCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(EmeraldForge.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = EmeraldForge
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.userDisplayName.ifBlank { "Kalada Builder" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = settings.userEmail.ifBlank { "Not signed in" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onResetEmailChangeDialog()
                                showChangeEmailDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("settings_change_email_button")
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Change Email", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("settings_change_password_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Password", maxLines = 1)
                        }
                    }
                }
            }

            StudioSectionHeader(title = "Backend & Supabase")

            // Backend BASE_URL Switch
            StudioCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Cloud,
                            contentDescription = null,
                            tint = CyanPulse
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "API Endpoint (BASE_URL)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Supabase Edge Function -> ${settings.baseUrl}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showBaseUrlDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("settings_edit_base_url_button")
                    ) {
                        Text("Configure BASE_URL")
                    }
                }
            }

            // Supabase Project & Keys Sync Status (sourced from smooth-api/config or Secrets)
            StudioCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Key,
                            contentDescription = null,
                            tint = EmeraldForge
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Supabase Project & Auth Keys",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = settings.supabaseUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val anonReady = settings.effectiveAnonKey.isNotBlank()
                    val publicReady = settings.effectivePublicKey.isNotBlank()

                    Text(
                        text = "Anon Key: " + if (anonReady) {
                            "Configured (••••••••${settings.effectiveAnonKey.takeLast(4)})"
                        } else {
                            "Pending (sync from smooth-api /config or Secrets)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (anonReady) EmeraldForge else AmberBuild
                    )

                    Text(
                        text = "Public Key: " + if (publicReady) {
                            "Configured (••••••••${settings.effectivePublicKey.takeLast(4)})"
                        } else {
                            "Pending (optional)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (publicReady) EmeraldForge else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = onSyncSupabaseConfig,
                        enabled = !accountSecurityState.isSyncingConfig,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("settings_sync_supabase_button")
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (accountSecurityState.isSyncingConfig) {
                                "Syncing from smooth-api..."
                            } else {
                                "Sync Keys from smooth-api"
                            }
                        )
                    }

                    if (!showChangeEmailDialog && !showChangePasswordDialog) {
                        accountSecurityState.statusMessage?.takeIf { it.isNotBlank() }?.let { status ->
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldForge
                            )
                        }
                        accountSecurityState.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // GitHub Connection
            StudioCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "GitHub OAuth Connection",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (githubConnection.connected) {
                            "Connected as @${githubConnection.username ?: "builder"}"
                        } else {
                            "Not connected"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (githubConnection.connected) EmeraldForge else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (githubConnection.connected) {
                        OutlinedButton(
                            onClick = onDisconnectGitHub,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Filled.LinkOff, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Disconnect GitHub")
                        }
                    } else {
                        Button(
                            onClick = onConnectGitHub,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Connect GitHub")
                        }
                    }
                }
            }

            StudioSectionHeader(title = "Workspace Preferences")

            // Studio Preferences
            StudioCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null, tint = CyanPulse)
                            Column {
                                Text(
                                    text = "Default to Developer Mode",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Show file tree and source code immediately on projects",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.defaultDeveloperMode,
                            onCheckedChange = onToggleDefaultDeveloperMode,
                            modifier = Modifier.testTag("settings_dev_mode_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = EmeraldForge)
                            Column {
                                Text(
                                    text = "Obsidian Dark Theme",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Switch between dark studio and daylight mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme,
                            modifier = Modifier.testTag("settings_dark_theme_switch")
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralError.copy(alpha = 0.16f),
                    contentColor = CoralError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }

    if (showBaseUrlDialog) {
        BaseUrlConfigDialog(
            currentUrl = settings.baseUrl,
            onDismiss = { showBaseUrlDialog = false },
            onSave = { newUrl ->
                onUpdateBaseUrl(newUrl)
                showBaseUrlDialog = false
            }
        )
    }

    if (showChangeEmailDialog) {
        ChangeEmailOtpDialog(
            currentEmail = settings.userEmail,
            state = accountSecurityState,
            onUpdateFields = onUpdateAccountSecurityFields,
            onRequestOtp = onRequestEmailChangeOtp,
            onConfirmOtp = {
                onConfirmEmailChangeOtp {
                    showChangeEmailDialog = false
                }
            },
            onDismiss = {
                onResetEmailChangeDialog()
                showChangeEmailDialog = false
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            isProcessing = accountSecurityState.isProcessing,
            errorMessage = accountSecurityState.errorMessage,
            onUpdatePassword = { newPwd ->
                onUpdatePassword(newPwd) {
                    showChangePasswordDialog = false
                }
            },
            onDismiss = {
                onResetEmailChangeDialog()
                showChangePasswordDialog = false
            }
        )
    }
}

@Composable
private fun ChangeEmailOtpDialog(
    currentEmail: String,
    state: AccountSecurityUiState,
    onUpdateFields: (pendingNewEmail: String?, otpCode: String?) -> Unit,
    onRequestOtp: () -> Unit,
    onConfirmOtp: () -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val cleanupAndDismiss = {
        if (textToolbar.status == TextToolbarStatus.Shown) textToolbar.hide()
        focusManager.clearFocus(force = true)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = cleanupAndDismiss,
        icon = { Icon(Icons.Filled.Email, contentDescription = null) },
        title = {
            Text(if (state.emailChangeOtpSent) "Verify New Email OTP" else "Change Email Address")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (currentEmail.isNotBlank()) {
                    Text(
                        text = "Current email: $currentEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = state.pendingNewEmail,
                    onValueChange = { onUpdateFields(it, null) },
                    label = { Text("New Email Address") },
                    enabled = !state.emailChangeOtpSent && !state.isProcessing,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_new_email_input")
                )
                if (state.emailChangeOtpSent) {
                    OutlinedTextField(
                        value = state.emailChangeOtpCode,
                        onValueChange = { code ->
                            onUpdateFields(null, code.filter { it.isDigit() }.take(8))
                        },
                        label = { Text("6-Digit OTP Code") },
                        enabled = !state.isProcessing,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_email_otp_input")
                    )
                }
                if (!state.statusMessage.isNullOrBlank()) {
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldForge
                    )
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (textToolbar.status == TextToolbarStatus.Shown) textToolbar.hide()
                    focusManager.clearFocus(force = true)
                    if (state.emailChangeOtpSent) onConfirmOtp() else onRequestOtp()
                },
                enabled = !state.isProcessing,
                modifier = Modifier.testTag("dialog_change_email_confirm")
            ) {
                Text(if (state.emailChangeOtpSent) "Verify OTP" else "Send OTP")
            }
        },
        dismissButton = {
            TextButton(onClick = cleanupAndDismiss, enabled = !state.isProcessing) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ChangePasswordDialog(
    isProcessing: Boolean,
    errorMessage: String?,
    onUpdatePassword: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val cleanupAndDismiss = {
        if (textToolbar.status == TextToolbarStatus.Shown) textToolbar.hide()
        focusManager.clearFocus(force = true)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = cleanupAndDismiss,
        icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        title = { Text("Update Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter a new password for your signed-in Supabase account.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Password") },
                    singleLine = true,
                    enabled = !isProcessing,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_new_password_input")
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (textToolbar.status == TextToolbarStatus.Shown) textToolbar.hide()
                    focusManager.clearFocus(force = true)
                    onUpdatePassword(newPassword)
                },
                enabled = !isProcessing,
                modifier = Modifier.testTag("dialog_update_password_confirm")
            ) {
                Text("Save Password")
            }
        },
        dismissButton = {
            TextButton(onClick = cleanupAndDismiss, enabled = !isProcessing) {
                Text("Cancel")
            }
        }
    )
}
