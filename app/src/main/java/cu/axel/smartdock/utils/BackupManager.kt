package cu.axel.smartdock.utils

import android.content.Context
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.UserManager
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import cu.axel.smartdock.db.DBHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Full `.zip` backup and restore bundle for Smart Dock + Radial.
 *
 * Bundle contents:
 * - `backup.json` (versioned, typed prefs + Dock per-app launch modes from SQLite)
 * - `pinned/dock_pinned.lst`, `pinned/pinned.lst`, `pinned/desktop.lst`
 * - `shortcuts/<file>.png`
 *
 * Also reads legacy `.sdp` space-separated text backups when restoring.
 */
object BackupManager {

    const val FORMAT_VERSION = 1
    private const val ENTRY_JSON = "backup.json"
    private const val DIR_PINNED = "pinned/"
    private const val DIR_SHORTCUTS = "shortcuts/"

    private val PINNED_FILES = listOf(
        AppUtils.DOCK_PINNED_LIST,
        AppUtils.PINNED_LIST,
        AppUtils.DESKTOP_LIST,
    )

    private val TRANSIENT_KEYS = setOf(
        "radial_snoozed_until",
        "radial_recent_splits",
        "radialdock_service_active",
    )

    private val LAYOUT_AND_SHORTCUT_KEYS = setOf(
        "radial_folders",
        "radial_shortcuts",
        "radial_workspaces",
    )

    data class BackupSections(
        val dock: Boolean = true,
        val radial: Boolean = true,
        val pinned: Boolean = true,
        val layoutsAndShortcuts: Boolean = true,
    ) {
        fun anySelected() = dock || radial || pinned || layoutsAndShortcuts
    }

    data class BackupPreview(
        val isLegacySdp: Boolean,
        val formatVersion: Int,
        val createdAt: Long?,
        val dockPrefsCount: Int,
        val dockLaunchModesCount: Int,
        val radialPrefsCount: Int,
        val ringsCount: Int,
        val dockPinnedCount: Int,
        val menuPinnedCount: Int,
        val desktopPinnedCount: Int,
        val layoutsCount: Int,
        val foldersCount: Int,
        val shortcutsCount: Int,
        val shortcutIconsCount: Int,
    ) {
        val hasDock get() = dockPrefsCount > 0 || dockLaunchModesCount > 0
        val hasRadial get() = radialPrefsCount > 0
        val hasPinned get() = dockPinnedCount > 0 || menuPinnedCount > 0 || desktopPinnedCount > 0
        val hasLayoutsAndShortcuts get() = layoutsCount > 0 || foldersCount > 0 || shortcutsCount > 0 || shortcutIconsCount > 0
    }

    data class BackupResult(
        val success: Boolean,
        val skippedApps: Int = 0,
        val error: String? = null,
    )

    fun defaultFileName(): String = "radialdock_backup_${Utils.currentDateString}.zip"

    private fun isDockKey(key: String): Boolean = !key.startsWith("radial_")
    private fun isRadialSettingKey(key: String): Boolean = key.startsWith("radial_") && key !in LAYOUT_AND_SHORTCUT_KEYS
    private fun isLayoutShortcutKey(key: String): Boolean = key in LAYOUT_AND_SHORTCUT_KEYS

    private fun isNonPortableUriValue(value: Any?): Boolean {
        val str = value as? String ?: return false
        return str.startsWith("content://") || str.startsWith("file://")
    }

