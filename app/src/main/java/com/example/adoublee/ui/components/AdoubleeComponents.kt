package com.example.adoublee.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.LocalAdoubleeDarkTheme
import com.example.adoublee.ui.theme.StatusErrorBgDark
import com.example.adoublee.ui.theme.StatusErrorBgLight
import com.example.adoublee.ui.theme.StatusErrorTextDark
import com.example.adoublee.ui.theme.StatusErrorTextLight
import com.example.adoublee.ui.theme.StatusNeutralBgDark
import com.example.adoublee.ui.theme.StatusNeutralBgLight
import com.example.adoublee.ui.theme.StatusNeutralTextDark
import com.example.adoublee.ui.theme.StatusNeutralTextLight
import com.example.adoublee.ui.theme.StatusSuccessBgDark
import com.example.adoublee.ui.theme.StatusSuccessBgLight
import com.example.adoublee.ui.theme.StatusSuccessTextDark
import com.example.adoublee.ui.theme.StatusSuccessTextLight
import com.example.adoublee.ui.theme.StatusWarningBgDark
import com.example.adoublee.ui.theme.StatusWarningBgLight
import com.example.adoublee.ui.theme.StatusWarningTextDark
import com.example.adoublee.ui.theme.StatusWarningTextLight

enum class StatusTone {
    SUCCESS,
    WARNING,
    ERROR,
    NEUTRAL
}

@Composable
fun StatusBadge(
    label: String,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAdoubleeDarkTheme.current
    val (bgColor, textColor) = when (tone) {
        StatusTone.SUCCESS -> if (isDark) {
            StatusSuccessBgDark to StatusSuccessTextDark
        } else {
            StatusSuccessBgLight to StatusSuccessTextLight
        }
        StatusTone.WARNING -> if (isDark) {
            StatusWarningBgDark to StatusWarningTextDark
        } else {
            StatusWarningBgLight to StatusWarningTextLight
        }
        StatusTone.ERROR -> if (isDark) {
            StatusErrorBgDark to StatusErrorTextDark
        } else {
            StatusErrorBgLight to StatusErrorTextLight
        }
        StatusTone.NEUTRAL -> if (isDark) {
            StatusNeutralBgDark to StatusNeutralTextDark
        } else {
            StatusNeutralBgLight to StatusNeutralTextLight
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
        modifier = modifier
            .fillMaxWidth()
            .height(dimensionResource(R.dimen.button_height))
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun LoadingView(
    modifier: Modifier = Modifier,
    message: String? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(dimensionResource(R.dimen.padding_large)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(strokeWidth = 3.dp)
        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))
        Text(
            text = message ?: stringResource(R.string.label_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ErrorView(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(dimensionResource(R.dimen.padding_large)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
            border = BorderStroke(
                width = dimensionResource(R.dimen.border_width),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
            )
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
            )
        }
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium))
            ) {
                Text(text = stringResource(R.string.btn_retry))
            }
        }
    }
}

@Composable
fun EmptyView(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(dimensionResource(R.dimen.padding_large)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium))
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = true
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(text = confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun StatusBadgePreview() {
    AdoubleeTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusBadge(label = "Selesai", tone = StatusTone.SUCCESS)
            StatusBadge(label = "Diproses", tone = StatusTone.WARNING)
            StatusBadge(label = "Gagal", tone = StatusTone.ERROR)
            StatusBadge(label = "Antre", tone = StatusTone.NEUTRAL)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyViewPreview() {
    AdoubleeTheme {
        EmptyView(
            title = "Belum ada sumber data",
            description = "Unggah berkas CSV/XLSX atau tambahkan tautan Google Sheets publik.",
            actionLabel = "Tambah Sumber",
            onActionClick = {}
        )
    }
}
