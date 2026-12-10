package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateRepositoryTest {
    private val tag = "v1.10.2"

    private fun release(): JSONObject {
        val release = OfficialUpdate(tag, 20_000_000, "2026-12-10", "Test notes")
        fun asset(name: String, url: String, size: Long) = JSONObject()
            .put("name", name).put("state", "uploaded").put("browser_download_url", url).put("size", size)
        return JSONObject().put("draft", false).put("prerelease", false).put("tag_name", tag)
            .put("html_url", release.releaseUrl).put("published_at", "2026-12-10T00:00:00Z").put("body", release.notes)
            .put("assets", JSONArray().put(asset(release.apkName, release.apkUrl, release.size))
                .put(asset("SHA256SUMS.txt", release.checksumUrl, 86)))
    }

    @Test fun stableVersionsUseNumericOrdering() {
        assertTrue(requireNotNull(StableVersion.parse("1.10.0")) > requireNotNull(StableVersion.parse("1.9.9")))
        assertEquals(null, StableVersion.parse("1.10.2-beta"))
        assertEquals(null, StableVersion.parse("1.01.2"))
        assertEquals(tag, parseOfficialUpdate(release()).tag)
    }

    @Test fun rejectsPrereleasesAndWrongAssetHost() {
        assertThrows(IllegalStateException::class.java) { parseOfficialUpdate(release().put("prerelease", true)) }
        val wrongHost = release()
        wrongHost.getJSONArray("assets").getJSONObject(0).put("browser_download_url", "https://example.invalid/update.apk")
        assertThrows(IllegalStateException::class.java) { parseOfficialUpdate(wrongHost) }
    }

    @Test fun requiresOneExactChecksumEntry() {
        val valid = "a".repeat(64)
        val line = "$valid  WearCast-$tag.apk"
        assertEquals(valid, checksumForAsset(line, "WearCast-$tag.apk"))
        assertThrows(IllegalStateException::class.java) { checksumForAsset("$line\n$line", "WearCast-$tag.apk") }
        assertThrows(IllegalStateException::class.java) { checksumForAsset(line, "WearCast-v1.4.0.apk") }
    }

    @Test fun aPartialTransferMustMatchTheExactOfficialByteRange() {
        val expected = DownloadRange(4096, 8192)
        assertTrue(expected.accepts("bytes 4096-8191/8192"))
        assertFalse(expected.accepts("bytes 4095-8191/8192"))
        assertFalse(expected.accepts("bytes 4096-8190/8192"))
        assertFalse(expected.accepts("bytes 4096-8191/9000"))
        assertFalse(expected.accepts(null))
        assertThrows(IllegalArgumentException::class.java) { DownloadRange(8192, 8192) }
    }
}
