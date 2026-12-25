package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.JobItem
import com.example.data.QueueFilter
import com.example.data.QueueStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FlatCard
import com.example.ui.components.StatusDotLabel
import com.example.ui.components.formatSerialNumber
import com.example.ui.components.formatTimestampCompact
import com.example.ui.components.queueStatusColor
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoSerialStyle
import com.example.ui.theme.MonoTimestampStyle
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun QueueTab(
    queuedJobs: List<JobItem>,
    selectedFilter: QueueFilter,
    onSelectFilter: (QueueFilter) -> Unit,
    onViewDetails: (String) -> Unit,
) {
    val counts = mapOf(
        QueueFilter.ALL to queuedJobs.size,
        QueueFilter.PENDING to queuedJobs.count { it.queueStatusEnum == QueueStatus.PENDING },
        QueueFilter.WORKING to queuedJobs.count { it.queueStatusEnum == QueueStatus.WORKING },
        QueueFilter.DONE to queuedJobs.count { it.queueStatusEnum == QueueStatus.DONE },
    )

    val filtered = when (selectedFilter) {
        QueueFilter.ALL -> queuedJobs
        QueueFilter.PENDING -> queuedJobs.filter { it.queueStatusEnum == QueueStatus.PENDING }
        QueueFilter.WORKING -> queuedJobs.filter { it.queueStatusEnum == QueueStatus.WORKING }
        QueueFilter.DONE -> queuedJobs.filter { it.queueStatusEnum == QueueStatus.DONE }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QueueFilter.entries.forEach { filter ->
                val selected = filter == selectedFilter
                val count = counts[filter] ?: 0
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(filter) },
                    label = {
                        Text(
                            text = "${filter.label} ($count)",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) IndigoBorder else BorderHairline,
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SurfaceWhite,
                        labelColor = TextSecondary,
                        selectedContainerColor = IndigoSoft,
                        selectedLabelColor = IndigoPrimary,
                    ),
                    modifier = Modifier.testTag("queue_filter_${filter.name.lowercase()}"),
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.PlaylistAddCheck,
                title = if (selectedFilter == QueueFilter.ALL) {
                    "Queue is empty"
                } else {
                    "No ${selectedFilter.label.lowercase()} jobs"
                },
                subtitle = if (selectedFilter == QueueFilter.ALL) {
                    "Approve a job from Filtered Jobs to queue it for submission."
                } else {
                    "Switch filters above to see other queued applications."
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("queue_jobs_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = filtered, key = { it.id }) { job ->
                    QueueJobRow(
                        job = job,
                        onViewDetails = { onViewDetails(job.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueJobRow(
    job: JobItem,
    onViewDetails: () -> Unit,
) {
    val status = job.queueStatusEnum
    val statusColor = queueStatusColor(status)

    FlatCard(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onViewDetails)
            .testTag("queue_job_card_${job.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatSerialNumber(job.serialNumber),
                    style = MonoSerialStyle,
                    color = TextTertiary,
                )
                StatusDotLabel(label = status.label, color = statusColor)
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

            val meta = listOfNotNull(
                job.company.takeIf { it.isNotBlank() },
                job.location.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        HorizontalDivider(color = BorderSoft, thickness = 1.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val timestamp = job.processedAt ?: job.approvedAt ?: job.updatedAt
            val prefix = when {
                job.processedAt != null -> "Processed "
                job.approvedAt != null -> "Approved "
                else -> "Updated "
            }
            Text(
                text = prefix + formatTimestampCompact(timestamp),
                style = MonoTimestampStyle,
                color = TextTertiary,
            )

            TextButton(
                onClick = onViewDetails,
                modifier = Modifier.testTag("queue_view_details_${job.id}"),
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
