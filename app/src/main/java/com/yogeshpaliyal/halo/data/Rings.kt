package com.yogeshpaliyal.halo.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Configuration for one configurable arc (ring) on the Radial dial.
 * Index 0 is the innermost ring; the last index is the outermost ring.
 */
data class RingConfig(
    val id: String,
    val pinned: List<String>,
    val fillRecents: Boolean,
    val showActiveSplit: Boolean,
)

/** Persistence and slot-capacity rules for up to [MAX_RINGS] configurable Radial rings. */
object Rings {
    const val MIN_RINGS = 1
    const val MAX_RINGS = 4

    /** Max items that fit cleanly on ring [index] along the 160° arc at standard spacing. */
    fun maxSlots(index: Int): Int = when (index) {
        0 -> 6
        1 -> 8
        2 -> 10
        else -> 12
    }

    /** Loads saved rings, migrating from legacy `radial_favorites` + `showRecents` on first run. */
    fun all(context: Context): List<RingConfig> {
        val raw = Prefs.ringsJson(context)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").takeIf { it.isNotEmpty() } ?: "ring_$i"
                    val pinnedArr = o.optJSONArray("pinned")
                    val pinned = buildList {
                        if (pinnedArr != null) {
                            for (j in 0 until pinnedArr.length()) {
                                val k = pinnedArr.optString(j)
                                if (k.isNotBlank()) add(k)
                            }
                        }
                    }.take(maxSlots(i))
                    RingConfig(
                        id = id,
                        pinned = pinned,
                        fillRecents = o.optBoolean("fillRecents", false),
                        showActiveSplit = o.optBoolean("showActiveSplit", false),
                    )
                }.take(MAX_RINGS)
            }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return parsed
        }
        return listOf(
            RingConfig(
                id = "ring_0",
                pinned = Prefs.favoritesRaw(context).take(maxSlots(0)),
                fillRecents = false,
                showActiveSplit = false,
            ),
            RingConfig(
                id = "ring_1",
                pinned = emptyList(),
                fillRecents = Prefs.showRecents(context),
                showActiveSplit = true,
            ),
        )
    }

    fun write(context: Context, rings: List<RingConfig>): List<RingConfig> {
        val clean = rings.take(MAX_RINGS).ifEmpty {
            listOf(RingConfig("ring_0", emptyList(), fillRecents = false, showActiveSplit = false))
        }.mapIndexed { i, ring ->
            ring.copy(pinned = ring.pinned.distinct().take(maxSlots(i)))
        }
        val arr = JSONArray()
        clean.forEach { ring ->
            val pinnedArr = JSONArray()
            ring.pinned.forEach { pinnedArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", ring.id)
                    .put("pinned", pinnedArr)
                    .put("fillRecents", ring.fillRecents)
                    .put("showActiveSplit", ring.showActiveSplit),
            )
        }
        Prefs.setRingsJson(context, arr.toString())
        // Keep legacy favourites key aligned with Ring 1 for older helpers and badge checks.
        Prefs.setFavoritesRaw(context, clean.first().pinned)
        return clean
    }

    fun addRing(context: Context): List<RingConfig> {
        val current = all(context)
        if (current.size >= MAX_RINGS) return current
        val next = current + RingConfig(
            id = "ring_${UUID.randomUUID().toString().take(6)}",
            pinned = emptyList(),
            fillRecents = false,
            showActiveSplit = false,
        )
        return write(context, next)
    }

    fun removeRing(context: Context, index: Int): List<RingConfig> {
        val current = all(context).toMutableList()
        if (current.size <= MIN_RINGS || index !in current.indices) return current
        current.removeAt(index)
        return write(context, current)
    }

    fun togglePinned(context: Context, ringIndex: Int, key: String): List<RingConfig> {
        val current = all(context).toMutableList()
        if (ringIndex !in current.indices) return current
        val ring = current[ringIndex]
        val list = ring.pinned.toMutableList()
        if (!list.remove(key) && list.size < maxSlots(ringIndex)) list += key
        current[ringIndex] = ring.copy(pinned = list)
        return write(context, current)
    }

    fun movePinned(context: Context, ringIndex: Int, from: Int, delta: Int): List<RingConfig> {
        val current = all(context).toMutableList()
        if (ringIndex !in current.indices) return current
        val ring = current[ringIndex]
        val list = ring.pinned.toMutableList()
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (from in list.indices && to != from) list.add(to, list.removeAt(from))
        current[ringIndex] = ring.copy(pinned = list)
        return write(context, current)
    }

    fun swapPinned(context: Context, ringIndex: Int, from: Int, to: Int): List<RingConfig> {
        val current = all(context).toMutableList()
        if (ringIndex !in current.indices) return current
        val ring = current[ringIndex]
        val list = ring.pinned.toMutableList()
        if (from in list.indices && to in list.indices && from != to) {
            list[from] = list[to].also { list[to] = list[from] }
        }
        current[ringIndex] = ring.copy(pinned = list)
        return write(context, current)
    }

    fun setFillRecents(context: Context, ringIndex: Int, enabled: Boolean): List<RingConfig> {
        val current = all(context).toMutableList()
        if (ringIndex !in current.indices) return current
        current[ringIndex] = current[ringIndex].copy(fillRecents = enabled)
        return write(context, current)
    }

    fun setShowActiveSplit(context: Context, ringIndex: Int, enabled: Boolean): List<RingConfig> {
        val current = all(context).toMutableList()
        if (ringIndex !in current.indices) return current
        current[ringIndex] = current[ringIndex].copy(showActiveSplit = enabled)
        return write(context, current)
    }

    fun removeKeyEverywhere(context: Context, key: String): List<RingConfig> {
        val current = all(context)
        if (current.none { key in it.pinned }) return current
        return write(context, current.map { it.copy(pinned = it.pinned - key) })
    }

    fun allPinnedKeys(context: Context): List<String> = all(context).flatMap { it.pinned }
}
