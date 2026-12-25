package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DocumentCategory
import com.example.data.MasterDocument
import com.example.data.UiState
import com.example.ui.components.CenteredErrorState
import com.example.ui.components.CenteredLoadingState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FlatCard
import com.example.ui.components.copyUrlToClipboard
import com.example.ui.components.normalizeUrl
import com.example.ui.components.openUrlExternally
import com.example.ui.theme.BackgroundCanvas
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoTimestampStyle
import com.example.ui.theme.StatusError
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDocumentsScreen(
    docsState: UiState<List<MasterDocument>>,
    onOpenDrawer: () -> Unit,
    onCreateDocument: (title: String, category: DocumentCategory, overleafUrl: String, description: String, onDone: (Boolean) -> Unit) -> Unit,
    onUpdateDocument: (docId: String, title: String, category: DocumentCategory, overleafUrl: String, description: String, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteDocument: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<DocumentCategory?>(null) }
    var editingDoc by remember { mutableStateOf<MasterDocument?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<MasterDocument?>(null) }

    Scaffold(
        containerColor = BackgroundCanvas,
        topBar = {
            Column(modifier = Modifier.background(SurfaceWhite)) {
                TopAppBar(
                    title = {
                        Text(
                            text = "My Documents",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("docs_open_drawer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = "Open navigation menu",
                                tint = TextPrimary,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = SurfaceWhite,
                    ),
                )
                HorizontalDivider(color = BorderHairline, thickness = 1.dp)
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = IndigoPrimary,
                contentColor = SurfaceWhite,
                shape = RoundedCornerShape(12.dp),
                elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp),
                modifier = Modifier.testTag("add_master_document_fab"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add master document",
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (docsState) {
                is UiState.Loading -> CenteredLoadingState()
                is UiState.Error -> CenteredErrorState(message = docsState.message)
                is UiState.Success -> {
                    val allDocs = docsState.data
                    val filtered = remember(allDocs, selectedCategory) {
                        if (selectedCategory == null) allDocs
                        else allDocs.filter { it.categoryEnum == selectedCategory }
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CategoryFilterChip(
                                label = "All (${allDocs.size})",
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                testTag = "doc_filter_all",
                            )
                            DocumentCategory.entries.forEach { cat ->
                                val count = allDocs.count { it.categoryEnum == cat }
                                CategoryFilterChip(
                                    label = "${cat.label} ($count)",
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    testTag = "doc_filter_${cat.wireValue}",
                                )
                            }
                        }

                        if (filtered.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.Outlined.Description,
                                title = if (selectedCategory == null) {
                                    "No master documents yet"
                                } else {
                                    "No ${selectedCategory?.label} templates"
                                },
                                subtitle = "Add your base Overleaf CV, motivation letter, or supporting templates to share with your linked agent.",
                                action = {
                                    Button(
                                        onClick = { showCreateDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = IndigoPrimary,
                                            contentColor = SurfaceWhite,
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Template")
                                    }
                                },
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("master_documents_list"),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = 96.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(items = filtered, key = { it.id }) { doc ->
                                    MasterDocumentCard(
                                        doc = doc,
                                        onCopy = {
                                            copyUrlToClipboard(context, doc.title, doc.overleafUrl)
                                        },
                                        onOpen = {
                                            openUrlExternally(context, doc.overleafUrl)
                                        },
                                        onEdit = { editingDoc = doc },
                                        onDelete = { pendingDelete = doc },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        MasterDocumentEditorDialog(
            initial = null,
            initialCategory = selectedCategory ?: DocumentCategory.CV,
            onDismiss = { showCreateDialog = false },
            onSave = { title, category, url, desc, done ->
                onCreateDocument(title, category, url, desc) { ok ->
                    done(ok)
                    if (ok) showCreateDialog = false
                }
            },
        )
    }

    editingDoc?.let { doc ->
        MasterDocumentEditorDialog(
            initial = doc,
            initialCategory = doc.categoryEnum,
            onDismiss = { editingDoc = null },
            onSave = { title, category, url, desc, done ->
                onUpdateDocument(doc.id, title, category, url, desc) { ok ->
                    done(ok)
                    if (ok) editingDoc = null
                }
            },
        )
    }

    pendingDelete?.let { doc ->
        ConfirmDeleteDialog(
            title = "Delete template?",
            message = "Remove \"${doc.title}\" from My Documents?",
            confirmLabel = "Delete",
            onConfirm = {
                pendingDelete = null
                onDeleteDocument(doc.id)
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            )
        },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) IndigoBorder else BorderHairline),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = SurfaceWhite,
            labelColor = TextSecondary,
            selectedContainerColor = IndigoSoft,
            selectedLabelColor = IndigoPrimary,
        ),
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
private fun MasterDocumentCard(
    doc: MasterDocument,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    FlatCard(modifier = Modifier.testTag("master_doc_card_${doc.id}")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = doc.categoryEnum.label.uppercase(),
                    style = MonoTimestampStyle.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = IndigoPrimary,
                    ),
                )

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_doc_${doc.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit template",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_doc_${doc.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete template",
                            tint = StatusError,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = doc.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.padding(end = 8.dp),
            )

            if (doc.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = doc.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = doc.overleafUrl,
                style = MonoTimestampStyle,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
        }

        HorizontalDivider(color = BorderSoft, thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onCopy,
                modifier = Modifier.testTag("copy_doc_${doc.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Link", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
            }

            Spacer(modifier = Modifier.weight(1f))

            TextButton(
                onClick = onOpen,
                modifier = Modifier.testTag("open_doc_${doc.id}"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open", color = IndigoPrimary, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MasterDocumentEditorDialog(
    initial: MasterDocument?,
    initialCategory: DocumentCategory,
    onDismiss: () -> Unit,
    onSave: (title: String, category: DocumentCategory, overleafUrl: String, description: String, onDone: (Boolean) -> Unit) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initialCategory) }
    var url by remember { mutableStateOf(initial?.overleafUrl.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text(
                text = if (initial == null) "Add Master Document" else "Edit Master Document",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Category selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DocumentCategory.entries.forEach { cat ->
                        val selected = cat == category
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) IndigoBorder else BorderHairline),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceWhite,
                                labelColor = TextSecondary,
                                selectedContainerColor = IndigoSoft,
                                selectedLabelColor = IndigoPrimary,
                            ),
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Title") },
                    placeholder = { Text("e.g., Base Android Engineer CV") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndigoPrimary,
                        unfocusedBorderColor = BorderHairline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_title_input"),
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        validationError = null
                    },
                    label = { Text("Overleaf URL") },
                    placeholder = { Text("https://www.overleaf.com/project/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndigoPrimary,
                        unfocusedBorderColor = BorderHairline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_url_input"),
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    placeholder = { Text("Notes about when to use this template") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndigoPrimary,
                        unfocusedBorderColor = BorderHairline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_description_input"),
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusError,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val normalizedUrl = normalizeUrl(url)
                    when {
                        cleanTitle.isEmpty() -> validationError = "Title is required."
                        normalizedUrl == null -> validationError = "Enter a valid Overleaf URL."
                        else -> {
                            isSaving = true
                            onSave(cleanTitle, category, normalizedUrl, description.trim()) {
                                isSaving = false
                            }
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndigoPrimary,
                    contentColor = SurfaceWhite,
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                modifier = Modifier.testTag("save_doc_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = SurfaceWhite,
                    )
                } else {
                    Text(if (initial == null) "Add" else "Save")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
            ) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
