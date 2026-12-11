package com.nuvio.tv.updater

import com.nuvio.tv.data.remote.dto.GitHubAssetDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AbiSelectorLiteTest {

    private fun asset(name: String) = GitHubAssetDto(name = name, browserDownloadUrl = "https://example.invalid/$name")

    private val release = listOf(
        asset("NuvioPlusIPTV-1.1.2-stable.3-arm64-v8a-release.apk"),
        asset("NuvioPlusIPTV-1.1.2-stable.3-armeabi-v7a-release.apk"),
        asset("NuvioPlusIPTV-1.1.2-stable.3-universal-release.apk"),
        asset("NuvioPlusIPTV-1.1.2-stable.3-lite.apk"),
    )

    @Test
    fun `lite build picks the lite APK`() {
        assertEquals("NuvioPlusIPTV-1.1.2-stable.3-lite.apk", AbiSelector.chooseBestApkAsset(release, lite = true)?.name)
    }

    @Test
    fun `lite build offers nothing when the release has no lite APK`() {
        assertNull(AbiSelector.chooseBestApkAsset(release.filterNot { it.name.contains("lite") }, lite = true))
    }

    @Test
    fun `normal build never picks the lite APK`() {
        val picked = AbiSelector.chooseBestApkAsset(release, lite = false)?.name.orEmpty()
        assert(!picked.contains("lite")) { picked }
        val onlyUniversalAndLite = release.filter { it.name.contains("universal") || it.name.contains("lite") }
        assertEquals(
            "NuvioPlusIPTV-1.1.2-stable.3-universal-release.apk",
            AbiSelector.chooseBestApkAsset(onlyUniversalAndLite.reversed(), lite = false)?.name,
        )
    }

    @Test
    fun `words that merely contain lite are not lite builds`() {
        val satellite = listOf(asset("NuvioPlusIPTV-satellite-universal-release.apk"))
        assertNull(AbiSelector.chooseBestApkAsset(satellite, lite = true))
    }
}
