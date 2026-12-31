package com.example.adoublee.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.BuildConfig
import com.example.adoublee.R
import com.example.adoublee.data.storage.ServerMode
import com.example.adoublee.data.storage.ThemeMode
import com.example.adoublee.data.storage.UserSession
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.ConfirmDialog
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.viewmodel.ProfileSuccessType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    user: UserSession?,
    themeMode: ThemeMode,
    isLoading: Boolean,
    errorMessage: String?,
    successEvent: ProfileSuccessType?,
    onUpdateName: (String) -> Unit,
    onChangePassword: (current: String, newPassword: String, confirm: String) -> Unit,
    onDeleteAccount: (password: String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLogoutClick: () -> Unit,
    onFeedbackShown: () -> Unit,
    modifier: Modifier = Modifier,
    serverMode: ServerMode = ServerMode.AUTO,
    activeBaseUrl: String = BuildConfig.CLOUD_BASE_URL,
    isLocalServer: Boolean = false,
    onServerModeChange: (ServerMode) -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val nameUpdatedMsg = stringResource(R.string.profile_name_updated)
    val passwordUpdatedMsg = stringResource(R.string.profile_password_updated)
    val serverUpdatedMsg = stringResource(R.string.server_updated_feedback)

    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(errorMessage)
            onFeedbackShown()
        }
    }

    LaunchedEffect(successEvent) {
        when (successEvent) {
            ProfileSuccessType.NAME_UPDATED -> {
                showEditNameDialog = false
                snackbarHostState.showSnackbar(nameUpdatedMsg)
                onFeedbackShown()
            }
            ProfileSuccessType.PASSWORD_UPDATED -> {
                showChangePasswordDialog = false
                snackbarHostState.showSnackbar(passwordUpdatedMsg)
                onFeedbackShown()
            }
            ProfileSuccessType.ACCOUNT_DELETED -> {
                showDeleteAccountDialog = false
                onFeedbackShown()
            }
            ProfileSuccessType.SERVER_UPDATED -> {
                snackbarHostState.showSnackbar(serverUpdatedMsg)
                onFeedbackShown()
            }
            null -> Unit
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.profile_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(dimensionResource(R.dimen.padding_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_medium))
        ) {
            AdoubleeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val initials = user?.name
                        ?.trim()
                        ?.split(Regex("\\s+"))
                        ?.filter { it.isNotEmpty() }
                        ?.take(2)
                        ?.joinToString("") { it.first().uppercaseChar().toString() }
                        ?.ifEmpty { "?" } ?: "?"

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(dimensionResource(R.dimen.padding_medium)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user?.name.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showEditNameDialog = true },
                    enabled = user != null && !isLoading,
                    shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(R.string.profile_edit_name_btn))
                }
            }

            AdoubleeCard {
                Text(
                    text = stringResource(R.string.profile_theme_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.profile_theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.profile_theme_light),
                        ThemeMode.DARK to stringResource(R.string.profile_theme_dark)
                    )
                    options.forEach { (mode, label) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(text = label, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            AdoubleeCard {
                Text(
                    text = stringResource(R.string.server_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.server_active_url, activeBaseUrl),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLocalServer) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val serverOptions = listOf(
                        ServerMode.AUTO to stringResource(R.string.server_mode_auto),
                        ServerMode.CLOUD to stringResource(R.string.server_mode_cloud),
                        ServerMode.LOCAL to stringResource(R.string.server_mode_local)
                    )
                    serverOptions.forEach { (mode, label) ->
                        FilterChip(
                            selected = serverMode == mode,
                            onClick = { onServerModeChange(mode) },
                            enabled = !isLoading,
                            label = { Text(text = label, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.server_switch_helper),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AdoubleeCard {
                Text(
                    text = stringResource(R.string.profile_security_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showChangePasswordDialog = true },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.profile_change_password_btn))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showGuideDialog = true },
                    shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(R.string.profile_guide_privacy_btn))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(R.string.btn_logout))
                }
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = { showDeleteAccountDialog = true },
                    enabled = !isLoading,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(text = stringResource(R.string.profile_delete_account_btn))
                }
            }
        }
    }

    if (showEditNameDialog && user != null) {
        EditNameDialog(
            initialName = user.name,
            isLoading = isLoading,
            onConfirm = onUpdateName,
            onDismiss = { if (!isLoading) showEditNameDialog = false }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            isLoading = isLoading,
            onConfirm = onChangePassword,
            onDismiss = { if (!isLoading) showChangePasswordDialog = false }
        )
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text(text = stringResource(R.string.profile_guide_privacy_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = stringResource(R.string.profile_guide_privacy_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuideDialog = false }) {
                    Text(text = stringResource(R.string.profile_close_btn))
                }
            }
        )
    }

    if (showLogoutDialog) {
        ConfirmDialog(
            title = stringResource(R.string.profile_logout_confirm_title),
            message = stringResource(R.string.profile_logout_confirm_message),
            confirmLabel = stringResource(R.string.btn_logout),
            onConfirm = {
                showLogoutDialog = false
                onLogoutClick()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            isLoading = isLoading,
            onConfirm = onDeleteAccount,
            onDismiss = { if (!isLoading) showDeleteAccountDialog = false }
        )
    }
}

