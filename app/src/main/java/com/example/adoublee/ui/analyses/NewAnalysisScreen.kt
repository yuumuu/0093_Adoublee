package com.example.adoublee.ui.analyses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.PrimaryButton
import com.example.adoublee.ui.theme.AdoubleeTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAnalysisScreen(
    availableSources: List<SourceDto>,
    availableConfigs: List<ConfigDto>,
    preselectedSourceId: Long?,
    isLoading: Boolean,
    errorMessage: String?,
    onStartAnalysis: (sourceId: Long, configId: Long, context: String?) -> Unit,
    onAddSourceClick: () -> Unit,
    onAddConfigClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSourceId by rememberSaveable { mutableStateOf(preselectedSourceId) }
    var selectedConfigId by rememberSaveable { mutableStateOf<Long?>(null) }
    var analysisContext by rememberSaveable { mutableStateOf("") }
    var sourceExpanded by remember { mutableStateOf(false) }
    var configExpanded by remember { mutableStateOf(false) }
    var showConsentDialog by remember { mutableStateOf(false) }

    val selectedSource = availableSources.firstOrNull { it.id == selectedSourceId }
    val selectedConfig = availableConfigs.firstOrNull { it.id == selectedConfigId }
    val fieldShape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium))

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.new_analysis_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(dimensionResource(R.dimen.padding_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_medium))
        ) {
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = fieldShape,
                    border = BorderStroke(
                        width = dimensionResource(R.dimen.border_width),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
                    )
                }
            }

            AdoubleeCard {
                Text(
                    text = stringResource(R.string.new_analysis_source_label),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                if (availableSources.isEmpty()) {
                    Text(
                        text = stringResource(R.string.new_analysis_no_sources),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                    OutlinedButton(onClick = onAddSourceClick, shape = fieldShape) {
                        Text(text = stringResource(R.string.new_analysis_add_source_action))
                    }
                } else {
                    ExposedDropdownMenuBox(
                        expanded = sourceExpanded,
                        onExpandedChange = { sourceExpanded = !sourceExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedSource?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            placeholder = { Text(text = stringResource(R.string.new_analysis_source_placeholder)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceExpanded)
                            },
                            shape = fieldShape,
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = sourceExpanded,
                            onDismissRequest = { sourceExpanded = false }
                        ) {
                            availableSources.forEach { source ->
                                DropdownMenuItem(
                                    text = { Text(text = source.name) },
                                    onClick = {
                                        selectedSourceId = source.id
                                        sourceExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            AdoubleeCard {
                Text(
                    text = stringResource(R.string.new_analysis_config_label),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                if (availableConfigs.isEmpty()) {
                    Text(
                        text = stringResource(R.string.new_analysis_no_configs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                    OutlinedButton(onClick = onAddConfigClick, shape = fieldShape) {
                        Text(text = stringResource(R.string.new_analysis_add_config_action))
                    }
                } else {
                    ExposedDropdownMenuBox(
                        expanded = configExpanded,
                        onExpandedChange = { configExpanded = !configExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedConfig?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            placeholder = { Text(text = stringResource(R.string.new_analysis_config_placeholder)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = configExpanded)
                            },
                            shape = fieldShape,
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = configExpanded,
                            onDismissRequest = { configExpanded = false }
                        ) {
                            availableConfigs.forEach { config ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${config.name} (${config.keyColumns.joinToString(", ")})"
                                        )
                                    },
                                    onClick = {
                                        selectedConfigId = config.id
                                        configExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            AdoubleeCard {
                Text(
                    text = stringResource(R.string.new_analysis_context_label),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                OutlinedTextField(
                    value = analysisContext,
                    onValueChange = { if (it.length <= 1000) analysisContext = it },
                    minLines = 2,
                    maxLines = 4,
                    placeholder = { Text(text = stringResource(R.string.new_analysis_context_hint)) },
                    supportingText = { Text(text = stringResource(R.string.new_analysis_context_helper)) },
                    shape = fieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            PrimaryButton(
                text = stringResource(R.string.new_analysis_start_btn),
                enabled = selectedSource != null && selectedConfig != null,
                isLoading = isLoading,
                onClick = { showConsentDialog = true }
            )
        }
    }

    if (showConsentDialog && selectedSource != null && selectedConfig != null) {
        AiConsentDialog(
            onConfirm = {
                showConsentDialog = false
                onStartAnalysis(
                    selectedSource.id,
                    selectedConfig.id,
                    analysisContext.trim().takeIf { it.isNotEmpty() }
                )
            },
            onDismiss = { showConsentDialog = false }
        )
    }
}

@Composable
private fun AiConsentDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var accepted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.ai_consent_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.ai_consent_body),
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = accepted,
                        onCheckedChange = { accepted = it }
                    )
                    Text(
                        text = stringResource(R.string.ai_consent_checkbox),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = accepted
            ) {
                Text(text = stringResource(R.string.ai_consent_confirm_btn))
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
private fun NewAnalysisScreenPreview() {
    AdoubleeTheme {
        NewAnalysisScreen(
            availableSources = listOf(
                SourceDto(id = 1, type = "file", name = "Data Pelanggan", columns = listOf("email"))
            ),
            availableConfigs = listOf(
                ConfigDto(id = 1, name = "Cek Email", keyColumns = listOf("email"))
            ),
            preselectedSourceId = 1L,
            isLoading = false,
            errorMessage = null,
            onStartAnalysis = { _, _, _ -> },
            onAddSourceClick = {},
            onAddConfigClick = {},
            onBackClick = {}
        )
    }
}
