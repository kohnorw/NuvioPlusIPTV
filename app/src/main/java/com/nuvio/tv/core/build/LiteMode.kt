package com.nuvio.tv.core.build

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
 * Every one of these can still be turned back on in Settings.
 */
object LiteMode {
    val enabled: Boolean = BuildConfig.LITE_BUILD

    /** Default for a feature that's on in the normal build and off in Lite. */
    val heavyFeatureDefault: Boolean get() = !enabled
}
