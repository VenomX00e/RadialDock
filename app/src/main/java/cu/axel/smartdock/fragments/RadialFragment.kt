package cu.axel.smartdock.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.yogeshpaliyal.halo.data.Prefs
import com.yogeshpaliyal.halo.ui.HomeScreen
import com.yogeshpaliyal.halo.ui.theme.RadialDockTheme
import cu.axel.smartdock.R

/** Hosts the Radial Compose settings UI inside the top-level Radial tab using the shared M3 Expressive theme. */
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
 * Delegates to [RadialDockTheme] (Material 3 Expressive with Dynamic Color on Android 12+
 * and curated fallback schemes). Defaults to dark mode until Phase 2 converts the outer
 * MainActivity shell to Compose and exposes the System / Light / Dark switcher.
 */
@Composable
fun RadialTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    RadialDockTheme(
        themeMode = Prefs.appThemeMode(context),
        dynamicColor = Prefs.appDynamicColor(context),
        content = content,
    )
}
