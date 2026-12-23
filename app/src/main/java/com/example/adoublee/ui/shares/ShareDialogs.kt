package com.example.adoublee.ui.shares

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.dto.CreatedShareResponseDto
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.SharesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateShareDialog(
    availableReports: List<ReportDto>,
    initialReportId: Long?,
    isSubmitting: Boolean,
    onConfirm: (reportId: Long, expiresInDays: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultReport = remember(availableReports, initialReportId) {
        availableReports.firstOrNull { it.id == initialReportId } ?: availableReports.firstOrNull()
    }
    var selectedReportId by remember(defaultReport) { mutableStateOf(defaultReport?.id) }
    var selectedDays by remember { mutableIntStateOf(7) }
    var menuExpanded by remember { mutableStateOf(false) }

    val selectedReport = availableReports.firstOrNull { it.id == selectedReportId }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.share_create_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (availableReports.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(dimensionResource(R.dimen.radius_small)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.share_no_reports_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.share_report_picker_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = menuExpanded,
                        onExpandedChange = { if (!isSubmitting) menuExpanded = !menuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedReport?.title ?: stringResource(R.string.share_report_picker_placeholder),
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded)
                            },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            availableReports.forEach { report ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = report.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        selectedReportId = report.id
                                        menuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.share_expiry_picker_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExpiryDaysChipRow(
                    selectedDays = selectedDays,
                    onSelectDays = { if (!isSubmitting) selectedDays = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val reportId = selectedReportId ?: return@Button
                    onConfirm(reportId, selectedDays)
                },
                enabled = selectedReportId != null && availableReports.isNotEmpty() && !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(text = stringResource(R.string.shares_create_btn))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
fun UpdateShareExpiryDialog(
    isSubmitting: Boolean,
    onConfirm: (expiresInDays: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDays by remember { mutableIntStateOf(7) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.share_update_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.share_update_dialog_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExpiryDaysChipRow(
                    selectedDays = selectedDays,
                    onSelectDays = { if (!isSubmitting) selectedDays = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedDays) },
                enabled = !isSubmitting
            ) {
                if (isSubmitting) {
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
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
fun OneTimeTokenDialog(
    createdShare: CreatedShareResponseDto,
    onCopyLink: (String) -> Unit,
    onCopyToken: (String) -> Unit,
    onShareExternal: (deepLink: String, token: String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.share_onetime_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(dimensionResource(R.dimen.radius_small)),
                    border = BorderStroke(
                        width = dimensionResource(R.dimen.border_width),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.share_onetime_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                TokenValueBox(
                    label = stringResource(R.string.share_onetime_deeplink_label),
                    value = createdShare.deepLinkUrl
                )

                TokenValueBox(
                    label = stringResource(R.string.share_onetime_token_label),
                    value = createdShare.token
                )

                Text(
                    text = stringResource(
                        R.string.share_onetime_expires,
                        DateFormatter.formatIsoToWib(createdShare.expiresAt ?: createdShare.share.expiresAt)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onCopyLink(createdShare.deepLinkUrl) },
                        shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = stringResource(R.string.share_copy_link_btn))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onCopyToken(createdShare.token) },
                            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(R.string.share_copy_token_btn), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onShareExternal(createdShare.deepLinkUrl, createdShare.token) },
                            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = stringResource(R.string.share_send_btn), maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.share_close_btn))
            }
        }
    )
}

@Composable
private fun TokenValueBox(
    label: String,
    value: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_small)),
            border = BorderStroke(
                width = dimensionResource(R.dimen.border_width),
                color = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun ExpiryDaysChipRow(
    selectedDays: Int,
    onSelectDays: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SharesViewModel.ALLOWED_EXPIRY_DAYS.forEach { days ->
            FilterChip(
                selected = selectedDays == days,
                onClick = { onSelectDays(days) },
                label = {
                    Text(
                        text = stringResource(R.string.share_expiry_days_option, days),
                        maxLines = 1
                    )
                }
            )
        }
    }
}
