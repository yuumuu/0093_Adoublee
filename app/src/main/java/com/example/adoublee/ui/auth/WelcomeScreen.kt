package com.example.adoublee.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.BuildConfig
import com.example.adoublee.R
import com.example.adoublee.data.storage.ServerMode
import com.example.adoublee.ui.components.PrimaryButton
import com.example.adoublee.ui.theme.AdoubleeTheme
import java.net.URI

@Composable
fun WelcomeScreen(
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onGuestLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    serverMode: ServerMode = ServerMode.AUTO,
    activeBaseUrl: String = BuildConfig.CLOUD_BASE_URL,
    isLocalServer: Boolean = false,
    onServerModeChange: (ServerMode) -> Unit = {}
) {
    var showGuestDialog by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    val serverHost = remember(activeBaseUrl) { extractHostPort(activeBaseUrl) }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = dimensionResource(R.dimen.padding_large)),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.adoublee_logo),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(24.dp))
            )

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_large)))

            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))

            Text(
                text = stringResource(R.string.welcome_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            PrimaryButton(
                text = stringResource(R.string.btn_login),
                onClick = onLoginClick
            )

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))

            OutlinedButton(
                onClick = onRegisterClick,
                shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimensionResource(R.dimen.button_height))
            ) {
                Text(
                    text = stringResource(R.string.btn_register),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))

            TextButton(
                onClick = { showGuestDialog = true },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.tertiary
                )
            ) {
                Text(text = stringResource(R.string.btn_guest_link))
            }

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_xs)))

            TextButton(
                onClick = { showServerDialog = true },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(
                    text = if (isLocalServer) {
                        stringResource(R.string.server_status_local, serverHost)
                    } else {
                        stringResource(R.string.server_status_cloud)
                    },
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }

    if (showGuestDialog) {
        GuestTokenDialog(
            onOpenToken = { rawInput ->
                val token = extractShareToken(rawInput)
                showGuestDialog = false
                onGuestLinkClick(token)
            },
            onDismiss = { showGuestDialog = false }
        )
    }

    if (showServerDialog) {
        ServerModeDialog(
            currentMode = serverMode,
            onSelectMode = { mode ->
                showServerDialog = false
                onServerModeChange(mode)
            },
            onDismiss = { showServerDialog = false }
        )
    }
}

@Composable
private fun ServerModeDialog(
    currentMode: ServerMode,
    onSelectMode: (ServerMode) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        Triple(ServerMode.AUTO, R.string.server_mode_auto, R.string.server_mode_auto_desc),
        Triple(ServerMode.CLOUD, R.string.server_mode_cloud, R.string.server_mode_cloud_desc),
        Triple(ServerMode.LOCAL, R.string.server_mode_local, R.string.server_mode_local_desc)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.server_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.server_dialog_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                options.forEach { (mode, titleRes, descRes) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentMode == mode,
                            onClick = { onSelectMode(mode) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(titleRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(descRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.profile_close_btn))
            }
        }
    )
}

private fun extractHostPort(url: String): String {
    return try {
        val uri = URI(url)
        if (uri.port > 0) "${uri.host}:${uri.port}" else uri.host ?: url
    } catch (_: Exception) {
        url
    }
}

@Composable
private fun GuestTokenDialog(
    onOpenToken: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.guest_link_dialog_title)) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    showError = false
                },
                singleLine = true,
                isError = showError,
                supportingText = if (showError) {
                    { Text(text = stringResource(R.string.error_guest_token_invalid)) }
                } else {
                    null
                },
                label = { Text(text = stringResource(R.string.guest_link_dialog_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (isValidGuestTokenInput(input)) {
                        onOpenToken(input)
                    } else {
                        showError = true
                    }
                },
                enabled = input.isNotBlank(),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.tertiary
                )
            ) {
                Text(text = stringResource(R.string.guest_link_dialog_open))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.tertiary
                )
            ) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}

internal fun extractShareToken(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.contains("/shares/") -> trimmed.substringAfterLast("/shares/").substringBefore("?")
        trimmed.contains("/share/") -> trimmed.substringAfterLast("/share/").substringBefore("?")
        else -> trimmed
    }.trim('/')
}

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val TOKEN_REGEX = Regex("^[A-Za-z0-9_-]{32,}$")

internal fun isValidEmail(email: String): Boolean {
    return EMAIL_REGEX.matches(email.trim())
}

/** Sesuai REQ-TMU-01: menerima URL tautan lengkap atau token minimal 32 karakter alfanumerik. */
internal fun isValidGuestTokenInput(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    val isUrl = trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("adoublee://", ignoreCase = true)
    return if (isUrl) {
        val hasSharePath = trimmed.contains("/shares/") || trimmed.contains("/share/")
        val extracted = extractShareToken(trimmed)
        hasSharePath && extracted.isNotBlank()
    } else {
        TOKEN_REGEX.matches(trimmed.trim('/'))
    }
}

@Preview(showBackground = true)
@Composable
private fun WelcomeScreenPreview() {
    AdoubleeTheme {
        WelcomeScreen(
            onLoginClick = {},
            onRegisterClick = {},
            onGuestLinkClick = {}
        )
    }
}
