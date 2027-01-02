package com.yogeshpaliyal.halo.ui.shell

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yogeshpaliyal.halo.data.AppThemeMode
import com.yogeshpaliyal.halo.ui.SettingIcons
import com.yogeshpaliyal.halo.ui.theme.ExpressiveGroupPosition
import com.yogeshpaliyal.halo.ui.theme.ExpressiveSectionHeader
import com.yogeshpaliyal.halo.ui.theme.ExpressiveSegmentedTabs
import com.yogeshpaliyal.halo.ui.theme.ExpressiveSwitchRow
import cu.axel.smartdock.R

/** Sheet for switching the in-app M3 Expressive theme (System / Light / Dark + Dynamic Color). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppThemeSheet(
    themeMode: AppThemeMode,
    dynamicColor: Boolean,
    onThemeMode: (AppThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val modes = listOf(AppThemeMode.SYSTEM, AppThemeMode.LIGHT, AppThemeMode.DARK)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = stringResource(R.string.shell_theme_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.shell_theme_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ExpressiveSectionHeader(
                title = stringResource(R.string.shell_theme_mode),
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
            )
            ExpressiveSegmentedTabs(
                labels = listOf(
                    stringResource(R.string.shell_theme_system),
                    stringResource(R.string.shell_theme_light),
                    stringResource(R.string.shell_theme_dark),
                ),
                selectedIndex = modes.indexOf(themeMode).coerceAtLeast(0),
                onSelect = { index -> onThemeMode(modes[index]) },
            )

            Spacer(Modifier.height(14.dp))

            ExpressiveSwitchRow(
                position = ExpressiveGroupPosition.SINGLE,
                icon = SettingIcons.Sparkle,
                title = stringResource(R.string.shell_dynamic_color_title),
                subtitle = if (dynamicSupported) stringResource(R.string.shell_dynamic_color_body)
                else stringResource(R.string.shell_dynamic_color_unavailable),
                checked = dynamicColor && dynamicSupported,
                enabled = dynamicSupported,
                onCheckedChange = onDynamicColor,
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}
