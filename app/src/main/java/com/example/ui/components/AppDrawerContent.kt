package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.ui.auth.JobPulseMark
import com.example.ui.theme.BackgroundCanvas
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoTimestampStyle
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

enum class DrawerDestination(val route: String, val label: String) {
    JOBS("jobs", "Jobs"),
    MY_DOCUMENTS("documents", "My Documents"),
}

@Composable
fun AppDrawerContent(
    currentDestination: DrawerDestination,
    userEmail: String?,
    userProfile: UserProfile?,
    onSelectDestination: (DrawerDestination) -> Unit,
    onSignOutClick: () -> Unit,
) {
    ModalDrawerSheet(
        modifier = Modifier
            .width(300.dp)
            .fillMaxHeight(),
        drawerContainerColor = SurfaceWhite,
        drawerTonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Brand header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                JobPulseMark(modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "JobPulse",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    val displaySub = userProfile?.displayName?.takeIf { it.isNotBlank() }
                        ?: userEmail
                        ?: "User Portal"
                    Text(
                        text = displaySub,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = BorderSoft, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            // Strictly two destinations: Jobs & My Documents
            NavigationDrawerItem(
                label = {
                    Text(
                        text = DrawerDestination.JOBS.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                },
                selected = currentDestination == DrawerDestination.JOBS,
                onClick = { onSelectDestination(DrawerDestination.JOBS) },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.WorkOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                shape = RoundedCornerShape(8.dp),
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = IndigoSoft,
                    selectedIconColor = IndigoPrimary,
                    selectedTextColor = IndigoPrimary,
                    unselectedContainerColor = Color.Transparent,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .testTag("drawer_item_jobs"),
            )

            Spacer(modifier = Modifier.height(4.dp))

            NavigationDrawerItem(
                label = {
                    Text(
                        text = DrawerDestination.MY_DOCUMENTS.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                },
                selected = currentDestination == DrawerDestination.MY_DOCUMENTS,
                onClick = { onSelectDestination(DrawerDestination.MY_DOCUMENTS) },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                shape = RoundedCornerShape(8.dp),
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = IndigoSoft,
                    selectedIconColor = IndigoPrimary,
                    selectedTextColor = IndigoPrimary,
                    unselectedContainerColor = Color.Transparent,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .testTag("drawer_item_documents"),
            )

            Spacer(modifier = Modifier.weight(1f))

            // Linked Agent Status section
            val connected = userProfile?.agentConnected == true
            val agentLabel = userProfile?.agentLabel?.takeIf { it.isNotBlank() } ?: "No agent linked"
            val lastSeen = formatTimestampExact(userProfile?.agentLastSeenAt)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(10.dp),
                color = BackgroundCanvas,
                border = BorderStroke(1.dp, BorderHairline),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "LINKED AGENT",
                            style = MonoTimestampStyle.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = TextTertiary,
                            ),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (connected) StatusSuccess else TextTertiary),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (connected) "Connected" else "Offline",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (connected) StatusSuccess else TextSecondary,
                            )
                        }
                    }

                    Text(
                        text = agentLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = "Last seen: $lastSeen",
                        style = MonoTimestampStyle,
                        color = TextTertiary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BorderSoft, thickness = 1.dp)

            TextButton(
                onClick = onSignOutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .height(48.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        tint = StatusError,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusError,
                    )
                }
            }
        }
    }
}
