package com.nuvio.tv.livetv.record

/**
 * Recordings are switched off in this fork (kohnorw/NuvioPlusIPTV): nothing is recorded or
 * scheduled, and the Record buttons, Recordings page, settings and Home rows aren't shown.
 * homelessbrian's recording code stays in place because Downloads, the Calendar and Sports share
 * its storage and playback helpers; set [ENABLED] to true to bring the feature back.
 */
object RecordingsFeature {
    @JvmField
    var ENABLED: Boolean = false

    const val OFF_MESSAGE = "Recording isn't available in this version"
}
