package com.nuvio.tv.core.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.TimeUnit

class CacheJanitorTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val now = 1_800_000_000_000L
    private val old = now - TimeUnit.DAYS.toMillis(8)
    private val recent = now - TimeUnit.DAYS.toMillis(2)

    private fun file(path: String, modified: Long): File =
        File(tmp.root, path).apply {
            parentFile?.mkdirs()
            writeText("x".repeat(10))
            setLastModified(modified)
        }

    @Test
    fun `deletes files older than 7 days and keeps newer ones`() {
        val oldPoster = file("image_cache/abc.1", old)
        val newPoster = file("image_cache/def.1", recent)
        val oldSubtitle = file("subtitles/a.srt", old)

        val result = CacheJanitor.clean(tmp.root, now)

        assertFalse(oldPoster.exists())
        assertFalse(oldSubtitle.exists())
        assertTrue(newPoster.exists())
        assertEquals(2, result.files)
        assertEquals(20L, result.bytes)
    }

    @Test
    fun `keeps cache journals and the caches that clean themselves`() {
        val journal = file("image_cache/journal", old)
        val vod = file("nuvio_vod_cache/0.v3.exo", old)
        val vodStale = file("nuvio_vod_cache_stale_1/0.v3.exo", old)
        val timeshift = file("timeshift/123/seg.ts", old)

        CacheJanitor.clean(tmp.root, now)

        assertTrue(journal.exists())
        assertTrue(vod.exists())
        assertTrue(vodStale.exists())
        assertTrue(timeshift.exists())
    }

    @Test
    fun `removes folders left empty but keeps the cache folders themselves`() {
        file("member_profile_avatars/old/a.png", old)
        file("addon_http_cache/x.0", old)

        CacheJanitor.clean(tmp.root, now)

        assertFalse(File(tmp.root, "member_profile_avatars/old").exists())
        assertTrue(File(tmp.root, "member_profile_avatars").isDirectory)
        assertTrue(File(tmp.root, "addon_http_cache").isDirectory)
    }
}