    fun createBackup(context: Context, uri: Uri, sections: BackupSections): BackupResult {
        return try {
            val allPrefs = PreferenceManager.getDefaultSharedPreferences(context).all
            val prefsArray = JSONArray()

            for ((key, value) in allPrefs) {
                if (value == null || key in TRANSIENT_KEYS) continue
                if (isNonPortableUriValue(value)) continue
                val include = when {
                    isDockKey(key) -> sections.dock
                    isRadialSettingKey(key) -> sections.radial
                    isLayoutShortcutKey(key) -> sections.layoutsAndShortcuts
                    else -> false
                }
                if (!include) continue

                val entry = JSONObject().put("key", key)
                when (value) {
                    is Boolean -> entry.put("type", "boolean").put("value", value)
                    is Int -> entry.put("type", "int").put("value", value)
                    is Long -> entry.put("type", "long").put("value", value)
                    is Float -> entry.put("type", "float").put("value", value.toDouble())
                    is String -> entry.put("type", "string").put("value", value)
                    is Set<*> -> {
                        val arr = JSONArray()
                        value.filterIsInstance<String>().forEach { arr.put(it) }
                        entry.put("type", "stringSet").put("value", arr)
                    }
                    else -> continue
                }
                prefsArray.put(entry)
            }

            val launchModesObj = JSONObject()
            if (sections.dock) {
                DBHelper(context).getAllLaunchModes().forEach { (pkg, mode) ->
                    launchModesObj.put(pkg, mode)
                }
            }

            val root = JSONObject()
                .put("formatVersion", FORMAT_VERSION)
                .put("appPackage", context.packageName)
                .put("createdAt", System.currentTimeMillis())
                .put("prefs", prefsArray)
                .put("dockLaunchModes", launchModesObj)

            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: return BackupResult(false, error = "Couldn't open destination file")

            ZipOutputStream(outputStream.buffered()).use { zos ->
                // 1. backup.json
                zos.putNextEntry(ZipEntry(ENTRY_JSON))
                zos.write(root.toString(2).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                // 2. Pinned app lists
                if (sections.pinned) {
                    for (name in PINNED_FILES) {
                        val file = File(context.filesDir, name)
                        if (file.exists() && file.isFile) {
                            zos.putNextEntry(ZipEntry(DIR_PINNED + name))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }

                // 3. Shortcut icon PNGs
                if (sections.layoutsAndShortcuts) {
                    val shortcutsDir = File(context.filesDir, "shortcuts")
                    if (shortcutsDir.exists() && shortcutsDir.isDirectory) {
                        shortcutsDir.listFiles().orEmpty()
                            .filter { it.isFile && it.name.endsWith(".png", ignoreCase = true) }
                            .forEach { icon ->
                                zos.putNextEntry(ZipEntry(DIR_SHORTCUTS + icon.name))
                                icon.inputStream().use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                    }
                }
            }

            BackupResult(true)
        } catch (e: Exception) {
            BackupResult(false, error = e.message ?: e.javaClass.simpleName)
        }
    }

    fun inspectBackup(context: Context, uri: Uri): BackupPreview? {
        return try {
            val zip = readZipBundle(context, uri)
            if (zip != null) {
                val root = JSONObject(zip.jsonText)
                val prefs = root.optJSONArray("prefs") ?: JSONArray()
                var dockCount = 0
                var radialCount = 0
                var ringsCount = 0
                var layoutsCount = 0
                var foldersCount = 0
                var shortcutsCount = 0

                for (i in 0 until prefs.length()) {
                    val obj = prefs.optJSONObject(i) ?: continue
                    val key = obj.optString("key")
                    when {
                        isDockKey(key) -> dockCount++
                        isRadialSettingKey(key) -> {
                            radialCount++
                            if (key == "radial_rings") ringsCount = jsonArrayLength(obj.optString("value"))
                        }
                        isLayoutShortcutKey(key) -> {
                            val raw = obj.optString("value")
                            when (key) {
                                "radial_workspaces" -> layoutsCount = jsonArrayLength(raw)
                                "radial_folders" -> foldersCount = jsonArrayLength(raw)
                                "radial_shortcuts" -> shortcutsCount = jsonArrayLength(raw)
                            }
                        }
                    }
                }

                val modesCount = root.optJSONObject("dockLaunchModes")?.length() ?: 0
                BackupPreview(
                    isLegacySdp = false,
                    formatVersion = root.optInt("formatVersion", FORMAT_VERSION),
                    createdAt = root.optLong("createdAt").takeIf { it > 0L },
                    dockPrefsCount = dockCount,
                    dockLaunchModesCount = modesCount,
                    radialPrefsCount = radialCount,
                    ringsCount = ringsCount,
                    dockPinnedCount = countPinnedLines(zip.pinnedFiles[AppUtils.DOCK_PINNED_LIST]),
                    menuPinnedCount = countPinnedLines(zip.pinnedFiles[AppUtils.PINNED_LIST]),
                    desktopPinnedCount = countPinnedLines(zip.pinnedFiles[AppUtils.DESKTOP_LIST]),
                    layoutsCount = layoutsCount,
                    foldersCount = foldersCount,
                    shortcutsCount = shortcutsCount,
                    shortcutIconsCount = zip.shortcutIcons.size,
                )
            } else {
                inspectLegacySdp(context, uri)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun restoreBackup(
        context: Context,
        uri: Uri,
        sections: BackupSections,
        skipUninstalled: Boolean,
    ): BackupResult {
        return try {
            val zip = readZipBundle(context, uri)
            if (zip != null) {
                restoreZipBundle(context, zip, sections, skipUninstalled)
            } else {
                restoreLegacySdp(context, uri, sections)
            }
        } catch (e: Exception) {
            BackupResult(false, error = e.message ?: e.javaClass.simpleName)
        }
    }

    private fun restoreZipBundle(
        context: Context,
        zip: ZipBundle,
        sections: BackupSections,
        skipUninstalled: Boolean,
    ): BackupResult {
        val root = JSONObject(zip.jsonText)
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        val prefsArray = root.optJSONArray("prefs") ?: JSONArray()

        sp.edit {
            for (i in 0 until prefsArray.length()) {
                val obj = prefsArray.optJSONObject(i) ?: continue
                val key = obj.optString("key")
                if (key.isBlank() || key in TRANSIENT_KEYS) continue
                val include = when {
                    isDockKey(key) -> sections.dock
                    isRadialSettingKey(key) -> sections.radial
                    isLayoutShortcutKey(key) -> sections.layoutsAndShortcuts
                    else -> false
                }
                if (!include) continue

                when (obj.optString("type")) {
                    "boolean" -> putBoolean(key, obj.optBoolean("value"))
                    "int" -> putInt(key, obj.optInt("value"))
                    "long" -> putLong(key, obj.optLong("value"))
                    "float" -> putFloat(key, obj.optDouble("value").toFloat())
                    "string" -> putString(key, obj.optString("value"))
                    "stringSet" -> {
                        val arr = obj.optJSONArray("value") ?: JSONArray()
                        val set = HashSet<String>(arr.length())
                        for (j in 0 until arr.length()) {
                            val s = arr.optString(j)
                            if (s.isNotEmpty()) set.add(s)
                        }
                        putStringSet(key, set)
                    }
                }
            }
        }

        var skipped = 0

        if (sections.dock) {
            val modesObj = root.optJSONObject("dockLaunchModes")
            if (modesObj != null && modesObj.length() > 0) {
                val map = LinkedHashMap<String, String>()
                val keys = modesObj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val mode = modesObj.optString(pkg)
                    if (skipUninstalled && !isPackageInstalled(context, pkg)) {
                        skipped++
                        continue
                    }
                    if (mode.isNotBlank()) map[pkg] = mode
                }
                DBHelper(context).saveLaunchModes(map)
            }
        }

        if (sections.pinned) {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
            for (name in PINNED_FILES) {
                val raw = zip.pinnedFiles[name] ?: continue
                val kept = mutableListOf<String>()
                for (line in raw.lines()) {
                    val trimmed = line.trim()
                    if (trimmed.isEmpty()) continue
                    val parts = trimmed.split(" ")
                    val pkg = parts.getOrNull(0).orEmpty()
                    if (pkg.isEmpty()) continue
                    val serial = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                    if (skipUninstalled) {
                        val userHandle = runCatching { userManager.getUserForSerialNumber(serial) }.getOrNull()
                        val hasActivity = userHandle != null &&
                            !runCatching { launcherApps.getActivityList(pkg, userHandle) }.getOrNull().isNullOrEmpty()
                        if (!hasActivity && !isPackageInstalled(context, pkg)) {
                            skipped++
                            continue
                        }
                    }
                    kept.add("$pkg $serial")
                }
                val file = File(context.filesDir, name)
                file.writeText(if (kept.isNotEmpty()) kept.joinToString("\n") + "\n" else "")
            }
        }

        if (sections.layoutsAndShortcuts && zip.shortcutIcons.isNotEmpty()) {
            val shortcutsDir = File(context.filesDir, "shortcuts").apply { mkdirs() }
            for ((safeName, bytes) in zip.shortcutIcons) {
                File(shortcutsDir, safeName).writeBytes(bytes)
            }
        }

        return BackupResult(true, skippedApps = skipped)
    }

    private fun inspectLegacySdp(context: Context, uri: Uri): BackupPreview? {
        val lines = readLines(context, uri) ?: return null
        if (lines.isEmpty()) return null
        var dockCount = 0
        var radialCount = 0
        var validLines = 0
        for (line in lines) {
            val parts = line.trim().split(" ")
            if (parts.size < 3) continue
            val type = parts[0]
            if (type !in setOf("boolean", "integer", "string")) continue
            validLines++
            val key = parts[1]
            if (isDockKey(key)) dockCount++ else if (isRadialSettingKey(key)) radialCount++
        }
        if (validLines == 0) return null
        return BackupPreview(
            isLegacySdp = true,
            formatVersion = 0,
            createdAt = null,
            dockPrefsCount = dockCount,
            dockLaunchModesCount = 0,
            radialPrefsCount = radialCount,
            ringsCount = 0,
            dockPinnedCount = 0,
            menuPinnedCount = 0,
            desktopPinnedCount = 0,
            layoutsCount = 0,
            foldersCount = 0,
            shortcutsCount = 0,
            shortcutIconsCount = 0,
        )
    }

    private fun restoreLegacySdp(context: Context, uri: Uri, sections: BackupSections): BackupResult {
        val lines = readLines(context, uri) ?: return BackupResult(false, error = "Couldn't read backup file")
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        sp.edit {
            for (line in lines) {
                val parts = line.trim().split(" ", limit = 3)
                if (parts.size < 3) continue
                val type = parts[0]
                val key = parts[1]
                val value = parts[2]
                if (key in TRANSIENT_KEYS) continue
                val include = when {
                    isDockKey(key) -> sections.dock
                    isRadialSettingKey(key) -> sections.radial
                    isLayoutShortcutKey(key) -> sections.layoutsAndShortcuts
                    else -> false
                }
                if (!include) continue
                when (type) {
                    "boolean" -> putBoolean(key, value.toBoolean())
                    "integer" -> value.toIntOrNull()?.let { putInt(key, it) }
                    else -> putString(key, value)
                }
            }
        }
        return BackupResult(true)
    }

    private class ZipBundle(
        val jsonText: String,
        val pinnedFiles: Map<String, String>,
        val shortcutIcons: Map<String, ByteArray>,
    )

    private fun readZipBundle(context: Context, uri: Uri): ZipBundle? {
        val rawStream = context.contentResolver.openInputStream(uri) ?: return null
        BufferedInputStream(rawStream).use { bis ->
            bis.mark(4)
            val header = ByteArray(4)
            val read = bis.read(header)
            val isZip = read >= 4 &&
                header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() && header[3] == 0x04.toByte()
            if (!isZip) return null
            bis.reset()

            var jsonText: String? = null
            val pinned = LinkedHashMap<String, String>()
            val icons = LinkedHashMap<String, ByteArray>()

            ZipInputStream(bis).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        val bytes = zis.readAllBytesCompat()
                        when {
                            name == ENTRY_JSON -> jsonText = bytes.toString(Charsets.UTF_8)
                            name.startsWith(DIR_PINNED) -> {
                                val fileName = File(name).name
                                if (fileName in PINNED_FILES) {
                                    pinned[fileName] = bytes.toString(Charsets.UTF_8)
                                }
                            }
                            name.startsWith(DIR_SHORTCUTS) -> {
                                val fileName = File(name).name
                                if (fileName.endsWith(".png", ignoreCase = true) && !fileName.contains("..")) {
                                    icons[fileName] = bytes
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            return jsonText?.let { ZipBundle(it, pinned, icons) }
        }
    }

    private fun ZipInputStream.readAllBytesCompat(): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (true) {
            val n = read(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun readLines(context: Context, uri: Uri): List<String>? {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        return BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readLines() }
    }

    private fun countPinnedLines(text: String?): Int =
        text?.lines()?.count { it.isNotBlank() } ?: 0

    private fun jsonArrayLength(raw: String): Int =
        if (raw.isBlank()) 0 else runCatching { JSONArray(raw).length() }.getOrDefault(0)

    private fun isPackageInstalled(context: Context, pkg: String): Boolean =
        runCatching { context.packageManager.getApplicationInfo(pkg, 0); true }.getOrDefault(false)
}
