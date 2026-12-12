package com.example.adoublee.ui.sources

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.PrimaryButton
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.util.FileHelper
import com.example.adoublee.util.FileValidationResult
import com.example.adoublee.util.PickedFileInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSourceScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onUploadFile: (MultipartBody.Part) -> Unit,
    onCreateLink: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var pickedFile by remember { mutableStateOf<PickedFileInfo?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var sourceUrl by rememberSaveable { mutableStateOf("") }

    val httpsError = stringResource(R.string.error_url_https)
    val genericError = stringResource(R.string.error_generic)

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val info = withContext(Dispatchers.IO) { FileHelper.inspectUri(context, uri) }
            if (info == null) {
                pickedFile = null
                localError = genericError
                return@launch
            }
            when (val validation = FileHelper.validateFile(info.fileName, info.sizeBytes)) {
                is FileValidationResult.Valid -> {
                    pickedFile = info
                    localError = null
                }
                is FileValidationResult.Invalid -> {
                    pickedFile = null
                    localError = validation.message
                }
            }
        }
    }

    val displayedError = localError ?: errorMessage
    val fieldShape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium))

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.add_source_title)) },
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
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                        localError = null
                    },
                    text = { Text(text = stringResource(R.string.add_source_tab_file)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        localError = null
                    },
                    text = { Text(text = stringResource(R.string.add_source_tab_link)) }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(dimensionResource(R.dimen.padding_medium))
            ) {
                if (!displayedError.isNullOrBlank()) {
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
                            text = displayedError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
                        )
                    }
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))
                }

                if (selectedTab == 0) {
                    AdoubleeCard {
                        Text(
                            text = stringResource(R.string.add_source_file_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))

                        pickedFile?.let { file ->
                            Text(
                                text = stringResource(
                                    R.string.add_source_selected_file,
                                    file.fileName,
                                    FileHelper.formatFileSize(file.sizeBytes)
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                        }

                        OutlinedButton(
                            onClick = { filePickerLauncher.launch(FileHelper.PICKER_MIME_TYPES) },
                            shape = fieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(dimensionResource(R.dimen.button_height))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(
                                    if (pickedFile == null) {
                                        R.string.add_source_pick_file
                                    } else {
                                        R.string.add_source_change_file
                                    }
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_large)))

                    PrimaryButton(
                        text = stringResource(R.string.add_source_upload_btn),
                        enabled = pickedFile != null,
                        isLoading = isLoading,
                        onClick = {
                            val file = pickedFile ?: return@PrimaryButton
                            scope.launch {
                                val part = withContext(Dispatchers.IO) {
                                    FileHelper.toMultipartPart(context, file)
                                }
                                if (part != null) {
                                    localError = null
                                    onUploadFile(part)
                                } else {
                                    localError = genericError
                                }
                            }
                        }
                    )
                } else {
                    OutlinedTextField(
                        value = sourceUrl,
                        onValueChange = {
                            sourceUrl = it
                            localError = null
                        },
                        label = { Text(text = stringResource(R.string.add_source_url_label)) },
                        placeholder = { Text(text = stringResource(R.string.add_source_url_hint)) },
                        supportingText = { Text(text = stringResource(R.string.add_source_url_helper)) },
                        singleLine = true,
                        shape = fieldShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_large)))

                    PrimaryButton(
                        text = stringResource(R.string.add_source_save_link_btn),
                        enabled = sourceUrl.isNotBlank(),
                        isLoading = isLoading,
                        onClick = {
                            val trimmed = sourceUrl.trim()
                            if (!trimmed.startsWith("https://", ignoreCase = true)) {
                                localError = httpsError
                            } else {
                                localError = null
                                onCreateLink(trimmed)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddSourceScreenPreview() {
    AdoubleeTheme {
        AddSourceScreen(
            isLoading = false,
            errorMessage = null,
            onUploadFile = {},
            onCreateLink = {},
            onBackClick = {}
        )
    }
}
