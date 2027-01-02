package com.yogeshpaliyal.halo.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yogeshpaliyal.halo.ui.SettingIcons
import cu.axel.smartdock.R

/** Top bar shared across portrait and landscape app shells with Theme and Permissions actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShellTopBar(
    title: String,
    showBack: Boolean,
    missingRequiredPermission: Boolean,
    showActions: Boolean = true,
    onBack: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        },
        navigationIcon = {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                    )
                }
            }
        },
        actions = {
            if (showActions) {
                IconButton(onClick = onOpenTheme) {
                    Icon(
                        imageVector = SettingIcons.Sparkle,
                        contentDescription = stringResource(R.string.shell_theme_title),
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(onClick = onOpenPermissions) {
                    Box {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.manage_permissions),
                            modifier = Modifier.size(22.dp),
                        )
                        if (missingRequiredPermission) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error),
                            )
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

/** Portrait bottom NavigationBar switching between Dock and Radial hubs. */
@Composable
fun ShellBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onSelectTab(0) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_dock),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.tab_dock),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onSelectTab(1) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_radial_tile),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.tab_radial),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

/** Landscape tablet NavigationRail with Dock/Radial tabs and quick Theme/Permissions actions. */
@Composable
fun ShellNavRail(
    selectedTab: Int,
    missingRequiredPermission: Boolean,
    onSelectTab: (Int) -> Unit,
    onOpenTheme: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.padding(vertical = 4.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        NavigationRailItem(
            selected = selectedTab == 0,
            onClick = { onSelectTab(0) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_dock),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.tab_dock),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = NavigationRailItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        Spacer(Modifier.height(8.dp))
        NavigationRailItem(
            selected = selectedTab == 1,
            onClick = { onSelectTab(1) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_radial_tile),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.tab_radial),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = NavigationRailItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onOpenTheme) {
            Icon(
                imageVector = SettingIcons.Sparkle,
                contentDescription = stringResource(R.string.shell_theme_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        IconButton(onClick = onOpenPermissions) {
            Box {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.manage_permissions),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                if (missingRequiredPermission) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
