package cu.axel.smartdock.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.fragment.app.Fragment
import com.yogeshpaliyal.halo.ui.HomeScreen
import cu.axel.smartdock.R

/** Hosts the Radial (Halo) Compose settings UI inside the top-level Radial tab. */
class RadialFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            RadialTheme { HomeScreen() }
        }
    }
}

/**
 * Uses Smart Dock's exact UbikiTouch-inspired dark palette (and matching light palette)
 * instead of Material You dynamic colors so the Dock and Radial tabs look unified.
 */
@Composable
fun RadialTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) {
        val bg = colorResource(R.color.ubk_bg)
        val surface = colorResource(R.color.ubk_surface)
        val elevated = colorResource(R.color.ubk_surface_elevated)
        darkColorScheme(
            primary = colorResource(R.color.ubk_accent_bright),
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
            onBackground = colorResource(R.color.md_theme_dark_onBackground),
            surface = surface,
            onSurface = colorResource(R.color.md_theme_dark_onSurface),
            surfaceVariant = elevated,
            onSurfaceVariant = colorResource(R.color.ubk_chevron),
            surfaceContainerLowest = bg,
            surfaceContainerLow = surface,
            surfaceContainer = surface,
            surfaceContainerHigh = elevated,
            surfaceContainerHighest = elevated,
            outline = colorResource(R.color.ubk_card_stroke),
            outlineVariant = colorResource(R.color.ubk_card_stroke),
            inverseSurface = colorResource(R.color.md_theme_dark_inverseSurface),
            inverseOnSurface = colorResource(R.color.md_theme_dark_inverseOnSurface),
            inversePrimary = colorResource(R.color.md_theme_dark_inversePrimary),
        )
    } else {
        lightColorScheme(
            primary = colorResource(R.color.md_theme_light_primary),
            onPrimary = colorResource(R.color.md_theme_light_onPrimary),
            primaryContainer = colorResource(R.color.md_theme_light_primaryContainer),
            onPrimaryContainer = colorResource(R.color.md_theme_light_onPrimaryContainer),
            secondary = colorResource(R.color.md_theme_light_secondary),
            onSecondary = colorResource(R.color.md_theme_light_onSecondary),
            secondaryContainer = colorResource(R.color.md_theme_light_secondaryContainer),
            onSecondaryContainer = colorResource(R.color.md_theme_light_onSecondaryContainer),
            tertiary = colorResource(R.color.md_theme_light_tertiary),
            onTertiary = colorResource(R.color.md_theme_light_onTertiary),
            tertiaryContainer = colorResource(R.color.md_theme_light_tertiaryContainer),
            onTertiaryContainer = colorResource(R.color.md_theme_light_onTertiaryContainer),
            error = colorResource(R.color.md_theme_light_error),
            onError = colorResource(R.color.md_theme_light_onError),
            errorContainer = colorResource(R.color.md_theme_light_errorContainer),
            onErrorContainer = colorResource(R.color.md_theme_light_onErrorContainer),
            background = colorResource(R.color.md_theme_light_background),
            onBackground = colorResource(R.color.md_theme_light_onBackground),
            surface = colorResource(R.color.md_theme_light_surface),
            onSurface = colorResource(R.color.md_theme_light_onSurface),
            surfaceVariant = colorResource(R.color.md_theme_light_surfaceVariant),
            onSurfaceVariant = colorResource(R.color.md_theme_light_onSurfaceVariant),
            outline = colorResource(R.color.md_theme_light_outline),
            outlineVariant = colorResource(R.color.md_theme_light_outlineVariant),
            inverseSurface = colorResource(R.color.md_theme_light_inverseSurface),
            inverseOnSurface = colorResource(R.color.md_theme_light_inverseOnSurface),
            inversePrimary = colorResource(R.color.md_theme_light_inversePrimary),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
