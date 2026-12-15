package com.nuvio.tv.core.build

import android.app.ActivityManager
import android.content.Context
import com.nuvio.tv.BuildConfig

/**
 * Lite build (built with -PliteBuild=true): for Fire TV Sticks, older Amlogic sticks and the onn
 * sticks, with 1-2 GB of RAM.
 *
 * Nothing is removed. Only the defaults change, for settings the person hasn't touched yet:
 * - trailers (a second video player) and ambient mode are off;
 * - the Live TV guide and search don't play a preview (a second stream) behind them;
 * - posters don't grow into backdrops on focus;
 * - the image cache is smaller and decodes fewer images at once.
 * Auto-play also picks the stream most likely to play smoothly (1080p/720p, SDR, H.264 ahead of
 * 4K, HDR, Dolby Vision, AV1 and remuxes), see core/player/StreamCompatibility.kt.
 * Every one of these can still be turned back on in Settings.
 *
 * On a 1 GB stick (Fire TV Stick Lite and 3rd gen, older Amlogic sticks) Lite goes further:
 * an even smaller image cache, and fewer guide hours and channels held in memory at once
 * (the rest stays in the guide database and is read as you scroll).
 */
object LiteMode {
    val enabled: Boolean = BuildConfig.LITE_BUILD

    /** Default for a feature that's on in the normal build and off in Lite. */
    val heavyFeatureDefault: Boolean get() = !enabled

    /** Up to about 1.3 GB: what a "1 GB" stick reports once the GPU and firmware take their share. */
    private const val ONE_GB_CLASS_MAX_BYTES = 1_300L * 1024L * 1024L

    @Volatile
    private var oneGbDevice = false

    /** Reads the device's memory once. Called from Application.onCreate. */
    fun init(context: Context) {
        if (!enabled) return
        oneGbDevice = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            am.isLowRamDevice ||
                ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.totalMem in 1 until ONE_GB_CLASS_MAX_BYTES
        }.getOrDefault(false)
    }

    /** Lite on a 1 GB stick: the tightest settings. */
    val oneGb: Boolean get() = enabled && oneGbDevice
}
