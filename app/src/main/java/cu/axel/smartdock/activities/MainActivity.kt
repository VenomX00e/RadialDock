package cu.axel.smartdock.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.WindowInsetsControllerCompat
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.yogeshpaliyal.halo.data.AppThemeMode
import com.yogeshpaliyal.halo.data.Prefs
import com.yogeshpaliyal.halo.overlay.SystemControls
import com.yogeshpaliyal.halo.ui.dock.DockRoute
import com.yogeshpaliyal.halo.ui.shell.AppThemeSheet
import com.yogeshpaliyal.halo.ui.shell.PermissionsActions
import com.yogeshpaliyal.halo.ui.shell.PermissionsSheet
import com.yogeshpaliyal.halo.ui.shell.PermissionsState
import com.yogeshpaliyal.halo.ui.shell.ShellBottomBar
import com.yogeshpaliyal.halo.ui.shell.ShellNavRail
import com.yogeshpaliyal.halo.ui.shell.ShellTopBar
import cu.axel.smartdock.R
import cu.axel.smartdock.dialogs.DockLayoutDialog
import cu.axel.smartdock.dialogs.DonateDialog
import cu.axel.smartdock.dialogs.NotificationPermissionDialog
import cu.axel.smartdock.fragments.DockShellHost
import cu.axel.smartdock.fragments.DockTabFragment
import cu.axel.smartdock.fragments.RadialFragment
import cu.axel.smartdock.fragments.RadialTheme
import cu.axel.smartdock.services.NotificationService
import cu.axel.smartdock.utils.DeviceUtils
import rikka.shizuku.Shizuku
import kotlin.reflect.KFunction0

class MainActivity : AppCompatActivity(), PreferenceFragmentCompat.OnPreferenceStartFragmentCallback, DockShellHost {
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var shellRoot: FrameLayout
    private lateinit var dockHeroBanner: ComposeView

    private val dockEnabledState = mutableStateOf(true)
    private val serviceActiveState = mutableStateOf(true)
    private val dockReadyState = mutableStateOf(false)
    private val selectedTabState = mutableIntStateOf(TAB_DOCK)
    private val dockBackStackState = mutableStateOf(listOf(DockRoute.MAIN))
    private val isRootState = mutableStateOf(true)
    private val topBarTitleState = mutableStateOf("")
    private val showPermissionsSheetState = mutableStateOf(false)
    private val showThemeSheetState = mutableStateOf(false)
    private val appThemeModeState = mutableStateOf(AppThemeMode.DARK)
    private val appDynamicColorState = mutableStateOf(true)

    override val dockBackStack: List<DockRoute> get() = dockBackStackState.value
    override val dockEnabled: Boolean get() = dockEnabledState.value
    override val serviceActive: Boolean get() = serviceActiveState.value
    override val dockReady: Boolean get() = dockReadyState.value

    override fun onToggleDock(enabled: Boolean) {
        if (!dockReadyState.value) {
            showPermissionsDialog()
        } else {
            if (enabled && !Prefs.serviceActive(this)) {
                Prefs.setServiceActive(this, true)
            }
            Prefs.setDockEnabled(this, enabled)
            updateStatusCard()
        }
    }

    override fun onOpenPermissions() {
        showPermissionsDialog()
    }

    override fun onDockNavigate(route: DockRoute) {
        if (dockBackStackState.value.lastOrNull() != route) {
            dockBackStackState.value = dockBackStackState.value + route
            updateChrome()
        }
    }

