package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppTab
import com.example.ui.theme.RahbarTheme

@Composable
fun RahbarAvatar(
    sizeDp: Int = 36,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_rahbar_avatar_1798615011427)
    } else {
        null
    }

    AsyncImage(
        model = R.drawable.img_rahbar_avatar_1798615011427,
        contentDescription = stringResource(R.string.cd_assistant_avatar),
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
    )
}

@Composable
fun RahbarTopBar(
    selectedTab: AppTab,
    showClearChat: Boolean,
    onClearChatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RahbarAvatar(sizeDp = 40)
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.brand_title_urdu),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                color = RahbarTheme.colors.securityContainer,
                                border = BorderStroke(1.dp, RahbarTheme.colors.securityBorder),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = RahbarTheme.colors.securityAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "محفوظ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RahbarTheme.colors.onSecurityContainer
                                    )
                                }
                            }
                        }
                        Text(
                            text = when (selectedTab) {
                                AppTab.CHAT -> stringResource(R.string.brand_subtitle_urdu)
                                AppTab.APPS -> "فون ایپس لانچر"
                                AppTab.SECURITY -> "GitHub APK اور حفاظتی لاگ"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (selectedTab == AppTab.CHAT && showClearChat) {
                    IconButton(
                        onClick = onClearChatClick,
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = stringResource(R.string.cd_clear_chat),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

@Composable
fun RahbarBottomNavBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        AppTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val (labelRes, selectedIcon, unselectedIcon, tag) = when (tab) {
                AppTab.CHAT -> NavMeta(
                    R.string.nav_chat,
                    Icons.Rounded.ChatBubble,
                    Icons.Outlined.ChatBubbleOutline,
                    "nav_chat_tab"
                )

                AppTab.APPS -> NavMeta(
                    R.string.nav_apps,
                    Icons.Rounded.Apps,
                    Icons.Outlined.Apps,
                    "nav_apps_tab"
                )

                AppTab.SECURITY -> NavMeta(
                    R.string.nav_security,
                    Icons.Rounded.VerifiedUser,
                    Icons.Outlined.VerifiedUser,
                    "nav_security_tab"
                )
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) selectedIcon else unselectedIcon,
                        contentDescription = stringResource(labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

@Composable
fun RahbarNavigationRail(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            RahbarAvatar(sizeDp = 44)
            Spacer(modifier = Modifier.height(8.dp))
        },
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.statusBarsPadding()
    ) {
        AppTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val (labelRes, selectedIcon, unselectedIcon, tag) = when (tab) {
                AppTab.CHAT -> NavMeta(
                    R.string.nav_chat,
                    Icons.Rounded.ChatBubble,
                    Icons.Outlined.ChatBubbleOutline,
                    "rail_chat_tab"
                )

                AppTab.APPS -> NavMeta(
                    R.string.nav_apps,
                    Icons.Rounded.Apps,
                    Icons.Outlined.Apps,
                    "rail_apps_tab"
                )

                AppTab.SECURITY -> NavMeta(
                    R.string.nav_security,
                    Icons.Rounded.VerifiedUser,
                    Icons.Outlined.VerifiedUser,
                    "rail_security_tab"
                )
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) selectedIcon else unselectedIcon,
                        contentDescription = stringResource(labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

private data class NavMeta(
    val labelRes: Int,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String
)
