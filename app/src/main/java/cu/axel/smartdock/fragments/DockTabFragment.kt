package cu.axel.smartdock.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.yogeshpaliyal.halo.ui.dock.DockRoute
import com.yogeshpaliyal.halo.ui.dock.DockTabHost
import cu.axel.smartdock.R

/** Bridge letting [DockTabFragment] share live Dock hero status and navigation state with its host Activity. */
interface DockShellHost {
    val dockBackStack: List<DockRoute>
    val dockEnabled: Boolean
    val serviceActive: Boolean
    val dockReady: Boolean
    fun onToggleDock(enabled: Boolean)
    fun onOpenPermissions()
    fun onDockNavigate(route: DockRoute)
    fun onDockBack()
}

/** Hosts the migrated Material 3 Expressive Compose Dock settings UI inside the Dock tab. */
class DockTabFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setBackgroundColor(ContextCompat.getColor(context, R.color.ubk_bg))
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            val host = activity as? DockShellHost ?: return@setContent
            RadialTheme {
                val bg = MaterialTheme.colorScheme.background.toArgb()
                SideEffect { this@apply.setBackgroundColor(bg) }
                DockTabHost(
                    backStack = host.dockBackStack,
                    dockEnabled = host.dockEnabled,
                    serviceActive = host.serviceActive,
                    ready = host.dockReady,
                    onToggleDock = { host.onToggleDock(it) },
                    onOpenPermissions = { host.onOpenPermissions() },
                    onNavigate = { host.onDockNavigate(it) },
                    onBack = { host.onDockBack() },
                )
            }
        }
    }
}
