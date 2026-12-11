package com.nuvio.tv.updater

import android.os.Build
import com.nuvio.tv.core.build.LiteMode
import com.nuvio.tv.data.remote.dto.GitHubAssetDto

internal object AbiSelector {

    private val knownAbis = listOf(
        "arm64-v8a",
        "armeabi-v7a",
        "x86_64",
        "x86"
    )

    fun chooseBestApkAsset(assets: List<GitHubAssetDto>): GitHubAssetDto? =
        chooseBestApkAsset(assets, lite = LiteMode.enabled)

    /**
     * Lite builds update only to the release's Lite APK (no update if it has none, rather than
     * turning a 1 GB stick's app into the full one). Normal builds never pick the Lite APK.
     */
    fun chooseBestApkAsset(assets: List<GitHubAssetDto>, lite: Boolean): GitHubAssetDto? {
        val allApks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (lite) return allApks.firstOrNull { isLiteAsset(it.name) }
        val apkAssets = allApks.filterNot { isLiteAsset(it.name) }
        if (apkAssets.isEmpty()) return null
        if (apkAssets.size == 1) return apkAssets.first()

        val supported = Build.SUPPORTED_ABIS?.toList().orEmpty()

        // Prefer exact ABI match (in device preference order)
        for (abi in supported) {
            val candidate = apkAssets.firstOrNull { it.name.contains(abi, ignoreCase = true) }
            if (candidate != null) return candidate
        }

        // Fallback to a universal APK if present
        val universal = apkAssets.firstOrNull {
            val n = it.name.lowercase()
            n.contains("universal") || n.contains("all") || n.contains("universal-release")
        }
        if (universal != null) return universal

        // If we can at least avoid wrong-ABI picks, prefer APKs that don't mention a known ABI.
        val noAbiMention = apkAssets.firstOrNull { asset ->
            knownAbis.none { abi -> asset.name.contains(abi, ignoreCase = true) }
        }
        return noAbiMention ?: apkAssets.first()
    }

    private fun isLiteAsset(name: String): Boolean =
        Regex("(^|[-_. ])lite([-_. ]|$)", RegexOption.IGNORE_CASE).containsMatchIn(name)
}
