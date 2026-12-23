package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.ui.player.settings.SubtitlePreferences
import `is`.xyz.mpv.MPV

/**
 * Sets mpv's sub-scale from the user's scale, times the portrait multiplier on a portrait surface.
 *
 * @param surfaceAspect width / height of the surface mpv renders into.
 */
fun MPV.applySubtitleScale(preferences: SubtitlePreferences, surfaceAspect: Double) {
    // [SUB-B] untuk mematikan: ganti baris di bawah jadi `val portraitScale = 1f`
    val portraitScale = preferences.subtitlePortraitScale().get()
    val multiplier = if (surfaceAspect < 1.0) portraitScale else 1f
    val scale = preferences.subtitleFontScale().get() * multiplier
    setPropertyDouble("sub-scale", scale.toDouble())
}