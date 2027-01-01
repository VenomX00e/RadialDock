package cu.axel.smartdock.activities

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.provider.Settings
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.widget.ViewSwitcher
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.widget.ImageViewCompat
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.yogeshpaliyal.halo.data.Prefs
import com.yogeshpaliyal.halo.ui.DockHeroCard
import cu.axel.smartdock.R
import cu.axel.smartdock.dialogs.DockLayoutDialog
import cu.axel.smartdock.dialogs.DonateDialog
import cu.axel.smartdock.dialogs.NotificationPermissionDialog
import cu.axel.smartdock.fragments.PreferencesFragment
import com.yogeshpaliyal.halo.overlay.SystemControls
import cu.axel.smartdock.fragments.RadialTheme
import cu.axel.smartdock.services.NotificationService
import cu.axel.smartdock.utils.ColorUtils
import cu.axel.smartdock.utils.DeviceUtils
import rikka.shizuku.Shizuku
import kotlin.reflect.KFunction0


class MainActivity : AppCompatActivity(), PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var permissionsDialog: AlertDialog
    private lateinit var overlayBtn: MaterialButton
    private lateinit var storageBtn: MaterialButton
    private lateinit var notificationsBtn: MaterialButton
    private lateinit var accessibilityBtn: MaterialButton
    private lateinit var settingsOverlays: MaterialButton
    private lateinit var recentAppsBtn: MaterialButton
    private lateinit var secureBtn: MaterialButton
    private lateinit var shizukuBtn: MaterialButton
    private lateinit var writeSettingsBtn: MaterialButton
    private lateinit var dockHeroBanner: ComposeView
    private val dockEnabledState = mutableStateOf(true)
    private val serviceActiveState = mutableStateOf(true)
    private val dockReadyState = mutableStateOf(false)
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == Prefs.KEY_DOCK_ENABLED || key == Prefs.KEY_SERVICE_ACTIVE) {
            runOnUiThread { updateStatusCard() }
        }
    }
    private lateinit var topTabs: android.widget.FrameLayout
    private lateinit var tabIndicator: View
    private lateinit var tabBtnDock: LinearLayout
    private lateinit var tabBtnRadial: LinearLayout
    private lateinit var tabIconDock: ImageView
    private lateinit var tabIconRadial: ImageView
    private lateinit var tabLabelDock: TextView
    private lateinit var tabLabelRadial: TextView
    private var selectedTab = TAB_DOCK
    private var canDrawOverOtherApps = false
    private var hasStoragePermission = false
    private var settingsOverlaysAllowed = false
    private var hasShizukuPermission = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
        sharedPreferences.registerOnSharedPreferenceChangeListener(prefListener)
        topTabs = findViewById(R.id.top_tabs)
        tabIndicator = findViewById(R.id.tab_indicator)
        tabBtnDock = findViewById(R.id.tab_btn_dock)
        tabBtnRadial = findViewById(R.id.tab_btn_radial)
        tabIconDock = findViewById(R.id.tab_icon_dock)
        tabIconRadial = findViewById(R.id.tab_icon_radial)
        tabLabelDock = findViewById(R.id.tab_label_dock)
        tabLabelRadial = findViewById(R.id.tab_label_radial)
        dockHeroBanner = findViewById(R.id.dock_hero_banner)
        dockHeroBanner.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        dockHeroBanner.setContent {
            RadialTheme {
                DockHeroCard(
                    dockEnabled = dockEnabledState.value,
                    serviceActive = serviceActiveState.value,
                    ready = dockReadyState.value,
                    onToggleDock = { on ->
                        if (!dockReadyState.value) {
                            showPermissionsDialog()
                        } else {
                            if (on && !Prefs.serviceActive(this)) {
                                Prefs.setServiceActive(this, true)
                            }
                            Prefs.setDockEnabled(this, on)
                            updateStatusCard()
                        }
                    },
                    onOpenPermissions = { showPermissionsDialog() },
                )
            }
        }
        selectedTab = savedInstanceState?.getInt(STATE_TAB)
            ?: intent?.getIntExtra(EXTRA_OPEN_TAB, TAB_DOCK)
            ?: TAB_DOCK
        tabBtnDock.setOnClickListener { switchTab(TAB_DOCK) }
        tabBtnRadial.setOnClickListener { switchTab(TAB_RADIAL) }
        topTabs.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) {
                updateTabBar(animate = false)
            }
        }
        topTabs.post { updateTabBar(animate = false) }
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
                    savedInstanceState: Bundle?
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
            false
        )
        supportFragmentManager.addOnBackStackChangedListener {
            updateChrome()
        }
        updateStatusCard()
        if (!DeviceUtils.hasStoragePermission(this)) {
            DeviceUtils.requestStoragePermissions(this)
        }
        if (!DeviceUtils.canDrawOverOtherApps(this) || !DeviceUtils.isAccessibilityServiceEnabled(
                this
            )
        )
            showPermissionsDialog()
        if (sharedPreferences.getInt("dock_layout", -1) == -1)
            DockLayoutDialog(this)



        Shizuku.addBinderReceivedListener {
            if (Shizuku.pingBinder()) {
                Log.e(packageName, "ready")
            }
        }

        Shizuku.addBinderDeadListener {
            Log.e(packageName, "dead")
        }

    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_TAB, selectedTab)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val tab = intent.getIntExtra(EXTRA_OPEN_TAB, -1)
        if (tab == TAB_DOCK || tab == TAB_RADIAL) {
            switchTab(tab)
        }
    }

    private fun updateTabBar(animate: Boolean) {
        val innerWidth = topTabs.width - topTabs.paddingStart - topTabs.paddingEnd
        if (innerWidth > 0) {
            val halfWidth = innerWidth / 2
            val lp = tabIndicator.layoutParams
            if (lp.width != halfWidth) {
                lp.width = halfWidth
                tabIndicator.layoutParams = lp
            }
            val targetX = if (selectedTab == TAB_RADIAL) halfWidth.toFloat() else 0f
            tabIndicator.animate().cancel()
            if (animate) {
                tabIndicator.animate()
                    .translationX(targetX)
                    .setDuration(200L)
                    .setInterpolator(android.view.animation.DecelerateInterpolator())
                    .start()
            } else {
                tabIndicator.translationX = targetX
            }
        }
        val activeColor = ContextCompat.getColor(this, R.color.ubk_accent_bright)
        val inactiveColor = ContextCompat.getColor(this, R.color.ubk_chevron)
        val dockSelected = selectedTab == TAB_DOCK
        tabLabelDock.setTextColor(if (dockSelected) activeColor else inactiveColor)
        ImageViewCompat.setImageTintList(
            tabIconDock,
            ColorStateList.valueOf(if (dockSelected) activeColor else inactiveColor),
        )
        tabLabelRadial.setTextColor(if (!dockSelected) activeColor else inactiveColor)
        ImageViewCompat.setImageTintList(
            tabIconRadial,
            ColorStateList.valueOf(if (!dockSelected) activeColor else inactiveColor),
        )
    }

    private fun switchTab(tab: Int) {
        if (tab == selectedTab && supportFragmentManager.backStackEntryCount == 0) return
        val forward = tab > selectedTab
        selectedTab = tab
        updateTabBar(animate = true)
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack(
                null,
                androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE,
            )
        }
        showRootTab(tab, animate = true, forward = forward)
    }

    private fun showRootTab(tab: Int, animate: Boolean = false, forward: Boolean = true) {
        val fragment = if (tab == TAB_RADIAL) {
            cu.axel.smartdock.fragments.RadialFragment()
        } else {
            PreferencesFragment()
        }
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
        val isRoot = supportFragmentManager.backStackEntryCount == 0
        topTabs.visibility = if (isRoot) View.VISIBLE else View.GONE
        dockHeroBanner.visibility = if (isRoot && selectedTab == TAB_DOCK) View.VISIBLE else View.GONE
        supportActionBar?.setDisplayHomeAsUpEnabled(!isRoot)
        if (isRoot) supportActionBar?.title = getString(R.string.app_name)
    }

    override fun onPreferenceStartFragment(
        caller: PreferenceFragmentCompat,
        pref: Preference
    ): Boolean {
        val fragmentName = pref.fragment ?: return false
        val fragment = supportFragmentManager.fragmentFactory.instantiate(classLoader, fragmentName)
        fragment.arguments = pref.extras
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.enter_from_right,
                R.anim.exit_to_left,
                R.anim.enter_from_left,
                R.anim.exit_to_right
            )
            .replace(R.id.settings_container, fragment)
            .addToBackStack(null)
            .commit()
        supportActionBar?.title = pref.title
        return true
    }

    override fun onSupportNavigateUp(): Boolean {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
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
        if (::permissionsDialog.isInitialized && permissionsDialog.isShowing) {
            updatePermissionsStatus()
        }
    }

    override fun onDestroy() {
        if (::sharedPreferences.isInitialized) {
            sharedPreferences.unregisterOnSharedPreferenceChangeListener(prefListener)
        }
        super.onDestroy()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_grant_permissions -> showPermissionsDialog()
        }
        return super.onOptionsItemSelected(item)
    }

    private fun showPermissionsDialog() {
        val builder = MaterialAlertDialogBuilder(this)
        builder.setTitle(R.string.manage_permissions)
        val view = layoutInflater.inflate(R.layout.dialog_permissions, null)
        val viewSwitcher = view.findViewById<ViewSwitcher>(R.id.permissions_view_switcher)
        val requiredBtn = view.findViewById<Button>(R.id.show_required_button)
        val optionalBtn = view.findViewById<Button>(R.id.show_optional_button)
        overlayBtn = view.findViewById(R.id.btn_grant_overlay)
        storageBtn = view.findViewById(R.id.btn_grant_storage)
        notificationsBtn = view.findViewById(R.id.btn_grant_notifications)
        accessibilityBtn = view.findViewById(R.id.btn_manage_service)
        settingsOverlays = view.findViewById(R.id.btn_manage_settings_overlays)
        recentAppsBtn = view.findViewById(R.id.btn_manage_recent_apps)
        secureBtn = view.findViewById(R.id.btn_manage_secure)
        shizukuBtn = view.findViewById(R.id.btn_grant_shizuku)
        writeSettingsBtn = view.findViewById(R.id.btn_manage_write_settings)
        builder.setView(view)
        permissionsDialog = builder.create()
        overlayBtn.setOnClickListener {
            showPermissionInfoDialog(
                R.string.display_over_other_apps, R.string.display_over_other_apps_desc,
                ::grantOverlayPermissions, canDrawOverOtherApps
            )
        }
        storageBtn.setOnClickListener {
            showPermissionInfoDialog(
                R.string.storage, R.string.storage_desc,
                ::requestStoragePermissions, hasStoragePermission
            )
        }
        notificationsBtn.setOnClickListener { NotificationPermissionDialog(this) }
        accessibilityBtn.setOnClickListener { showAccessibilityDialog() }
        settingsOverlays.setOnClickListener {
            showPermissionInfoDialog(
                R.string.overlays_in_settings, R.string.overlays_in_settings_desc,
                null, true
            )
        }
        recentAppsBtn.setOnClickListener {
            showPermissionInfoDialog(
                R.string.recent_apps, R.string.recent_apps_desc,
                ::requestRecentAppsPermission,
                DeviceUtils.hasRecentAppsPermission(this)
            )
        }
        secureBtn.setOnClickListener {
            showPermissionInfoDialog(
                R.string.write_secure,
                R.string.write_secure_desc,
                null,
                true
            )
        }
        shizukuBtn.setOnClickListener {
            showPermissionInfoDialog(
                R.string.shizuku_permission,
                R.string.shizuku_permission_desc,
                ::requestShizukuPermission,
                hasShizukuPermission
            )
        }
        writeSettingsBtn.setOnClickListener {
            showPermissionInfoDialog(
                R.string.modify_system_settings,
                R.string.modify_system_settings_desc,
                ::requestWriteSettingsPermission,
                SystemControls.canWriteBrightness(this)
            )
        }
        requiredBtn.setOnClickListener { viewSwitcher.showPrevious() }
        optionalBtn.setOnClickListener { viewSwitcher.showNext() }
        updatePermissionsStatus()
        permissionsDialog.show()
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
        canDrawOverOtherApps = DeviceUtils.canDrawOverOtherApps(this)
        accessibilityBtn.isEnabled = canDrawOverOtherApps
        if (canDrawOverOtherApps) {
            overlayBtn.setIconResource(R.drawable.ic_granted)
            overlayBtn.iconTint = ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        }
        if (DeviceUtils.isAccessibilityServiceEnabled(this)) {
            accessibilityBtn.setIconResource(R.drawable.ic_settings)
            accessibilityBtn.iconTint =
                ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        } else {
            accessibilityBtn.setIconResource(R.drawable.ic_alert)
            accessibilityBtn.iconTint =
                ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[2])
        }
        if (DeviceUtils.hasRecentAppsPermission(this)) {
            recentAppsBtn.setIconResource(R.drawable.ic_granted)
            recentAppsBtn.iconTint =
                ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        }
        if (DeviceUtils.isServiceRunning(this, NotificationService::class.java) || DeviceUtils.hasNotificationAccess(this)) {
            notificationsBtn.setIconResource(R.drawable.ic_settings)
            notificationsBtn.iconTint =
                ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        }
        hasStoragePermission = DeviceUtils.hasStoragePermission(this)
        if (hasStoragePermission) {
            storageBtn.setIconResource(R.drawable.ic_granted)
            storageBtn.iconTint = ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        }
        settingsOverlaysAllowed = DeviceUtils.getSettingsOverlaysAllowed(this)
        if (settingsOverlaysAllowed) {
            settingsOverlays.setIconResource(R.drawable.ic_granted)
            settingsOverlays.iconTint =
                ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        }
        val hasWriteSettingsPermission = DeviceUtils.hasWriteSettingsPermission(this)
        if (hasWriteSettingsPermission) {
            secureBtn.setIconResource(R.drawable.ic_granted)
            secureBtn.iconTint = ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        }
        hasShizukuPermission = DeviceUtils.hasShizukuPermission()
        if (hasShizukuPermission) {
            shizukuBtn.setIconResource(R.drawable.ic_granted)
            shizukuBtn.iconTint = ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        }
        if (SystemControls.canWriteBrightness(this)) {
            writeSettingsBtn.setIconResource(R.drawable.ic_granted)
            writeSettingsBtn.iconTint = ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[0])
        } else {
            writeSettingsBtn.setIconResource(R.drawable.ic_alert)
            writeSettingsBtn.iconTint = ColorStateList.valueOf(ColorUtils.getThemeColors(this, false)[2])
        }
    }

    private fun showPermissionInfoDialog(
        permission: Int,
        description: Int,
        grantMethod: KFunction0<Unit>?,
        granted: Boolean
    ) {
        val dialogBuilder = MaterialAlertDialogBuilder(this)
        dialogBuilder.setTitle(permission)
        dialogBuilder.setMessage(description)
        if (!granted)
            dialogBuilder.setPositiveButton(R.string.grant) { _, _ -> grantMethod!!.invoke() }
        else dialogBuilder.setPositiveButton(R.string.ok, null)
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
                    "https://github.com/axel358/smartdock#grant-restricted-permissions".toUri()
                )
            )
        }
        dialogBuilder.show()
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
        const val TAB_DOCK = 0
        const val TAB_RADIAL = 1
        private const val STATE_TAB = "selected_tab"
    }
}