@Composable
private fun EditNameDialog(
    initialName: String,
    isLoading: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.profile_edit_name_dialog_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    showError = false
                },
                singleLine = true,
                isError = showError,
                supportingText = if (showError) {
                    { Text(text = stringResource(R.string.error_name_empty)) }
                } else {
                    null
                },
                label = { Text(text = stringResource(R.string.label_full_name)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        showError = true
                    } else {
                        onConfirm(trimmed)
                    }
                },
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(text = stringResource(R.string.btn_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
private fun ChangePasswordDialog(
    isLoading: Boolean,
    onConfirm: (current: String, newPassword: String, confirm: String) -> Unit,
    onDismiss: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.profile_change_password_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PasswordField(
                    value = current,
                    onValueChange = {
                        current = it
                        errorRes = null
                    },
                    label = stringResource(R.string.profile_current_password_label),
                    visible = showCurrent,
                    onToggleVisible = { showCurrent = !showCurrent }
                )
                PasswordField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorRes = null
                    },
                    label = stringResource(R.string.profile_new_password_label),
                    visible = showNew,
                    onToggleVisible = { showNew = !showNew }
                )
                PasswordField(
                    value = confirm,
                    onValueChange = {
                        confirm = it
                        errorRes = null
                    },
                    label = stringResource(R.string.profile_confirm_new_password_label),
                    visible = showNew,
                    onToggleVisible = { showNew = !showNew }
                )
                errorRes?.let { resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorRes = when {
                        current.isBlank() -> R.string.profile_current_password_empty
                        newPassword.length < 8 -> R.string.error_password_min
                        newPassword != confirm -> R.string.error_password_mismatch
                        else -> null
                    }
                    if (errorRes == null) {
                        onConfirm(current, newPassword, confirm)
                    }
                },
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(text = stringResource(R.string.btn_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
private fun DeleteAccountDialog(
    isLoading: Boolean,
    onConfirm: (password: String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.profile_delete_account_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        width = dimensionResource(R.dimen.border_width),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.profile_delete_account_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                PasswordField(
                    value = password,
                    onValueChange = {
                        password = it
                        showError = false
                    },
                    label = stringResource(R.string.profile_delete_password_label),
                    visible = visible,
                    onToggleVisible = { visible = !visible }
                )
                if (showError) {
                    Text(
                        text = stringResource(R.string.profile_current_password_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (password.isBlank()) {
                        showError = true
                    } else {
                        onConfirm(password)
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                } else {
                    Text(text = stringResource(R.string.profile_delete_confirm_btn))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(text = label) },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(
                        if (visible) R.string.cd_hide_password else R.string.cd_show_password
                    )
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    AdoubleeTheme {
        ProfileScreen(
            user = UserSession(id = 1L, name = "Haidar Yuum", email = "haidar@example.com"),
            themeMode = ThemeMode.SYSTEM,
            isLoading = false,
            errorMessage = null,
            successEvent = null,
            onUpdateName = {},
            onChangePassword = { _, _, _ -> },
            onDeleteAccount = {},
            onThemeModeChange = {},
            onLogoutClick = {},
            onFeedbackShown = {}
        )
    }
}
