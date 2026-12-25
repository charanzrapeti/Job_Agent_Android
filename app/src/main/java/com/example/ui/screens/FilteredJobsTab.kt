package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.JobItem
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FlatCard
import com.example.ui.components.formatSerialNumber
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MonoSerialStyle
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun FilteredJobsTab(
    jobs: List<JobItem>,
    onViewDetails: (String) -> Unit,
    onRejectJob: (String) -> Unit,
) {
    var pendingReject by remember { mutableStateOf<JobItem?>(null) }

    if (jobs.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.Inbox,
            title = "No filtered jobs yet",
            subtitle = "New opportunities matched by your linked agent will appear here in real time.",
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("filtered_jobs_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items = jobs, key = { it.id }) { job ->
            FilteredJobRow(
                job = job,
                onViewDetails = { onViewDetails(job.id) },
                onRejectClick = { pendingReject = job },
            )
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    pendingReject?.let { job ->
        ConfirmDeleteDialog(
            title = "Reject job?",
            message = "This will permanently remove \"${job.title}\" at ${job.company.ifBlank { "this company" }} from JobPulse.",
            confirmLabel = "Reject",
            onConfirm = {
                pendingReject = null
                onRejectJob(job.id)
            },
            onDismiss = { pendingReject = null },
        )
    }
}

@Composable
private fun FilteredJobRow(
    job: JobItem,
    onViewDetails: () -> Unit,
    onRejectClick: () -> Unit,
) {
    FlatCard(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onViewDetails)
            .testTag("filtered_job_card_${job.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatSerialNumber(job.serialNumber),
                    style = MonoSerialStyle,
                    color = TextTertiary,
                )
                if (job.workMode.isNotBlank()) {
                    Text(
                        text = job.workMode,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = job.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(4.dp))

            val metaParts = buildList {
                if (job.company.isNotBlank()) add(job.company)
                if (job.location.isNotBlank()) add(job.location)
                val docCount = job.documents.size
                add(if (docCount == 1) "1 doc" else "$docCount docs")
            }
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        HorizontalDivider(color = BorderSoft, thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onRejectClick,
                modifier = Modifier.testTag("reject_job_button_${job.id}"),
            ) {
                Text(
                    text = "Reject",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = StatusError,
                )
            }

            TextButton(
                onClick = onViewDetails,
                modifier = Modifier.testTag("view_details_button_${job.id}"),
            ) {
                Text(
                    text = "View Details",
                    style = MaterialTheme.typography.labelLarge,
                    color = IndigoPrimary,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
