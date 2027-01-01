package cu.axel.smartdock.fragments

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.inputmethod.EditorInfo
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.edit
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.LabelFormatter
import com.yogeshpaliyal.halo.overlay.RadialHost
import cu.axel.smartdock.R
import cu.axel.smartdock.preferences.SliderPreference
import cu.axel.smartdock.services.DockService
import cu.axel.smartdock.utils.BackupManager
import cu.axel.smartdock.utils.DeviceUtils
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

class AdvancedPreferences : PreferenceFragmentCompat() {
    private var rootAvailable = false
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private var pendingBackupSections = BackupManager.BackupSections()

    private val createBackupLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            if (uri != null) runBackup(uri, pendingBackupSections)
        }

    private val openRestoreLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) inspectAndPromptRestore(uri)
        }

    override fun onDestroy() {
        ioExecutor.shutdown()
        super.onDestroy()
    }

    override fun onCreatePreferences(arg0: Bundle?, arg1: String?) {
        setPreferencesFromResource(R.xml.preferences_advanced, arg1)
        var hasWriteSettingsPermission = DeviceUtils.hasWriteSettingsPermission(requireContext())

        findPreference<Preference>("soft_reboot")!!.setOnPreferenceClickListener {
            DeviceUtils.softReboot()
            false
        }

        findPreference<Preference>("share_display_info")!!.setOnPreferenceClickListener {
            val displayInfo = StringBuilder()
            DeviceUtils.getDisplays(requireContext()).forEach { displayInfo.appendLine(it) }
            startActivity(
                Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, displayInfo.toString())
                    .setType("text/plain")
            )
            false
        }

        val result = DeviceUtils.runAsRoot("cat /system/build.prop")
        rootAvailable = result != "error"

        findPreference<Preference>("root_category")!!.isEnabled = rootAvailable
        if (rootAvailable && !hasWriteSettingsPermission) {
            DeviceUtils.grantPermission(
                Manifest.permission.WRITE_SECURE_SETTINGS,
                requireContext().packageName
            )
            hasWriteSettingsPermission = DeviceUtils.hasWriteSettingsPermission(requireContext())
        }

        if (hasWriteSettingsPermission) {
            findPreference<Preference>("secure_category")!!.isEnabled = true
            findPreference<Preference>("custom_display_size")!!.setOnPreferenceClickListener {
                showDisplaySizeDialog(requireContext())
                true
            }
            findPreference<Preference>("status_icon_blacklist")!!.setOnPreferenceClickListener {
                showIBDialog(requireContext())
                false
            }
            val disableHeadsUp = findPreference<SwitchPreferenceCompat>("disable_heads_up")!!
            disableHeadsUp.isChecked = DeviceUtils.getGlobalSetting(
                requireContext(),
                DeviceUtils.HEADS_UP_ENABLED,
                1
            ) == 0
            disableHeadsUp.setOnPreferenceChangeListener { _, isChecked ->
                DeviceUtils.putGlobalSetting(
                    requireContext(),
                    DeviceUtils.HEADS_UP_ENABLED,
                    if (isChecked as Boolean) 0 else 1
                )
            }
        }

        findPreference<Preference>("backup_preferences")!!.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                showBackupSectionsDialog()
                false
            }
        findPreference<Preference>("restore_preferences")!!.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                openRestoreLauncher.launch(arrayOf("*/*"))
                false
            }
        val dockHeight = findPreference<SliderPreference>("dock_height")!!
        dockHeight.setOnDialogShownListener(object : SliderPreference.OnDialogShownListener {
            override fun onDialogShown() {
                val slider = dockHeight.slider
                slider.isTickVisible = false
                slider.labelBehavior = LabelFormatter.LABEL_GONE
                slider.stepSize = 1f
                slider.value =
                    dockHeight.sharedPreferences!!.getString(dockHeight.key, "56")!!.toFloat()
                slider.valueFrom = 50f
                slider.valueTo = 70f
                slider.addOnChangeListener { _, value, _
                    ->
                    dockHeight.sharedPreferences!!.edit {
                        putString(dockHeight.key, value.toInt().toString())
                    }
                }
            }
        })

        val windowScale: EditTextPreference = findPreference("scale_factor")!!
        windowScale.setOnBindEditTextListener { editText ->
            editText.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            editText.imeOptions = EditorInfo.IME_ACTION_GO
        }

        windowScale.setOnPreferenceChangeListener { _, newValue ->
            val value = newValue as String
            value.isNotEmpty() && value.toFloat() > 0
        }

        val iconPadding: EditTextPreference = findPreference("icon_padding")!!
        iconPadding.setOnBindEditTextListener { editText ->
            editText.inputType = InputType.TYPE_CLASS_NUMBER
            editText.imeOptions = EditorInfo.IME_ACTION_GO
        }
        iconPadding.setOnPreferenceChangeListener { _, newValue ->
            (newValue as String).isNotEmpty()
        }
    }

    private fun showDisplaySizeDialog(context: Context) {
        val dialog = MaterialAlertDialogBuilder(context)
        dialog.setTitle(R.string.custom_display_size_title)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_display_size, null)
        val contentEt = view.findViewById<EditText>(R.id.display_size_et)
        contentEt.setText(DeviceUtils.getSecureSetting(context, DeviceUtils.DISPLAY_SIZE, "") + "")
        dialog.setPositiveButton(R.string.ok) { _, _ ->
            val value = contentEt.text.toString()
            val size = if (value == "0") "" else value
            if (DeviceUtils.putSecureSetting(
                    context,
                    DeviceUtils.DISPLAY_SIZE,
                    size
                ) && rootAvailable
            ) showRebootDialog(requireContext(), true)
        }
        dialog.setNegativeButton(getString(R.string.cancel), null)
        dialog.setView(view)
        dialog.show()
    }

    private fun showIBDialog(context: Context) {
        val dialog = MaterialAlertDialogBuilder(context)
        dialog.setTitle(R.string.icon_blacklist)
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_icon_blacklist, null)
        val contentEt = view.findViewById<EditText>(R.id.icon_blacklist_et)
        contentEt.setText(DeviceUtils.getSecureSetting(context, DeviceUtils.ICON_BLACKLIST, ""))
        dialog.setPositiveButton(R.string.ok) { _, _ ->
            DeviceUtils.putSecureSetting(
                context,
                DeviceUtils.ICON_BLACKLIST, contentEt.text.toString()
            )
        }
        dialog.setNegativeButton(getString(R.string.cancel), null)
        dialog.setView(view)
        dialog.show()
    }

    private fun showRebootDialog(context: Context, softReboot: Boolean) {
        val dialog = MaterialAlertDialogBuilder(context)
        dialog.setTitle(getString(R.string.reboot_required_title))
        dialog.setMessage(getString(R.string.reboot_required_text))
        dialog.setPositiveButton(getString(R.string.ok)) { _, _ ->
            if (softReboot) DeviceUtils.softReboot() else DeviceUtils.reboot()
        }
        dialog.setNegativeButton(getString(R.string.cancel), null)
        dialog.show()
    }

    private fun showBackupSectionsDialog() {
        val ctx = requireContext()
        val labels = arrayOf(
            getString(R.string.backup_section_dock),
            getString(R.string.backup_section_radial),
            getString(R.string.backup_section_pinned),
            getString(R.string.backup_section_layouts),
        )
        val checked = booleanArrayOf(true, true, true, true)
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.backup_choose_sections)
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton(R.string.backup_continue) { _, _ ->
                val sections = BackupManager.BackupSections(
                    dock = checked[0],
                    radial = checked[1],
                    pinned = checked[2],
                    layoutsAndShortcuts = checked[3],
                )
                if (!sections.anySelected()) return@setPositiveButton
                pendingBackupSections = sections
                createBackupLauncher.launch(BackupManager.defaultFileName())
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun runBackup(uri: Uri, sections: BackupManager.BackupSections) {
        val appCtx = requireContext().applicationContext
        ioExecutor.execute {
            val result = BackupManager.createBackup(appCtx, uri, sections)
            val act = activity ?: return@execute
            act.runOnUiThread {
                val msg = if (result.success) {
                    getString(R.string.preferences_saved)
                } else {
                    getString(R.string.backup_failed, result.error ?: "unknown error")
                }
                Toast.makeText(act, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun inspectAndPromptRestore(uri: Uri) {
        val appCtx = requireContext().applicationContext
        ioExecutor.execute {
            val preview = BackupManager.inspectBackup(appCtx, uri)
            val act = activity ?: return@execute
            act.runOnUiThread {
                if (!isAdded) return@runOnUiThread
                if (preview == null) {
                    Toast.makeText(act, R.string.restore_invalid, Toast.LENGTH_LONG).show()
                } else {
                    showRestoreConfirmDialog(uri, preview)
                }
            }
        }
    }

    private fun showRestoreConfirmDialog(uri: Uri, preview: BackupManager.BackupPreview) {
        val ctx = requireContext()
        val pad = (20 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }

        val summaryLines = mutableListOf<String>()
        if (preview.isLegacySdp) {
            summaryLines += getString(R.string.restore_legacy_note)
        } else if (preview.createdAt != null) {
            val formatted = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(Date(preview.createdAt))
            summaryLines += "Created: $formatted"
        }
        if (preview.hasDock) {
            val modes = if (preview.dockLaunchModesCount > 0) " · ${preview.dockLaunchModesCount} launch modes" else ""
            summaryLines += "Dock: ${preview.dockPrefsCount} settings$modes"
        }
        if (preview.hasRadial) {
            val rings = if (preview.ringsCount > 0) " · ${preview.ringsCount} rings" else ""
            summaryLines += "Radial: ${preview.radialPrefsCount} settings$rings"
        }
        if (preview.hasPinned) {
            summaryLines += "Pinned: ${preview.dockPinnedCount} dock · ${preview.menuPinnedCount} menu · ${preview.desktopPinnedCount} desktop"
        }
        if (preview.hasLayoutsAndShortcuts) {
            summaryLines += "Extras: ${preview.layoutsCount} layouts · ${preview.foldersCount} folders · ${preview.shortcutsCount} shortcuts"
        }

        container.addView(
            TextView(ctx).apply {
                text = summaryLines.joinToString("\n")
                setPadding(0, 0, 0, pad / 2)
                textSize = 13.5f
            },
        )

        val dockCheck = CheckBox(ctx).apply {
            text = getString(R.string.backup_section_dock)
            isEnabled = preview.hasDock
            isChecked = preview.hasDock
        }
        val radialCheck = CheckBox(ctx).apply {
            text = getString(R.string.backup_section_radial)
            isEnabled = preview.hasRadial
            isChecked = preview.hasRadial
        }
        val pinnedCheck = CheckBox(ctx).apply {
            text = getString(R.string.backup_section_pinned)
            isEnabled = preview.hasPinned
            isChecked = preview.hasPinned
        }
        val layoutsCheck = CheckBox(ctx).apply {
            text = getString(R.string.backup_section_layouts)
            isEnabled = preview.hasLayoutsAndShortcuts
            isChecked = preview.hasLayoutsAndShortcuts
        }
        val skipUninstalledCheck = CheckBox(ctx).apply {
            text = getString(R.string.restore_skip_uninstalled)
            isEnabled = !preview.isLegacySdp
            isChecked = !preview.isLegacySdp
            setPadding(0, pad / 3, 0, 0)
        }

        container.addView(dockCheck)
        container.addView(radialCheck)
        container.addView(pinnedCheck)
        container.addView(layoutsCheck)
        if (!preview.isLegacySdp) {
            container.addView(skipUninstalledCheck)
        }

        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.restore_confirm_title)
            .setView(container)
            .setPositiveButton(R.string.restore_continue) { _, _ ->
                val sections = BackupManager.BackupSections(
                    dock = dockCheck.isChecked,
                    radial = radialCheck.isChecked,
                    pinned = pinnedCheck.isChecked,
                    layoutsAndShortcuts = layoutsCheck.isChecked,
                )
                if (!sections.anySelected()) return@setPositiveButton
                runRestore(uri, sections, skipUninstalledCheck.isChecked)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun runRestore(uri: Uri, sections: BackupManager.BackupSections, skipUninstalled: Boolean) {
        val appCtx = requireContext().applicationContext
        ioExecutor.execute {
            val result = BackupManager.restoreBackup(appCtx, uri, sections, skipUninstalled)
            if (result.success) {
                DockService.reloadAfterRestore()
                RadialHost.reloadAfterRestore()
            }
            val act = activity ?: return@execute
            act.runOnUiThread {
                val msg = when {
                    !result.success -> getString(R.string.restore_failed, result.error ?: "unknown error")
                    result.skippedApps > 0 -> getString(R.string.restore_restored_skipped, result.skippedApps)
                    else -> getString(R.string.preferences_restored)
                }
                Toast.makeText(act, msg, Toast.LENGTH_LONG).show()
            }
        }
    }
}
