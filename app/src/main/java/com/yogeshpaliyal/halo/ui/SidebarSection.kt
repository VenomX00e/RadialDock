package com.yogeshpaliyal.halo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yogeshpaliyal.halo.data.AppEntry
import com.yogeshpaliyal.halo.data.HoldDelay
import com.yogeshpaliyal.halo.data.Prefs
import com.yogeshpaliyal.halo.data.SidebarColorMode
import com.yogeshpaliyal.halo.data.SidebarCornerStyle
import com.yogeshpaliyal.halo.data.SidebarSlideAction
import com.yogeshpaliyal.halo.data.TapAction
import com.yogeshpaliyal.halo.overlay.BubblePalette
import cu.axel.smartdock.R
import kotlin.math.roundToInt

/**
 * Complete `SIDE BAR` section styled uniformly with Smart Dock's `ubk_*` design system
 * and matching the `BUBBLE` section layout.
 */
@Composable
fun SidebarSettings(
    enabled: Boolean,
    onEnabled: (Boolean) -> Unit,
    onRight: Boolean,
    onEdge: (Boolean) -> Unit,
    bothEdges: Boolean,
    onBothEdges: (Boolean) -> Unit,
    offsetPctPortrait: Int,
    onOffsetPctPortrait: (Int) -> Unit,
    offsetPctLandscape: Int,
    onOffsetPctLandscape: (Int) -> Unit,
    thicknessDp: Int,
    onThicknessDp: (Int) -> Unit,
    heightDp: Int,
    onHeightDp: (Int) -> Unit,
    grabPaddingDp: Int,
    onGrabPaddingDp: (Int) -> Unit,
    opacity: Float,
    onOpacity: (Float) -> Unit,
    cornerStyle: SidebarCornerStyle,
    onCornerStyle: (SidebarCornerStyle) -> Unit,
    colorMode: SidebarColorMode,
    onColorMode: (SidebarColorMode) -> Unit,
    bubblePalette: BubblePalette,
    tapAction: TapAction,
    onTapAction: (TapAction) -> Unit,
    doubleTapAction: TapAction,
    onDoubleTapAction: (TapAction) -> Unit,
    tapApp: AppEntry?,
    doubleTapApp: AppEntry?,
    onChooseTapApp: () -> Unit,
    onChooseDoubleTapApp: () -> Unit,
    holdDelay: HoldDelay,
    onHoldDelay: (HoldDelay) -> Unit,
    haptics: Boolean,
    onHaptics: (Boolean) -> Unit,
    slideAction: SidebarSlideAction,
    onSlideAction: (SidebarSlideAction) -> Unit,
    seekSeconds: Int,
    onSeekSeconds: (Int) -> Unit,
    canWriteBrightness: Boolean,
    hasNotificationAccess: Boolean,
    onOpenWriteSettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    hideFullscreen: Boolean,
    onHideFullscreen: (Boolean) -> Unit,
    hiddenAppsCount: Int,
    hasUsage: Boolean,
    onChooseHiddenApps: () -> Unit,
) {
    val res = LocalContext.current.resources
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val activeOffsetPct = if (isLandscape) offsetPctLandscape else offsetPctPortrait
    val overSafeLimit = heightDp > Prefs.SIDEBAR_SAFE_HEIGHT_DP

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Independent Side Bar toggle
        DockCard {
            SwitchRow(
                icon = SettingIcons.Edge,
                title = stringResource(R.string.sidebar_enabled_title),
                body = stringResource(R.string.sidebar_enabled_body),
                checked = enabled,
                onChange = onEnabled,
                tone = BadgeTone.BLUE,
            )
        }

        // Live edge preview showing offset %, thickness, height, and 200 dp safe zone
        MutedWhenDisabled(enabled = enabled) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SidebarEdgePreviewCard(
                    onRight = onRight,
                    bothEdges = bothEdges,
                    offsetPct = activeOffsetPct,
                    thicknessDp = thicknessDp,
                    heightDp = heightDp,
                    grabPaddingDp = grabPaddingDp,
                    opacity = opacity,
                    cornerStyle = cornerStyle,
                    colorMode = colorMode,
                    bubblePalette = bubblePalette,
                    overSafeLimit = overSafeLimit,
                )

                // EDGE & POSITION (matches user's reference image)
                SettingsGroup(stringResource(R.string.sidebar_group_edge)) {
            Column(Modifier.padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 10.dp)) {
                Text(
                    stringResource(R.string.sidebar_edge_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(10.dp))
                EdgeSegmentPicker(onRight = onRight, onEdge = onEdge)
            }

            SwitchRow(
                icon = SettingIcons.BothEdges,
                title = stringResource(R.string.sidebar_both_edges_title),
                body = stringResource(R.string.sidebar_both_edges_body),
                checked = bothEdges,
                onChange = onBothEdges,
                tone = BadgeTone.TEAL,
            )

            SidebarSliderRow(
                icon = SettingIcons.Swap,
                title = stringResource(R.string.sidebar_offset_portrait_title),
                body = stringResource(R.string.sidebar_offset_portrait_body),
                valueLabel = stringResource(R.string.unit_percent, offsetPctPortrait),
                value = offsetPctPortrait.toFloat(),
                valueRange = 0f..100f,
                onValueChange = { onOffsetPctPortrait(it.roundToInt()) },
                tone = BadgeTone.BLUE,
            )

            SidebarSliderRow(
                icon = SettingIcons.Swap,
                title = stringResource(R.string.sidebar_offset_landscape_title),
                body = stringResource(R.string.sidebar_offset_landscape_body),
                valueLabel = stringResource(R.string.unit_percent, offsetPctLandscape),
                value = offsetPctLandscape.toFloat(),
                valueRange = 0f..100f,
                onValueChange = { onOffsetPctLandscape(it.roundToInt()) },
                tone = BadgeTone.TEAL,
            )

            SidebarSliderRow(
                icon = SettingIcons.Size,
                title = stringResource(R.string.sidebar_thickness_title),
                body = stringResource(R.string.sidebar_thickness_body),
                valueLabel = stringResource(R.string.unit_dp, thicknessDp),
                value = thicknessDp.toFloat(),
                valueRange = Prefs.SIDEBAR_MIN_THICKNESS_DP.toFloat()..Prefs.SIDEBAR_MAX_THICKNESS_DP.toFloat(),
                onValueChange = { onThicknessDp(it.roundToInt()) },
                tone = BadgeTone.PURPLE,
            )

            SidebarSliderRow(
                icon = SettingIcons.Drag,
                title = stringResource(R.string.sidebar_height_title),
                body = stringResource(R.string.sidebar_height_body),
                valueLabel = stringResource(R.string.unit_dp, heightDp),
                value = heightDp.toFloat(),
                valueRange = Prefs.SIDEBAR_MIN_HEIGHT_DP.toFloat()..Prefs.SIDEBAR_MAX_HEIGHT_DP.toFloat(),
                onValueChange = { onHeightDp(it.roundToInt()) },
                tone = if (overSafeLimit) BadgeTone.AMBER else BadgeTone.TEAL,
                isWarning = overSafeLimit,
            )

            AnimatedVisibility(visible = overSafeLimit) {
                SafeLimitWarningBanner()
            }

            SidebarSliderRow(
                icon = SettingIcons.Hold,
                title = stringResource(R.string.sidebar_grab_padding_title),
                body = stringResource(R.string.sidebar_grab_padding_body),
                valueLabel = stringResource(R.string.unit_dp, grabPaddingDp),
                value = grabPaddingDp.toFloat(),
                valueRange = 0f..Prefs.SIDEBAR_MAX_GRAB_PADDING_DP.toFloat(),
                onValueChange = { onGrabPaddingDp(it.roundToInt()) },
                tone = BadgeTone.GRAY,
            )
        }

        // LOOK
        SettingsGroup(stringResource(R.string.sidebar_group_look)) {
            SidebarSliderRow(
                icon = SettingIcons.Opacity,
                title = stringResource(R.string.opacity),
                body = stringResource(R.string.sidebar_opacity_body),
                valueLabel = stringResource(R.string.unit_percent, (opacity * 100).roundToInt()),
                value = opacity,
                valueRange = 0.2f..1f,
                onValueChange = onOpacity,
                tone = BadgeTone.BLUE,
            )
            ChoiceRow(
                icon = SettingIcons.Size,
                title = stringResource(R.string.sidebar_corner_style_title),
                value = cornerStyle,
                options = SidebarCornerStyle.entries,
                label = { res.getString(it.labelRes) },
                detail = { res.getString(it.descriptionRes) },
                optionIcon = { SettingIcons.Size },
                onSelect = onCornerStyle,
                tone = BadgeTone.PURPLE,
            )
            ChoiceRow(
                icon = SettingIcons.Sparkle,
                title = stringResource(R.string.sidebar_color_title),
                value = colorMode,
                options = SidebarColorMode.entries,
                label = { res.getString(it.labelRes) },
                detail = { res.getString(it.descriptionRes) },
                optionIcon = { SettingIcons.Sparkle },
                onSelect = onColorMode,
                tone = BadgeTone.ORANGE,
            )
        }

        // INDEPENDENT GESTURES
        SettingsGroup(stringResource(R.string.sidebar_group_gestures)) {
            ChoiceRow(
                icon = SettingIcons.Tap,
                title = stringResource(R.string.gesture_tap_title),
                value = tapAction,
                options = TapAction.entries,
                label = { res.getString(it.labelRes) },
                detail = {
                    if (it == TapAction.OPEN_APP && tapApp != null) res.getString(R.string.tap_opens, tapApp.label)
                    else res.getString(it.descriptionRes)
                },
                optionIcon = { SettingIcons.Tap },
                onSelect = onTapAction,
                tone = BadgeTone.BLUE,
            )
            if (tapAction == TapAction.OPEN_APP) {
                SidebarAppPickRow(tapApp, onChooseTapApp)
            }
            ChoiceRow(
                icon = SettingIcons.DoubleTap,
                title = stringResource(R.string.gesture_double_title),
                value = doubleTapAction,
                options = TapAction.entries,
                label = { res.getString(it.labelRes) },
                detail = {
                    if (it == TapAction.OPEN_APP && doubleTapApp != null) res.getString(R.string.tap_opens, doubleTapApp.label)
                    else res.getString(it.descriptionRes)
                },
                optionIcon = { SettingIcons.DoubleTap },
                onSelect = onDoubleTapAction,
                tone = BadgeTone.PURPLE,
            )
            if (doubleTapAction == TapAction.OPEN_APP) {
                SidebarAppPickRow(doubleTapApp, onChooseDoubleTapApp)
            }
            ChoiceRow(
                icon = SettingIcons.Timer,
                title = stringResource(R.string.hold_delay),
                value = holdDelay,
                options = HoldDelay.entries,
                label = { res.getString(it.labelRes) },
                detail = { res.getString(R.string.unit_ms, it.millis.toInt()) },
                optionIcon = { SettingIcons.Timer },
                onSelect = onHoldDelay,
                tone = BadgeTone.AMBER,
            )
            SwitchRow(
                icon = SettingIcons.Haptics,
                title = stringResource(R.string.haptics),
                body = stringResource(R.string.haptics_body),
                checked = haptics,
                onChange = onHaptics,
                tone = BadgeTone.TEAL,
            )
        }

        // VERTICAL SLIDE
        SettingsGroup(stringResource(R.string.sidebar_group_slide)) {
            ChoiceRow(
                icon = SettingIcons.Swap,
                title = stringResource(R.string.sidebar_slide_title),
                value = slideAction,
                options = SidebarSlideAction.entries,
                label = { res.getString(it.labelRes) },
                detail = { res.getString(it.descriptionRes) },
                optionIcon = {
                    when (it) {
                        SidebarSlideAction.OFF -> SettingIcons.Swap
                        SidebarSlideAction.VOLUME -> SettingIcons.Volume
                        SidebarSlideAction.BRIGHTNESS -> SettingIcons.Brightness
                        SidebarSlideAction.MUSIC_SCRUB -> SettingIcons.Timer
                    }
                },
                onSelect = onSlideAction,
                tone = BadgeTone.TEAL,
            )
            if (slideAction == SidebarSlideAction.MUSIC_SCRUB) {
                SidebarSliderRow(
                    icon = SettingIcons.Timer,
                    title = stringResource(R.string.sidebar_seek_seconds_title),
                    body = stringResource(R.string.sidebar_seek_seconds_body),
                    valueLabel = "${seekSeconds}s",
                    value = seekSeconds.toFloat(),
                    valueRange = Prefs.SIDEBAR_MIN_SEEK_SEC.toFloat()..Prefs.SIDEBAR_MAX_SEEK_SEC.toFloat(),
                    onValueChange = { onSeekSeconds(it.roundToInt()) },
                    tone = BadgeTone.PURPLE,
                )
            }
            if (slideAction == SidebarSlideAction.BRIGHTNESS && !canWriteBrightness) {
                ActionRow(
                    icon = SettingIcons.Brightness,
                    title = stringResource(R.string.sidebar_slide_need_brightness),
                    body = stringResource(R.string.sidebar_slide_brightness_desc),
                    tone = BadgeTone.AMBER,
                    onClick = onOpenWriteSettings,
                )
            }
            if (slideAction == SidebarSlideAction.MUSIC_SCRUB && !hasNotificationAccess) {
                ActionRow(
                    icon = SettingIcons.Timer,
                    title = stringResource(R.string.sidebar_slide_need_notifications),
                    body = stringResource(R.string.sidebar_slide_music_desc),
                    tone = BadgeTone.AMBER,
                    onClick = onOpenNotificationAccess,
                )
            }
        }

        // INDEPENDENT AUTO-HIDE
        SettingsGroup(stringResource(R.string.sidebar_group_auto_hide)) {
            SwitchRow(
                icon = SettingIcons.Fullscreen,
                title = stringResource(R.string.hide_fullscreen),
                body = stringResource(R.string.sidebar_hide_fullscreen_body),
                checked = hideFullscreen,
                onChange = onHideFullscreen,
                tone = BadgeTone.ORANGE,
            )
            ActionRow(
                icon = SettingIcons.Apps,
                title = stringResource(R.string.sidebar_hide_in_title),
                body = when {
                    !hasUsage -> stringResource(R.string.hide_in_needs_usage)
                    hiddenAppsCount == 0 -> stringResource(R.string.hide_in_pick)
                    else -> plural(R.plurals.hidden_in_apps, hiddenAppsCount)
                },
                enabled = hasUsage,
                tone = BadgeTone.GRAY,
                onClick = onChooseHiddenApps,
            )
        }
            }
        }
    }
}

