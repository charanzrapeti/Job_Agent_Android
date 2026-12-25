package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.JobItem
import com.example.data.JobStage
import com.example.data.QueueFilter
import com.example.data.UiState
import com.example.ui.components.CenteredErrorState
import com.example.ui.components.CenteredLoadingState
import com.example.ui.theme.BackgroundCanvas
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.IndigoBorder
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.NewUpdateBanner
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobsScreen(
    jobsState: UiState<List<JobItem>>,
    selectedQueueFilter: QueueFilter,
    newUpdateBanner: NewUpdateBanner?,
    onOpenDrawer: () -> Unit,
    onSelectQueueFilter: (QueueFilter) -> Unit,
    onViewDetails: (String) -> Unit,
    onRejectJob: (String) -> Unit,
    onMarkUpdateRead: (String) -> Unit,
    onMarkAllUpdatesRead: (List<String>) -> Unit,
    onDismissUpdateBanner: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()

    val allJobs = (jobsState as? UiState.Success)?.data.orEmpty()
    val filteredJobs = remember(allJobs) {
        allJobs
            .filter { it.stageEnum == JobStage.FILTERED }
            .sortedBy { it.serialNumber }
    }
    val queuedJobs = remember(allJobs) {
        allJobs
            .filter { it.stageEnum == JobStage.QUEUED }
            .sortedByDescending { it.approvedAt ?: it.updatedAt ?: Timestamp(0, 0) }
    }
    val updatesSortedJobs = remember(allJobs) {
        allJobs.sortedByDescending {
            it.update?.updatedAt ?: it.updatedAt ?: it.createdAt ?: Timestamp(0, 0)
        }
    }
    val unreadCount = remember(allJobs) {
        allJobs.count { it.update != null && !it.update.read && it.update.hasContent }
    }

    val tabTitles = listOf(
        "Filtered (${filteredJobs.size})",
        "Queue (${queuedJobs.size})",
        if (unreadCount > 0) "Updates ($unreadCount)" else "Updates",
    )

    Scaffold(
        containerColor = BackgroundCanvas,
        topBar = {
            Column(modifier = Modifier.background(SurfaceWhite)) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Jobs",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("open_drawer_button"),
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
                        titleContentColor = TextPrimary,
                    ),
                )

                TabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = SurfaceWhite,
                    contentColor = IndigoPrimary,
                    indicator = { tabPositions ->
                        if (pagerState.currentPage < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                                height = 2.dp,
                                color = IndigoPrimary,
                            )
                        }
                    },
                    divider = { HorizontalDivider(color = BorderHairline, thickness = 1.dp) },
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        val selected = pagerState.currentPage == index
                        Tab(
                            selected = selected,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) IndigoPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            modifier = Modifier.testTag("jobs_tab_$index"),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AnimatedVisibility(
                visible = newUpdateBanner != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
            ) {
                newUpdateBanner?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = IndigoSoft,
                        border = BorderStroke(1.dp, IndigoBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = IndigoPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = banner.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = banner.headline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                onClick = {
                                    onDismissUpdateBanner()
                                    scope.launch { pagerState.animateScrollToPage(2) }
                                },
                            ) {
                                Text("View", color = IndigoPrimary)
                            }
                            IconButton(onClick = onDismissUpdateBanner) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss update banner",
                                    tint = TextTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (jobsState) {
                    is UiState.Loading -> CenteredLoadingState()
                    is UiState.Error -> CenteredErrorState(message = jobsState.message)
                    is UiState.Success -> {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            when (page) {
                                0 -> FilteredJobsTab(
                                    jobs = filteredJobs,
                                    onViewDetails = onViewDetails,
                                    onRejectJob = onRejectJob,
                                )
                                1 -> QueueTab(
                                    queuedJobs = queuedJobs,
                                    selectedFilter = selectedQueueFilter,
                                    onSelectFilter = onSelectQueueFilter,
                                    onViewDetails = onViewDetails,
                                )
                                2 -> UpdatesTab(
                                    jobs = updatesSortedJobs,
                                    onViewDetails = onViewDetails,
                                    onMarkRead = onMarkUpdateRead,
                                    onMarkAllRead = onMarkAllUpdatesRead,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