    override fun onDockBack() {
        val stack = dockBackStackState.value
        if (stack.size > 1) {
            dockBackStackState.value = stack.dropLast(1)
            updateChrome()
        }
    }
    private val permissionsState = mutableStateOf(
        PermissionsState(
            overlay = false,
            accessibility = false,
            recentApps = false,
            notifications = false,
            storage = false,
            settingsOverlays = false,
            writeSecure = false,
            shizuku = false,
            writeSystemSettings = false,
        ),
    )

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == Prefs.KEY_DOCK_ENABLED || key == Prefs.KEY_SERVICE_ACTIVE) {
            runOnUiThread { updateStatusCard() }
        }
    }

    private val selectedTab: Int
        get() = selectedTabState.intValue

    private val permissionsActions = object : PermissionsActions {
        override fun onOverlay() {
            showPermissionInfoDialog(
                R.string.display_over_other_apps, R.string.display_over_other_apps_desc,
                ::grantOverlayPermissions, permissionsState.value.overlay,
            )
        }

        override fun onAccessibility() = showAccessibilityDialog()

        override fun onRecentApps() {
            showPermissionInfoDialog(
                R.string.recent_apps, R.string.recent_apps_desc,
                ::requestRecentAppsPermission, permissionsState.value.recentApps,
            )
        }

        override fun onNotifications() {
            NotificationPermissionDialog(this@MainActivity)
        }

        override fun onStorage() {
            showPermissionInfoDialog(
                R.string.storage, R.string.storage_desc,
                ::requestStoragePermissions, permissionsState.value.storage,
            )
        }

        override fun onSettingsOverlays() {
            showPermissionInfoDialog(
                R.string.overlays_in_settings, R.string.overlays_in_settings_desc,
                null, true,
            )
        }

        override fun onWriteSecure() {
            showPermissionInfoDialog(
                R.string.write_secure, R.string.write_secure_desc,
                null, true,
            )
        }

        override fun onShizuku() {
            showPermissionInfoDialog(
                R.string.shizuku_permission, R.string.shizuku_permission_desc,
                ::requestShizukuPermission, permissionsState.value.shizuku,
            )
        }

        override fun onWriteSystemSettings() {
            showPermissionInfoDialog(
                R.string.modify_system_settings, R.string.modify_system_settings_desc,
                ::requestWriteSettingsPermission, permissionsState.value.writeSystemSettings,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_settings)
        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
        sharedPreferences.registerOnSharedPreferenceChangeListener(prefListener)

        appThemeModeState.value = Prefs.appThemeMode(this)
        appDynamicColorState.value = Prefs.appDynamicColor(this)
        topBarTitleState.value = getString(R.string.app_name)

        shellRoot = findViewById(R.id.shell_root)
        dockHeroBanner = findViewById(R.id.dock_hero_banner)

        dockHeroBanner.visibility = View.GONE
        selectedTabState.intValue = savedInstanceState?.getInt(STATE_TAB)
            ?: intent?.getIntExtra(EXTRA_OPEN_TAB, TAB_DOCK)
            ?: TAB_DOCK
        savedInstanceState?.getStringArrayList(STATE_DOCK_STACK)
            ?.mapNotNull { name -> runCatching { DockRoute.valueOf(name) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { dockBackStackState.value = it }

        bindShellChrome()

        var launchCount = sharedPreferences.getInt("launch_count", 0)
        if (launchCount != -1 && launchCount < 5)
            sharedPreferences.edit { putInt("launch_count", ++launchCount) }
        if (launchCount == 5) {
            DonateDialog(this)
        }
        if (savedInstanceState == null) {
            showRootTab(selectedTab)
        } else {
            updateChrome()
        }

        supportFragmentManager.registerFragmentLifecycleCallbacks(
            object : androidx.fragment.app.FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentViewCreated(
                    fm: androidx.fragment.app.FragmentManager,
                    f: androidx.fragment.app.Fragment,
                    v: View,
                    savedInstanceState: Bundle?,
                ) {
                    if (f is PreferenceFragmentCompat) {
                        f.setDivider(null)
                        f.setDividerHeight(0)
                        f.listView?.apply {
                            clipToPadding = false
                            val topPx = (6 * resources.displayMetrics.density).toInt()
                            val bottomPx = (24 * resources.displayMetrics.density).toInt()
                            setPadding(0, topPx, 0, bottomPx)
                            overScrollMode = View.OVER_SCROLL_NEVER
                        }
                    }
                }
            },
            false,
        )
        supportFragmentManager.addOnBackStackChangedListener {
            updateChrome()
        }

        updateStatusCard()
        updatePermissionsStatus()

        if (!DeviceUtils.hasStoragePermission(this)) {
            DeviceUtils.requestStoragePermissions(this)
        }
        if (!DeviceUtils.canDrawOverOtherApps(this) || !DeviceUtils.isAccessibilityServiceEnabled(this)) {
            showPermissionsDialog()
        }
        if (sharedPreferences.getInt("dock_layout", -1) == -1) {
            DockLayoutDialog(this)
        }

        Shizuku.addBinderReceivedListener {
            if (Shizuku.pingBinder()) {
                Log.e(packageName, "ready")
            }
        }
        Shizuku.addBinderDeadListener {
            Log.e(packageName, "dead")
        }
    }

    private fun bindShellChrome() {
        val hasNavRail = findViewById<ComposeView?>(R.id.shell_nav_rail) != null

        findViewById<ComposeView>(R.id.shell_top_bar).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                RadialTheme {
                    val bgColor = MaterialTheme.colorScheme.background
                    val isLight = bgColor.luminance() > 0.5f
                    SideEffect {
                        shellRoot.setBackgroundColor(bgColor.toArgb())
                        @Suppress("DEPRECATION")
                        window.statusBarColor = bgColor.toArgb()
                        @Suppress("DEPRECATION")
                        window.navigationBarColor = bgColor.toArgb()
                        val controller = WindowInsetsControllerCompat(window, window.decorView)
                        controller.isAppearanceLightStatusBars = isLight
                        controller.isAppearanceLightNavigationBars = isLight
                    }
                    ShellTopBar(
                        title = topBarTitleState.value,
                        showBack = !isRootState.value,
                        missingRequiredPermission = !permissionsState.value.allRequiredGranted,
                        showActions = !hasNavRail || !isRootState.value,
                        onBack = { onSupportNavigateUp() },
                        onOpenTheme = { showThemeSheetState.value = true },
                        onOpenPermissions = { showPermissionsDialog() },
                    )
                }
            }
        }

        findViewById<ComposeView?>(R.id.shell_bottom_bar)?.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                RadialTheme {
                    ShellBottomBar(
                        selectedTab = selectedTabState.intValue,
                        onSelectTab = { switchTab(it) },
                    )
                }
            }
        }

        findViewById<ComposeView?>(R.id.shell_nav_rail)?.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                RadialTheme {
                    ShellNavRail(
                        selectedTab = selectedTabState.intValue,
                        missingRequiredPermission = !permissionsState.value.allRequiredGranted,
                        onSelectTab = { switchTab(it) },
                        onOpenTheme = { showThemeSheetState.value = true },
                        onOpenPermissions = { showPermissionsDialog() },
                    )
                }
            }
        }

        dockHeroBanner.visibility = View.GONE

        findViewById<ComposeView>(R.id.shell_sheets).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                RadialTheme {
                    if (showPermissionsSheetState.value) {
                        PermissionsSheet(
                            state = permissionsState.value,
                            actions = permissionsActions,
                            onDismiss = { showPermissionsSheetState.value = false },
                        )
                    }
                    if (showThemeSheetState.value) {
                        AppThemeSheet(
                            themeMode = appThemeModeState.value,
                            dynamicColor = appDynamicColorState.value,
                            onThemeMode = { mode ->
                                appThemeModeState.value = mode
                                Prefs.setAppThemeMode(this@MainActivity, mode)
                            },
                            onDynamicColor = { on ->
                                appDynamicColorState.value = on
                                Prefs.setAppDynamicColor(this@MainActivity, on)
                            },
                            onDismiss = { showThemeSheetState.value = false },
                        )
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_TAB, selectedTab)
        outState.putStringArrayList(
            STATE_DOCK_STACK,
            ArrayList(dockBackStackState.value.map { it.name }),
        )
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val tab = intent.getIntExtra(EXTRA_OPEN_TAB, -1)
        if (tab == TAB_DOCK || tab == TAB_RADIAL) {
            switchTab(tab)
        }
    }

    private fun switchTab(tab: Int) {
        if (tab == selectedTab && supportFragmentManager.backStackEntryCount == 0) {
            if (tab == TAB_DOCK && dockBackStackState.value.size > 1) {
                dockBackStackState.value = listOf(DockRoute.MAIN)
                updateChrome()
            }
            return
        }
        val forward = tab > selectedTab
        selectedTabState.intValue = tab
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack(
                null,
                androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE,
            )
        }
        if (tab == TAB_DOCK) {
            dockBackStackState.value = listOf(DockRoute.MAIN)
        }
        showRootTab(tab, animate = true, forward = forward)
    }

    private fun showRootTab(tab: Int, animate: Boolean = false, forward: Boolean = true) {
        val fragment = if (tab == TAB_RADIAL) RadialFragment() else DockTabFragment()
        val tx = supportFragmentManager.beginTransaction()
        if (animate) {
            if (forward) {
                tx.setCustomAnimations(R.anim.enter_from_right, R.anim.exit_to_left)
            } else {
                tx.setCustomAnimations(R.anim.enter_from_left, R.anim.exit_to_right)
            }
        }
        tx.replace(R.id.settings_container, fragment).commit()
        updateChrome()
    }

    private fun updateChrome() {
        val inFragmentBackStack = supportFragmentManager.backStackEntryCount > 0
        val dockRoute = dockBackStackState.value.lastOrNull() ?: DockRoute.MAIN
        val inDockSubscreen = selectedTab == TAB_DOCK && dockBackStackState.value.size > 1
        val isRoot = !inFragmentBackStack && !inDockSubscreen
        isRootState.value = isRoot
        dockHeroBanner.visibility = View.GONE
        if (!inFragmentBackStack) {
            topBarTitleState.value = if (inDockSubscreen) {
                getString(dockRoute.titleRes)
            } else {
                getString(R.string.app_name)
            }
        }
    }

    override fun onPreferenceStartFragment(
        caller: PreferenceFragmentCompat,
        pref: Preference,
    ): Boolean {
        val fragmentName = pref.fragment ?: return false
        val fragment = supportFragmentManager.fragmentFactory.instantiate(classLoader, fragmentName)
        fragment.arguments = pref.extras
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.enter_from_right,
                R.anim.exit_to_left,
                R.anim.enter_from_left,
                R.anim.exit_to_right,
            )
            .replace(R.id.settings_container, fragment)
            .addToBackStack(null)
            .commit()
        topBarTitleState.value = pref.title?.toString() ?: getString(R.string.app_name)
        return true
    }

    override fun onSupportNavigateUp(): Boolean {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
            return true
        }
        if (selectedTab == TAB_DOCK && dockBackStackState.value.size > 1) {
            onDockBack()
            return true
        }
        return super.onSupportNavigateUp()
    }

    private fun updateStatusCard() {
        dockReadyState.value = DeviceUtils.canDrawOverOtherApps(this) &&
            DeviceUtils.isAccessibilityServiceEnabled(this)
        dockEnabledState.value = Prefs.dockEnabled(this)
        serviceActiveState.value = Prefs.serviceActive(this)
    }

    override fun onResume() {
        super.onResume()
        updateStatusCard()
        updatePermissionsStatus()
    }

    override fun onDestroy() {
        if (::sharedPreferences.isInitialized) {
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(prefListener)
        }
        super.onDestroy()
    }

    private fun showPermissionsDialog() {
        updatePermissionsStatus()
        showPermissionsSheetState.value = true
    }

    private fun grantOverlayPermissions() {
        DeviceUtils.grantOverlayPermissions(this)
    }

    private fun requestStoragePermissions() {
        DeviceUtils.requestStoragePermissions(this)
    }

    private fun requestRecentAppsPermission() {
        startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    private fun requestWriteSettingsPermission() {
        startActivity(SystemControls.writeSettingsIntent(this))
    }

    private fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, R.string.shizuku_is_not_running, Toast.LENGTH_LONG).show()
            return
        }
        Shizuku.requestPermission(43534)
    }

    private fun updatePermissionsStatus() {
        permissionsState.value = PermissionsState(
            overlay = DeviceUtils.canDrawOverOtherApps(this),
            accessibility = DeviceUtils.isAccessibilityServiceEnabled(this),
            recentApps = DeviceUtils.hasRecentAppsPermission(this),
            notifications = DeviceUtils.isServiceRunning(this, NotificationService::class.java) ||
                DeviceUtils.hasNotificationAccess(this),
            storage = DeviceUtils.hasStoragePermission(this),
            settingsOverlays = DeviceUtils.getSettingsOverlaysAllowed(this),
            writeSecure = DeviceUtils.hasWriteSettingsPermission(this),
            shizuku = DeviceUtils.hasShizukuPermission(),
            writeSystemSettings = SystemControls.canWriteBrightness(this),
        )
    }

    private fun showPermissionInfoDialog(
        permission: Int,
        description: Int,
        grantMethod: KFunction0<Unit>?,
        granted: Boolean,
    ) {
        val dialogBuilder = MaterialAlertDialogBuilder(this)
        dialogBuilder.setTitle(permission)
        dialogBuilder.setMessage(description)
        if (!granted && grantMethod != null) {
            dialogBuilder.setPositiveButton(R.string.grant) { _, _ -> grantMethod.invoke() }
        } else {
            dialogBuilder.setPositiveButton(R.string.ok, null)
        }
        dialogBuilder.show()
    }

    private fun showAccessibilityDialog() {
        val dialogBuilder = MaterialAlertDialogBuilder(this)
        dialogBuilder.setTitle(R.string.accessibility_service)
        dialogBuilder.setMessage(R.string.accessibility_service_desc)
        if (DeviceUtils.hasWriteSettingsPermission(this)) {
            dialogBuilder.setPositiveButton(R.string.enable) { _, _ ->
                DeviceUtils.enableService(this)
                Handler(mainLooper).postDelayed({ updatePermissionsStatus() }, 500)
            }
            dialogBuilder.setNegativeButton(R.string.disable) { _, _ ->
                DeviceUtils.disableService(this)
                Handler(mainLooper).postDelayed({ updatePermissionsStatus() }, 500)
            }
        } else {
            dialogBuilder.setPositiveButton(R.string.manage) { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                Toast.makeText(this, R.string.enable_access_help, Toast.LENGTH_LONG).show()
            }
        }
        dialogBuilder.setNeutralButton(R.string.help) { _, _ ->
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    "https://github.com/axel358/smartdock#grant-restricted-permissions".toUri(),
                ),
            )
        }
        dialogBuilder.show()
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
        const val TAB_DOCK = 0
        const val TAB_RADIAL = 1
        private const val STATE_TAB = "selected_tab"
        private const val STATE_DOCK_STACK = "dock_back_stack"
    }
}
