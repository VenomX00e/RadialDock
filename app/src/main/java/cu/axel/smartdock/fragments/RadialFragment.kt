package cu.axel.smartdock.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.yogeshpaliyal.halo.ui.HomeScreen
import cu.axel.smartdock.R

/** Hosts the Radial Compose settings UI inside the top-level Radial tab using Smart Dock's exact theme. */
class RadialFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setBackgroundColor(ContextCompat.getColor(context, R.color.ubk_bg))
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            RadialTheme { HomeScreen() }
        }
    }
}

/**
 * Matches Smart Dock's exact `ubk_*` palette (`res/values/colors.xml`) and text hierarchy
 * (`res/layout/ubk_preference_item.xml` & `ubk_preference_category.xml`) in every mode,
 * just like `bg_ubk_card.xml` and `bg_ubk_dialog.xml` do on the Dock tab.
 */
@Composable
fun RadialTheme(content: @Composable () -> Unit) {
    val bg = colorResource(R.color.ubk_bg)
    val surface = colorResource(R.color.ubk_surface)
    val elevated = colorResource(R.color.ubk_surface_elevated)
    val stroke = colorResource(R.color.ubk_card_stroke)
    val onSurface = colorResource(R.color.md_theme_dark_onSurface)
    val summary = colorResource(R.color.ubk_chevron)
    val accent = colorResource(R.color.ubk_accent_bright)

    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = bg,
        primaryContainer = colorResource(R.color.ubk_icon_blue_bg),
        onPrimaryContainer = colorResource(R.color.ubk_icon_blue_fg),
        secondary = colorResource(R.color.ubk_accent),
        onSecondary = bg,
        secondaryContainer = elevated,
        onSecondaryContainer = colorResource(R.color.ubk_icon_gray_fg),
        tertiary = colorResource(R.color.ubk_status_running_accent),
        onTertiary = bg,
        tertiaryContainer = colorResource(R.color.ubk_status_running_bg),
        onTertiaryContainer = colorResource(R.color.ubk_status_running_title),
        error = colorResource(R.color.ubk_status_stopped_accent),
        onError = bg,
        errorContainer = colorResource(R.color.ubk_status_stopped_bg),
        onErrorContainer = colorResource(R.color.ubk_status_stopped_title),
        background = bg,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = elevated,
        onSurfaceVariant = summary,
        surfaceContainerLowest = bg,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = elevated,
        surfaceContainerHighest = elevated,
        outline = stroke,
        outlineVariant = stroke,
        inverseSurface = colorResource(R.color.md_theme_dark_inverseSurface),
        inverseOnSurface = colorResource(R.color.md_theme_dark_inverseOnSurface),
        inversePrimary = colorResource(R.color.md_theme_dark_inversePrimary),
    )

    val base = Typography()
    val typography = base.copy(
        titleMedium = base.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = onSurface),
        titleSmall = base.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal, color = onSurface),
        bodySmall = base.bodySmall.copy(fontSize = 12.5.sp, color = summary),
        labelLarge = base.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    )

    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
