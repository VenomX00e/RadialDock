package com.yogeshpaliyal.halo.overlay

import android.content.Context
import android.os.Process
import android.os.UserManager
import android.service.notification.StatusBarNotification
import cu.axel.smartdock.utils.DeviceUtils
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Shared notification badge state, fed directly by Smart Dock's [cu.axel.smartdock.services.NotificationService]
 * so users only grant Notification Access once.
 */
object NotificationBadges {
    /** Keys (package, or package@profile) of apps with clearable notifications waiting. */
    @Volatile
    var keys: Set<String> = emptySet()
        private set

    private val listeners = CopyOnWriteArraySet<() -> Unit>()

    fun update(next: Set<String>) {
        if (next == keys) return
        keys = next
        listeners.forEach { it() }
    }

    fun updateFrom(context: Context, activeNotifications: Array<StatusBarNotification>?) {
        val me = Process.myUserHandle()
        val um = context.getSystemService(UserManager::class.java)
        val next = activeNotifications.orEmpty()
            .asSequence()
            .filter { it.isClearable && !it.isOngoing && it.packageName != context.packageName }
            .map {
                if (it.user == me || um == null) it.packageName
                else "${it.packageName}@${um.getSerialNumberForUser(it.user)}"
            }
            .toHashSet()
        update(next)
    }

    fun addListener(l: () -> Unit) = listeners.add(l)
    fun removeListener(l: () -> Unit) = listeners.remove(l)

    fun hasAccess(context: Context): Boolean = DeviceUtils.hasNotificationAccess(context)

    fun settingsIntent(context: Context) = DeviceUtils.notificationListenerSettingsIntent(context)
}
