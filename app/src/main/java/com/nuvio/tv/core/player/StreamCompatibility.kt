package com.nuvio.tv.core.player

import com.nuvio.tv.domain.model.Stream

/**
 * Lite: how likely a stream is to play smoothly on a low-powered stick (Fire TV Stick, older
 * Amlogic, onn), judged from what the add-on says about it (name, title, description, file name,
 * size). Higher is better. Auto-play in Lite picks the playable stream with the best score; ties
 * keep the add-on's own order.
 *
 * Good: 1080p or 720p, SDR, H.264, ordinary audio (AAC, AC3, EAC3), a sensible file size.
 * Bad: 4K, Dolby Vision, HDR, AV1, 10-bit HEVC, remuxes and disc images, lossless audio
 * (TrueHD, DTS-HD), 3D, very large files. Nothing is excluded: a 4K stream still plays when
 * there's nothing else.
 */
object StreamCompatibility {

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    // Word edges that also treat '.', '_', '-', '[' and the like as separators (release names).
    private const val B = "(?<![a-z0-9])"
    private const val E = "(?![a-z0-9])"

    private val res2160 = rx("${B}(2160p?|4k|uhd)$E")
    private val res1440 = rx("${B}1440p?$E")
    private val res1080 = rx("${B}(1080[pi]?|fhd)$E")
    private val res720 = rx("${B}720p?$E")
    private val resSd = rx("${B}(480p?|576p?|360p?|sd|dvdrip)$E")

    private val dolbyVision = rx("${B}(dv|dovi|dolby[ ._-]?vision)$E")
    private val hdr = rx("${B}(hdr|hdr10|hdr10\\+|hdr10plus|hlg)$E")
    private val av1 = rx("${B}av1$E")
    private val vp9 = rx("${B}vp9$E")
    private val hevc = rx("${B}(hevc|x265|h[ .]?265)$E")
    private val tenBit = rx("${B}(10[ ._-]?bit|hi10p?)$E")
    private val avc = rx("${B}(avc|x264|h[ .]?264)$E")

    private val remux = rx("${B}remux$E")
    private val discImage = rx("${B}(iso|bdmv|bd50|bd25|complete[ ._-]?bluray|full[ ._-]?bluray)$E")
    private val threeD = rx("${B}(3d|sbs|h[ ._-]?sbs|half[ ._-]?ou)$E")

    private val losslessAudio = rx("${B}(truehd|atmos|dts[ ._-]?hd|dts[ ._-]?ma|dts[ ._-]?x|lpcm|flac)$E")
    private val dts = rx("${B}dts$E")
    // A channel count can follow straight on: "DDP5.1", "AAC2.0", "DD+7.1".
    private val commonAudio = rx("${B}(aac|ac3|eac3|e[ ._-]?ac[ ._-]?3|dd\\+?|ddp|dolby[ ._-]?digital|mp3|opus)([ ._]?[1-7][ ._][01])?$E")

    private val sizeInText = rx("([0-9]+(?:[.,][0-9]+)?)\\s*(gb|gib|mb|mib)$E")

    fun score(stream: Stream): Int {
        val text = buildString {
            append(stream.name.orEmpty()).append(' ')
            append(stream.title.orEmpty()).append(' ')
            append(stream.description.orEmpty()).append(' ')
            append(stream.quality.orEmpty()).append(' ')
            append(stream.behaviorHints?.filename.orEmpty())
        }
        return score(text, stream.behaviorHints?.videoSize)
    }

    /** The score for a stream's descriptive text and its size in bytes (if known). */
    fun score(text: String, sizeBytes: Long? = null): Int {
        var s = 0

        s += when {
            res2160.containsMatchIn(text) -> -40
            res1440.containsMatchIn(text) -> -15
            res1080.containsMatchIn(text) -> 30
            res720.containsMatchIn(text) -> 25
            resSd.containsMatchIn(text) -> 5
            else -> 10 // unknown: often a 1080p web stream
        }

        if (dolbyVision.containsMatchIn(text)) s -= 50
        else if (hdr.containsMatchIn(text)) s -= 25

        when {
            av1.containsMatchIn(text) -> s -= 60
            vp9.containsMatchIn(text) -> s -= 10
            hevc.containsMatchIn(text) -> s -= if (tenBit.containsMatchIn(text)) 15 else 5
            avc.containsMatchIn(text) -> s += 20
        }
        if (tenBit.containsMatchIn(text) && !hevc.containsMatchIn(text)) s -= 10

        if (discImage.containsMatchIn(text)) s -= 60
        else if (remux.containsMatchIn(text)) s -= 30
        if (threeD.containsMatchIn(text)) s -= 40

        when {
            losslessAudio.containsMatchIn(text) -> s -= 15
            dts.containsMatchIn(text) -> s -= 8
            commonAudio.containsMatchIn(text) -> s += 5
        }

        val gb = (sizeBytes?.takeIf { it > 0 }?.let { it / 1_073_741_824.0 }) ?: sizeGbFromText(text)
        if (gb != null) {
            s -= when {
                gb > 30 -> 50
                gb > 15 -> 25
                gb > 8 -> 10
                else -> 0
            }
        }
        return s
    }

    /** The largest size written in the text, in GB ("12.3 GB", "850 MB"), or null. */
    private fun sizeGbFromText(text: String): Double? =
        sizeInText.findAll(text).mapNotNull { m ->
            val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
            if (m.groupValues[2].lowercase().startsWith("g")) n else n / 1024.0
        }.maxOrNull()

    /** The best-scoring stream; among equals, the earliest (the add-on's own order). */
    fun mostCompatible(streams: List<Stream>): Stream? {
        var best: Stream? = null
        var bestScore = Int.MIN_VALUE
        for (stream in streams) {
            val s = score(stream)
            if (s > bestScore) {
                best = stream
                bestScore = s
            }
        }
        return best
    }
}
