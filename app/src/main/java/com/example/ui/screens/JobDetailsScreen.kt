package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.JobDocumentItem
import com.example.data.JobItem
import com.example.data.JobStage
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FlatCard
import com.example.ui.components.StatusDotLabel
import com.example.ui.components.copyUrlToClipboard
import com.example.ui.components.formatSerialNumber
import com.example.ui.components.formatTimestampCompact
import com.example.ui.components.openUrlExternally
import com.example.ui.components.queueStatusColor
import com.example.ui.theme.BackgroundCanvas
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MonoSerialStyle
import com.example.ui.theme.MonoTimestampStyle
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBorder
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.SaveStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobDetailsScreen(
    job: JobItem?,
    saveStatus: SaveStatus,
    onBack: () -> Unit,
    onHumanInputsChanged: (String) -> Unit,
    onSaveHumanInputs: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onResetSaveStatus: () -> Unit,
) {
    val context = LocalContext.current
    var showRejectDialog by remember { mutableStateOf(false) }
    var humanInputsText by remember(job?.id) { mutableStateOf(job?.humanInputs.orEmpty()) }
    var hasUserEdited by remember(job?.id) { mutableStateOf(false) }

    // Sync incoming remote updates only when the user is not actively editing locally
    LaunchedEffect(job?.humanInputs) {
        if (job != null && !hasUserEdited) {
            humanInputsText = job.humanInputs
        }
    }

    DisposableEffect(Unit) {
        onDispose { onResetSaveStatus() }
    }

    Scaffold(
        containerColor = BackgroundCanvas,
        topBar = {
            Column(modifier = Modifier.background(SurfaceWhite)) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Job Details",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                            )
                            if (job != null) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = formatSerialNumber(job.serialNumber),
                                    style = MonoSerialStyle,
                                    color = TextTertiary,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("details_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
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
        bottomBar = {
            if (job != null) {
                Surface(
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderHairline),
                    shadowElevation = 0.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { showRejectDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("details_reject_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StatusErrorBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SurfaceWhite,
                                contentColor = StatusError,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reject",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        val isQueued = job.stageEnum == JobStage.QUEUED
                        Button(
                            onClick = onApprove,
                            enabled = !isQueued,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("details_approve_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndigoPrimary,
                                contentColor = SurfaceWhite,
                                disabledContainerColor = BackgroundCanvas,
                                disabledContentColor = TextSecondary,
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isQueued) {
                                    "In Queue · ${job.queueStatusEnum.label}"
                                } else {
                                    "Approve to Queue"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (job == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                EmptyStateView(
                    icon = Icons.Outlined.Description,
                    title = "Job not found",
                    subtitle = "This job may have been removed or updated from another device.",
                    action = {
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BorderHairline),
                        ) {
                            Text("Back to Jobs", color = IndigoPrimary)
                        }
                    },
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header card
            FlatCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val stageLabel = if (job.stageEnum == JobStage.QUEUED) {
                            "Queue · ${job.queueStatusEnum.label}"
                        } else {
                            "Filtered"
                        }
                        val stageColor = if (job.stageEnum == JobStage.QUEUED) {
                            queueStatusColor(job.queueStatusEnum)
                        } else {
                            IndigoPrimary
                        }
                        StatusDotLabel(label = stageLabel, color = stageColor)

                        if (job.postedDate.isNotBlank()) {
                            Text(
                                text = "Posted ${job.postedDate}",
                                style = MonoTimestampStyle,
                                color = TextTertiary,
                            )
                        } else if (job.createdAt != null) {
                            Text(
                                text = "Added ${formatTimestampCompact(job.createdAt)}",
                                style = MonoTimestampStyle,
                                color = TextTertiary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val meta = listOfNotNull(
                        job.company.takeIf { it.isNotBlank() },
                        job.location.takeIf { it.isNotBlank() },
                        job.workMode.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Job Description
            FlatCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionLabel("JOB DESCRIPTION")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = job.description.ifBlank { "No description provided." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (job.description.isBlank()) TextTertiary else TextPrimary,
                    )
                }
            }

            // Read-only AI Modifications
            FlatCard(
                containerColor = SurfaceWhite,
                borderColor = BorderHairline,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = IndigoPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            SectionLabel("AI MODIFICATIONS")
                        }
                        Text(
                            text = "Read-only",
                            style = MonoTimestampStyle,
                            color = TextTertiary,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = BackgroundCanvas,
                        border = BorderStroke(1.dp, BorderSoft),
                    ) {
                        Text(
                            text = job.aiModifications.ifBlank { "No AI modifications recorded for this job." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (job.aiModifications.isBlank()) TextTertiary else TextSecondary,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // Editable Human Inputs
            FlatCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionLabel("HUMAN INPUTS")
                        val (statusText, statusColor) = when (saveStatus) {
                            SaveStatus.IDLE -> "Auto-saves" to TextTertiary
                            SaveStatus.SAVING -> "Saving…" to IndigoPrimary
                            SaveStatus.SAVED -> "Saved" to StatusSuccess
                            SaveStatus.ERROR -> "Save failed" to StatusError
                        }
                        Text(
                            text = statusText,
                            style = MonoTimestampStyle,
                            color = statusColor,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = humanInputsText,
                        onValueChange = { updated ->
                            hasUserEdited = true
                            humanInputsText = updated
                            onHumanInputsChanged(updated)
                        },
                        placeholder = {
                            Text(
                                text = "Add notes, tweaks, or instructions for your application...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("human_inputs_field"),
                        minLines = 3,
                        maxLines = 8,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndigoPrimary,
                            unfocusedBorderColor = BorderHairline,
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = BackgroundCanvas,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        OutlinedButton(
                            onClick = {
                                hasUserEdited = false
                                onSaveHumanInputs(humanInputsText)
                            },
                            enabled = saveStatus != SaveStatus.SAVING,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BorderHairline),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_human_inputs_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = null,
                                tint = IndigoPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save Notes",
                                style = MaterialTheme.typography.labelLarge,
                                color = IndigoPrimary,
                            )
                        }
                    }
                }
            }

            // Attached Documents
            FlatCard {
                Column(modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionLabel("ATTACHED DOCUMENTS")
                        Text(
                            text = "${job.documents.size}",
                            style = MonoSerialStyle,
                            color = TextTertiary,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (job.documents.isEmpty()) {
                        Text(
                            text = "No tailored documents attached yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextTertiary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    } else {
                        job.documents.forEachIndexed { index, doc ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = BorderSoft,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            AttachedDocumentRow(
                                document = doc,
                                onCopyUrl = {
                                    copyUrlToClipboard(context, doc.title.ifBlank { "Overleaf link" }, doc.overleafUrl)
                                },
                                onOpenUrl = {
                                    openUrlExternally(context, doc.overleafUrl)
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showRejectDialog && job != null) {
        ConfirmDeleteDialog(
            title = "Reject job?",
            message = "This will permanently remove \"${job.title}\" at ${job.company.ifBlank { "this company" }} from JobPulse.",
            confirmLabel = "Reject",
            onConfirm = {
                showRejectDialog = false
                onReject()
            },
            onDismiss = { showRejectDialog = false },
        )
    }
}

@Composable
private fun AttachedDocumentRow(
    document: JobDocumentItem,
    onCopyUrl: () -> Unit,
    onOpenUrl: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = document.categoryEnum.label.uppercase(),
                style = MonoTimestampStyle.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = IndigoPrimary,
                ),
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = document.title.ifBlank { "Untitled Document" },
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )

        if (document.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = document.description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        if (document.overleafUrl.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = document.overleafUrl,
                style = MonoTimestampStyle,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onCopyUrl,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("copy_job_doc_${document.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy URL", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                }

                TextButton(
                    onClick = onOpenUrl,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("open_job_doc_${document.id}"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Link", color = IndigoPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MonoTimestampStyle.copy(
            fontWeight = FontWeight.SemiBold,
            color = TextTertiary,
        ),
    )
}
