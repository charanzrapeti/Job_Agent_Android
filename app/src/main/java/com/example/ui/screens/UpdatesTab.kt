package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MarkEmailRead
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
import com.example.data.UpdateStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FlatCard
import com.example.ui.components.StatusDotLabel
import com.example.ui.components.formatSerialNumber
import com.example.ui.components.formatTimestampCompact
import com.example.ui.components.updateStatusColor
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
fun UpdatesTab(
    jobs: List<JobItem>,
    onViewDetails: (String) -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
) {
    val unreadIds = remember(jobs) {
        jobs.filter { it.update != null && !it.update.read && it.update.hasContent }.map { it.id }
    }
    var expandedIds by remember { mutableStateOf(setOf<String>()) }

    if (jobs.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.MarkEmailRead,
            title = "No updates yet",
            subtitle = "Application replies, interview invites, and status changes will stream here.",
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (unreadIds.isEmpty()) {
                    "All caught up"
                } else {
                    "${unreadIds.size} unread"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (unreadIds.isEmpty()) TextTertiary else IndigoPrimary,
            )

            TextButton(
                onClick = { onMarkAllRead(unreadIds) },
                enabled = unreadIds.isNotEmpty(),
                modifier = Modifier.testTag("mark_all_read_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DoneAll,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (unreadIds.isNotEmpty()) IndigoPrimary else TextTertiary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Mark all read",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (unreadIds.isNotEmpty()) IndigoPrimary else TextTertiary,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("updates_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = jobs, key = { it.id }) { job ->
                val isExpanded = expandedIds.contains(job.id)
                UpdateJobRow(
                    job = job,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        val next = if (isExpanded) expandedIds - job.id else expandedIds + job.id
                        expandedIds = next
                        if (!isExpanded && job.update != null && !job.update.read) {
                            onMarkRead(job.id)
                        }
                    },
                    onViewDetails = { onViewDetails(job.id) },
                )
            }
        }
    }
}

@Composable
private fun UpdateJobRow(
    job: JobItem,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onViewDetails: () -> Unit,
) {
    val upd = job.update
    val status = upd?.statusEnum ?: UpdateStatus.WAITING
    val isUnread = upd != null && !upd.read && upd.hasContent
    val timestamp = upd?.updatedAt ?: job.updatedAt ?: job.createdAt

    FlatCard(
        containerColor = if (isUnread) IndigoSoft else SurfaceWhite,
        borderColor = if (isUnread) IndigoBorder else BorderHairline,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggleExpand)
            .testTag("update_job_card_${job.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            if (isUnread) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(IndigoPrimary),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 15.dp, end = 15.dp, top = 13.dp, bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatusDotLabel(
                                label = status.label,
                                color = updateStatusColor(status),
                            )
                            Text(
                                text = formatSerialNumber(job.serialNumber),
                                style = MonoSerialStyle,
                                color = TextTertiary,
                            )
                        }
                        Text(
                            text = formatTimestampCompact(timestamp),
                            style = MonoTimestampStyle,
                            color = TextTertiary,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (job.company.isNotBlank()) {
                        Text(
                            text = job.company,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val headline = upd?.headline?.takeIf { it.isNotBlank() }
                        ?: "Awaiting recruiter response"
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isUnread) FontWeight.Medium else FontWeight.Normal,
                        ),
                        color = if (isUnread) TextPrimary else TextSecondary,
                        maxLines = if (isExpanded) 4 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically(),
                    ) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            HorizontalDivider(color = if (isUnread) IndigoBorder else BorderSoft)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "EMAIL SUMMARY",
                                style = MonoTimestampStyle.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextTertiary,
                                ),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = upd?.summary?.takeIf { it.isNotBlank() }
                                    ?: "No email summary attached yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = if (isUnread) IndigoBorder else BorderSoft,
                    thickness = 1.dp,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 15.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse summary" else "Expand summary",
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isExpanded) "Hide summary" else "Show summary",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                        )
                    }

                    TextButton(
                        onClick = onViewDetails,
                        modifier = Modifier.testTag("update_view_details_${job.id}"),
                    ) {
                        Text(
                            text = "View Details",
                            style = MaterialTheme.typography.labelLarge,
                            color = IndigoPrimary,
                        )
                    }
                }
            }
        }
    }
}
