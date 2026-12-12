package com.example.adoublee.ui.configs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConfigFormScreen(
    editingConfig: ConfigDto?,
    availableSources: List<SourceDto>,
    preselectedSourceId: Long?,
    isLoading: Boolean,
    errorMessage: String?,
    onSaveSubmit: (
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEdit = editingConfig != null
    var name by rememberSaveable { mutableStateOf(editingConfig?.name.orEmpty()) }
    var normalizeCase by rememberSaveable { mutableStateOf(editingConfig?.normalizeCase ?: true) }
    var normalizeTrim by rememberSaveable { mutableStateOf(editingConfig?.normalizeTrim ?: true) }
    var selectedColumns by rememberSaveable {
        mutableStateOf(ArrayList(editingConfig?.keyColumns.orEmpty()))
    }
    var selectedSourceId by rememberSaveable { mutableStateOf(preselectedSourceId) }
    var customColumn by rememberSaveable { mutableStateOf("") }
    var sourceDropdownExpanded by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var columnsError by remember { mutableStateOf<String?>(null) }

    // Sinkronkan field saat data edit selesai dimuat dari server
    LaunchedEffect(editingConfig?.id) {
        if (editingConfig != null) {
            name = editingConfig.name
            normalizeCase = editingConfig.normalizeCase
            normalizeTrim = editingConfig.normalizeTrim
            selectedColumns = ArrayList(editingConfig.keyColumns)
        }
    }

    val selectedSource = availableSources.firstOrNull { it.id == selectedSourceId }
    val emptyNameMsg = stringResource(R.string.error_config_name_empty)
    val emptyColumnsMsg = stringResource(R.string.error_config_columns_empty)
    val fieldShape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium))

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isEdit) R.string.config_form_edit_title else R.string.config_form_create_title
                        )
                    )
                },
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

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text(text = stringResource(R.string.config_name_label)) },
                placeholder = { Text(text = stringResource(R.string.config_name_hint)) },
                singleLine = true,
                shape = fieldShape,
                isError = nameError != null,
                supportingText = nameError?.let { msg -> { Text(text = msg) } },
                modifier = Modifier.fillMaxWidth()
            )

            AdoubleeCard {
                Text(
                    text = stringResource(R.string.config_key_columns_section),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))

                if (availableSources.isEmpty()) {
                    Text(
                        text = stringResource(R.string.config_source_no_sources),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = sourceDropdownExpanded,
                        onExpandedChange = { sourceDropdownExpanded = !sourceDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedSource?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(text = stringResource(R.string.config_source_picker_label)) },
                            placeholder = { Text(text = stringResource(R.string.config_source_picker_placeholder)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceDropdownExpanded)
                            },
                            shape = fieldShape,
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = sourceDropdownExpanded,
                            onDismissRequest = { sourceDropdownExpanded = false }
                        ) {
                            availableSources.forEach { source ->
                                DropdownMenuItem(
                                    text = { Text(text = source.name) },
                                    onClick = {
                                        selectedSourceId = source.id
                                        sourceDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (selectedSource != null && selectedSource.columns.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            selectedSource.columns.forEach { col ->
                                val isSelected = selectedColumns.contains(col)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        columnsError = null
                                        selectedColumns = if (isSelected) {
                                            ArrayList(selectedColumns.filterNot { it == col })
                                        } else {
                                            ArrayList(selectedColumns + col)
                                        }
                                    },
                                    label = { Text(text = col) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                Text(
                    text = stringResource(R.string.config_key_columns_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customColumn,
                        onValueChange = { customColumn = it },
                        singleLine = true,
                        label = { Text(text = stringResource(R.string.config_custom_column_label)) },
                        shape = fieldShape,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val trimmed = customColumn.trim()
                            if (trimmed.isNotEmpty() && !selectedColumns.contains(trimmed)) {
                                selectedColumns = ArrayList(selectedColumns + trimmed)
                                columnsError = null
                            }
                            customColumn = ""
                        },
                        shape = fieldShape,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .height(52.dp)
                    ) {
                        Text(text = stringResource(R.string.config_add_column_btn))
                    }
                }

                if (selectedColumns.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                    Text(
                        text = stringResource(R.string.config_selected_columns_label, selectedColumns.size),
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        selectedColumns.forEach { col ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    selectedColumns = ArrayList(selectedColumns.filterNot { it == col })
                                },
                                label = { Text(text = col) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.btn_delete)
                                    )
                                }
                            )
                        }
                    }
                }

                if (columnsError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = columnsError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            AdoubleeCard {
                Text(
                    text = stringResource(R.string.config_rules_section),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                RuleSwitchRow(
                    title = stringResource(R.string.config_rule_case_title),
                    description = stringResource(R.string.config_rule_case_desc),
                    checked = normalizeCase,
                    onCheckedChange = { normalizeCase = it }
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                RuleSwitchRow(
                    title = stringResource(R.string.config_rule_trim_title),
                    description = stringResource(R.string.config_rule_trim_desc),
                    checked = normalizeTrim,
                    onCheckedChange = { normalizeTrim = it }
                )
            }

            PrimaryButton(
                text = stringResource(if (isEdit) R.string.config_update_btn else R.string.config_save_btn),
                isLoading = isLoading,
                onClick = {
                    val trimmedName = name.trim()
                    val validName = trimmedName.isNotEmpty()
                    val validColumns = selectedColumns.isNotEmpty()
                    nameError = if (validName) null else emptyNameMsg
                    columnsError = if (validColumns) null else emptyColumnsMsg

                    if (validName && validColumns) {
                        onSaveSubmit(trimmedName, selectedColumns.toList(), normalizeCase, normalizeTrim)
                    }
                }
            )
        }
    }
}

@Composable
private fun RuleSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfigFormScreenPreview() {
    AdoubleeTheme {
        ConfigFormScreen(
            editingConfig = null,
            availableSources = listOf(
                SourceDto(
                    id = 1,
                    type = "file",
                    name = "Data Mahasiswa",
                    columns = listOf("nim", "nama", "email")
                )
            ),
            preselectedSourceId = 1L,
            isLoading = false,
            errorMessage = null,
            onSaveSubmit = { _, _, _, _ -> },
            onBackClick = {}
        )
    }
}
