package com.nuvio.tv.core.storage

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Weekly cache cleanup, so cached files don't slowly fill a stick's storage: once every 7 days,
 * shortly after the app starts, every cached file that hasn't been written for 7 days is deleted
 * (posters, logos, add-on responses, subtitles, avatars, plugin downloads, old torrent data...).
 * Anything still needed is simply downloaded again.
 *
 * Left alone, because they look after themselves:
 * - the movie read-ahead cache (nuvio_vod_cache*): it keeps an index in a database, has its own
 *   size limit, and is cleared by the player;
 * - Pause and Rewind Anytime buffers (timeshift): cleared at every start;
 * - the image and HTTP caches' journal files, so those caches stay consistent (an entry whose
 *   file is gone is just treated as not cached).
 */
object CacheJanitor {
    private const val TAG = "CacheJanitor"
    private const val PREFS = "cache_janitor"
    private const val KEY_LAST_RUN = "last_run_ms"
    private const val START_DELAY_MS = 20_000L

    val MAX_AGE_MS: Long = TimeUnit.DAYS.toMillis(7)

    private val skippedTopLevelPrefixes = listOf("nuvio_vod_cache", "timeshift")
    private val skippedFileNames = setOf("journal", "journal.bkp", "journal.tmp")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Runs the cleanup in the background if 7 days have passed since the last one. */
    fun runIfDue(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                // Out of the way of startup: the first screen and its posters come first.
                delay(START_DELAY_MS)
                val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val lastRun = prefs.getLong(KEY_LAST_RUN, 0L)
                // A clock set backwards would otherwise postpone the cleanup for good.
                if (now - lastRun in 0 until MAX_AGE_MS) return@launch
                val result = clean(appContext.cacheDir, now)
                prefs.edit().putLong(KEY_LAST_RUN, now).apply()
                Log.i(TAG, "Deleted ${result.files} cached files (${result.bytes / 1024 / 1024} MB) older than 7 days")
            }.onFailure { Log.w(TAG, "Cache cleanup failed", it) }
        }
    }

    data class Result(val files: Int, val bytes: Long)

    /** Deletes files under [cacheRoot] not written for [MAX_AGE_MS], then the folders left empty. */
    fun clean(cacheRoot: File, now: Long = System.currentTimeMillis()): Result {
        val cutoff = now - MAX_AGE_MS
        var files = 0
        var bytes = 0L
        val top = cacheRoot.listFiles() ?: return Result(0, 0)
        for (entry in top) {
            if (skippedTopLevelPrefixes.any { entry.name.startsWith(it) }) continue
            entry.walkBottomUp().forEach { f ->
                when {
                    f.isFile -> {
                        if (f.name !in skippedFileNames && f.lastModified() in 1 until cutoff) {
                            val size = f.length()
                            if (f.delete()) {
                                files++
                                bytes += size
                            }
                        }
                    }
                    // Only empty folders; delete() fails harmlessly on any that still hold files.
                    f.isDirectory && f != entry -> if (f.list()?.isEmpty() == true) f.delete()
                }
            }
        }
        return Result(files, bytes)
    }
}
