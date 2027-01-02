package cu.axel.smartdock.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.content.SharedPreferences
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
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
            RadialTheme {
                val bg = MaterialTheme.colorScheme.background.toArgb()
                SideEffect { this@apply.setBackgroundColor(bg) }
                HomeScreen()
            }
        }
    }
}

/**
 * Delegates to [RadialDockTheme] (Material 3 Expressive with Dynamic Color on Android 12+
 * and curated fallback schemes), reacting live to theme changes from [com.yogeshpaliyal.halo.ui.shell.AppThemeSheet].
 */
@Composable
fun RadialTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    var themeMode by remember(context) { mutableStateOf(Prefs.appThemeMode(context)) }
    var dynamicColor by remember(context) { mutableStateOf(Prefs.appDynamicColor(context)) }

    DisposableEffect(sp) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                Prefs.KEY_APP_THEME_MODE -> themeMode = Prefs.appThemeMode(context)
                Prefs.KEY_APP_DYNAMIC_COLOR -> dynamicColor = Prefs.appDynamicColor(context)
            }
        }
        sp.registerOnSharedPreferenceChangeListener(listener)
        onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    RadialDockTheme(
        themeMode = themeMode,
        dynamicColor = dynamicColor,
        content = content,
    )
}
