package com.nuvio.tv.core.player

import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.StreamBehaviorHints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamCompatibilityTest {

    private fun score(text: String, size: Long? = null) = StreamCompatibility.score(text, size)

    private val uhdRemux = "4k DV | HDR\nThe.Movie.2023.2160p.UHD.BluRay.REMUX.DV.HDR.HEVC.TrueHD.Atmos.7.1 💾 58.3 GB"
    private val uhdWeb = "4k HDR\nThe.Movie.2023.2160p.WEB-DL.DDP5.1.HDR.H.265 💾 15.2 GB"
    private val fhdAvc = "1080p\nThe.Movie.2023.1080p.WEB-DL.DDP5.1.H.264 💾 5.4 GB"
    private val fhdHevc10 = "1080p\nThe.Movie.2023.1080p.BluRay.x265.10bit.AAC5.1 💾 3.1 GB"
    private val hdAvc = "720p\nThe.Movie.2023.720p.WEBRip.x264.AAC 💾 1.2 GB"
    private val fhdRemux = "1080p\nThe.Movie.2023.1080p.BluRay.REMUX.AVC.DTS-HD.MA.5.1 💾 28 GB"
    private val fhdAv1 = "The.Movie.2023.1080p.AV1.Opus 1.1 GB"

    @Test
    fun `1080p H264 beats everything heavier`() {
        val best = score(fhdAvc)
        listOf(uhdRemux, uhdWeb, fhdHevc10, fhdRemux, fhdAv1).forEach { other ->
            assertTrue("$other should score below 1080p H.264", score(other) < best)
        }
    }

    @Test
    fun `4K Dolby Vision remux is the least compatible`() {
        val worst = score(uhdRemux)
        listOf(uhdWeb, fhdAvc, fhdHevc10, hdAvc, fhdRemux, fhdAv1).forEach { other ->
            assertTrue("$other should score above the 4K DV remux", score(other) > worst)
        }
    }

    @Test
    fun `720p H264 beats 1080p 10-bit HEVC and AV1`() {
        assertTrue(score(hdAvc) > score(fhdHevc10))
        assertTrue(score(hdAvc) > score(fhdAv1))
    }

    @Test
    fun `audio with a channel count still counts as ordinary audio`() {
        assertEquals(score("1080p x264") + 5, score("1080p x264 DDP5.1"))
        assertEquals(score("1080p x264") + 5, score("1080p x264 AAC2.0"))
    }

    @Test
    fun `DTS-HD is not taken for 720p`() {
        assertEquals(score("Movie") - 15, score("Movie DTS-HD"))
    }

    @Test
    fun `size from the stream's byte count counts too`() {
        val gb = 1_073_741_824L
        assertTrue(score("1080p x264", 40 * gb) < score("1080p x264", 4 * gb))
    }

    @Test
    fun `mostCompatible picks the best and keeps add-on order on ties`() {
        val a = stream("1080p WEB-DL H.264 AAC")
        val b = stream("2160p HDR HEVC")
        val c = stream("1080p WEB-DL H.264 AAC (mirror)")
        assertEquals(a, StreamCompatibility.mostCompatible(listOf(b, a, c)))
        assertEquals(b, StreamCompatibility.mostCompatible(listOf(b)))
        assertNull(StreamCompatibility.mostCompatible(emptyList()))
    }

    private fun stream(name: String): Stream = Stream(
        name = name,
        title = null,
        description = null,
        url = "https://example.com/${name.hashCode()}.mkv",
        ytId = null,
        infoHash = null,
        fileIdx = null,
        externalUrl = null,
        behaviorHints = StreamBehaviorHints(
            notWebReady = null,
            bingeGroup = null,
            countryWhitelist = null,
            proxyHeaders = null
        ),
        addonName = "Addon",
        addonLogo = null
    )
}