@Composable
private fun EdgeSegmentPicker(onRight: Boolean, onEdge: (Boolean) -> Unit) {
    val bg = colorResource(R.color.ubk_surface_elevated)
    val stroke = colorResource(R.color.ubk_card_stroke)
    val activeBg = colorResource(R.color.ubk_icon_blue_bg)
    val activeFg = colorResource(R.color.ubk_accent_bright)
    val inactiveFg = colorResource(R.color.ubk_chevron)

    Row(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, stroke, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(false to R.string.sidebar_edge_left, true to R.string.sidebar_edge_right).forEach { (right, labelRes) ->
            val selected = onRight == right
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) activeBg else Color.Transparent)
                    .then(
                        if (selected) Modifier.border(1.dp, activeFg.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
                        else Modifier,
                    )
                    .clickable { onEdge(right) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(labelRes),
                    color = if (selected) activeFg else inactiveFg,
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun SidebarSliderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    tone: BadgeTone,
    isWarning: Boolean = false,
) {
    val accent = if (isWarning) colorResource(R.color.ubk_icon_amber_fg) else MaterialTheme.colorScheme.primary
    Column {
        SettingRow(icon = icon, title = title, body = body, tone = tone) {
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
            ),
            modifier = Modifier.padding(start = RowTextIndent, end = 16.dp),
        )
    }
}

@Composable
private fun SafeLimitWarningBanner() {
    val bg = colorResource(R.color.ubk_icon_amber_bg)
    val fg = colorResource(R.color.ubk_icon_amber_fg)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 14.dp, top = 4.dp, bottom = 6.dp),
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Rounded.Warning,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.sidebar_safe_warning_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                )
                Text(
                    stringResource(R.string.sidebar_safe_warning_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun SidebarEdgePreviewCard(
    onRight: Boolean,
    bothEdges: Boolean,
    offsetPct: Int,
    thicknessDp: Int,
    heightDp: Int,
    grabPaddingDp: Int,
    opacity: Float,
    cornerStyle: SidebarCornerStyle,
    colorMode: SidebarColorMode,
    bubblePalette: BubblePalette,
    overSafeLimit: Boolean,
) {
    val frameBg = colorResource(R.color.ubk_bg)
    val frameStroke = colorResource(R.color.ubk_card_stroke)
    val safeColor = colorResource(R.color.ubk_status_running_accent)
    val warnColor = colorResource(R.color.ubk_icon_amber_fg)
    val accentColor = colorResource(R.color.ubk_accent_bright)
    val grayColor = Color(0xFF8B95A6)

    DockCard {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.sidebar_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (overSafeLimit) stringResource(R.string.sidebar_preview_over)
                    else stringResource(R.string.sidebar_preview_safe),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overSafeLimit) warnColor else safeColor,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${thicknessDp} dp × ${heightDp} dp · ${offsetPct}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Miniature phone screen showing exact handle proportion & centered 200 dp protection band
            Canvas(
                Modifier
                    .width(74.dp)
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(frameBg)
                    .border(1.dp, frameStroke, RoundedCornerShape(14.dp)),
            ) {
                val scale = size.height / 760f // reference ~760 dp phone height
                val handleH = (heightDp * scale).coerceIn(10f, size.height - 6f)
                val handleW = (thicknessDp * scale * 1.4f).coerceIn(3f, 16f)
                val grabW = (grabPaddingDp * scale * 1.2f).coerceIn(0f, 14f)
                val y = ((size.height - handleH) * (offsetPct / 100f)).coerceIn(0f, size.height - handleH)
                val safeH = (Prefs.SIDEBAR_SAFE_HEIGHT_DP * scale).coerceAtMost(size.height)
                val protectedH = handleH.coerceAtMost(safeH)
                val protectedY = y + (handleH - protectedH) / 2f

                val cornerR = if (cornerStyle == SidebarCornerStyle.PILL) handleW / 2f else 2.dp.toPx()

                fun drawEdge(right: Boolean) {
                    val gx = if (right) size.width - handleW - grabW else 0f
                    if (grabW > 0f) {
                        drawRect(
                            color = (if (overSafeLimit) warnColor else safeColor).copy(alpha = 0.14f),
                            topLeft = Offset(gx, y),
                            size = Size(handleW + grabW, handleH),
                        )
                    }
                    // Dashed lines showing centered 200 dp protected zone when handle exceeds limit
                    if (overSafeLimit) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                        val lineEnd = if (right) size.width - handleW - grabW - 4f else handleW + grabW + 4f
                        val edgeX = if (right) size.width else 0f
                        drawLine(warnColor, Offset(edgeX, protectedY), Offset(lineEnd, protectedY), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                        drawLine(warnColor, Offset(edgeX, protectedY + protectedH), Offset(lineEnd, protectedY + protectedH), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                    }
                    val x = if (right) size.width - handleW else 0f
                    when (colorMode) {
                        SidebarColorMode.ACCENT -> drawRoundRect(
                            color = accentColor.copy(alpha = opacity),
                            topLeft = Offset(x, y),
                            size = Size(handleW, handleH),
                            cornerRadius = CornerRadius(cornerR, cornerR),
                        )
                        SidebarColorMode.SUBTLE_GRAY -> drawRoundRect(
                            color = grayColor.copy(alpha = opacity),
                            topLeft = Offset(x, y),
                            size = Size(handleW, handleH),
                            cornerRadius = CornerRadius(cornerR, cornerR),
                        )
                        SidebarColorMode.BUBBLE_PALETTE -> drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(bubblePalette.top).copy(alpha = opacity),
                                    Color(bubblePalette.bottom).copy(alpha = opacity),
                                ),
                                startY = y,
                                endY = y + handleH,
                            ),
                            topLeft = Offset(x, y),
                            size = Size(handleW, handleH),
                            cornerRadius = CornerRadius(cornerR, cornerR),
                        )
                    }
                }

                drawEdge(onRight)
                if (bothEdges) drawEdge(!onRight)
            }
        }
    }
}

@Composable
private fun SidebarAppPickRow(app: AppEntry?, onChoose: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onChoose)
            .padding(start = RowTextIndent, end = 16.dp, top = 2.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (app != null) {
            AppIcon(app, 28.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            app?.label ?: stringResource(R.string.gesture_app_none),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        TextButton(onClick = onChoose) {
            Text(stringResource(if (app == null) R.string.choose else R.string.gesture_app_change))
        }
    }
}
