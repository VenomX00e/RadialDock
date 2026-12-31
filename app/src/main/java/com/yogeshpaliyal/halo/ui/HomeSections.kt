package com.yogeshpaliyal.halo.ui

import androidx.compose.foundation.background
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yogeshpaliyal.halo.overlay.BubbleCharacter
import com.yogeshpaliyal.halo.overlay.BubblePalette
import cu.axel.smartdock.R

/** Pages behind the settings list on the Radial tab. */
enum class Page { HOME, APPEARANCE }

/** Styled as a standard Smart Dock bordered card so it matches every other row in the app. */
@Composable
fun StyleTeaserCard(
    character: BubbleCharacter,
    palette: BubblePalette,
    accessory: com.yogeshpaliyal.halo.overlay.Accessory,
    onCustomise: () -> Unit,
) {
    DockCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onCustomise)) {
        Row(
            Modifier.padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorResource(R.color.ubk_surface_elevated)),
                contentAlignment = Alignment.Center,
            ) {
                BubblePreview(character, palette, Modifier.size(48.dp), live = true, accessory = accessory)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.style_card_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.style_card_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onCustomise,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorResource(R.color.ubk_icon_purple_bg),
                        contentColor = colorResource(R.color.ubk_icon_purple_fg),
                    ),
                ) { Text(stringResource(R.string.customise)) }
            }
        }
    }
}

/** Uppercase section header matching Smart Dock's `res/layout/ubk_preference_category.xml`. */
@Composable
fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.06.em,
            color = colorResource(R.color.ubk_accent_bright),
            modifier = Modifier.padding(start = 6.dp, top = 10.dp),
        )
        content()
    }
}
