package com.wearcast.app

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import org.json.JSONObject

internal const val OFFICIAL_RELEASES = "https://github.com/roshanravan/WearCast/releases"
private const val LATEST = "https://api.github.com/repos/roshanravan/WearCast/releases/latest"
private const val PRODUCTION_CERT = "478fc00b79722cd9bf2d1d06b352c866aadae11678c5f650de5b82679b1243cb"
private const val MAX_APK_BYTES = 100L * 1024 * 1024
private val updateTransferLock = Any()
private val checksumPattern = Regex("([a-fA-F0-9]{64})\\s+\\*?([^\\s]+)")

internal data class StableVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<StableVersion> {
    override fun compareTo(other: StableVersion) =
        compareValuesBy(this, other, StableVersion::major, StableVersion::minor, StableVersion::patch)

    companion object {
        fun parse(text: String): StableVersion? {
            val parts = Regex("(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})")
                .matchEntire(text)?.groupValues ?: return null
            return StableVersion(parts[1].toInt(), parts[2].toInt(), parts[3].toInt())
        }
    }
}

internal data class OfficialUpdate(val tag: String, val size: Long, val date: String, val notes: String) {
    val version = tag.removePrefix("v")
    val apkName = "WearCast-$tag.apk"
    val releaseUrl = "$OFFICIAL_RELEASES/tag/$tag"
    val apkUrl = "$OFFICIAL_RELEASES/download/$tag/$apkName"
    val checksumUrl = "$OFFICIAL_RELEASES/download/$tag/SHA256SUMS.txt"
}

internal fun parseOfficialUpdate(root: JSONObject): OfficialUpdate {
    check(!root.getBoolean("draft") && !root.getBoolean("prerelease")) { "Release is outside the Stable channel." }
    val tag = root.getString("tag_name")
    check(tag.startsWith('v') && StableVersion.parse(tag.drop(1)) != null) { "Unexpected release version." }
    val candidate = OfficialUpdate(tag, 0, root.getString("published_at").take(10), root.optString("body").take(8_000))
    check(root.getString("html_url") == candidate.releaseUrl) { "Unexpected release repository." }
    val assets = root.getJSONArray("assets")
    fun assetSize(name: String, url: String): Long {
        val matches = (0 until assets.length()).map(assets::getJSONObject).filter { it.optString("name") == name }
        val asset = matches.singleOrNull() ?: error("Expected release asset $name is missing.")
        check(asset.getString("browser_download_url") == url && asset.getString("state") == "uploaded") { "Unexpected release asset." }
        return asset.getLong("size")
    }
    check(assetSize("SHA256SUMS.txt", candidate.checksumUrl) in 1..16_384) { "Unexpected checksum asset size." }
    val bytes = assetSize(candidate.apkName, candidate.apkUrl)
    check(bytes in 1..MAX_APK_BYTES) { "Unexpected update size." }
    return candidate.copy(size = bytes)
}

internal fun checksumForAsset(checksums: String, filename: String): String =
    checksums.lineSequence().mapNotNull { checksumPattern.matchEntire(it.trim()) }
        .filter { it.groupValues[2] == filename }.map { it.groupValues[1].lowercase(java.util.Locale.ROOT) }
        .singleOrNull() ?: error("The published checksum is missing or ambiguous.")

internal enum class UpdateEvent(val label: String) {
    VERIFIED("APK verified"), INSTALLER_OPENED("Sent to Android installer"), INSTALLED("Version installed")
}

internal data class UpdateHistoryEntry(val version: String, val event: UpdateEvent, val at: Long)

private val updateHistoryLock = Any()

internal class AppUpdateRepository(context: Context) {
    private val app = context.applicationContext
    private val manager = app.packageManager
    private val prefs = app.getSharedPreferences("app_updates", Context.MODE_PRIVATE)
    private val folder = File(app.filesDir, "app-updates")
    val installedVersion: String get() = manager.getPackageInfo(app.packageName, 0).versionName.orEmpty()
    val lastChecked: Long get() = prefs.getLong("lastChecked", 0L)

    private fun readHistory(): List<UpdateHistoryEntry> = runCatching {
        val rows = org.json.JSONArray(prefs.getString("history", "[]"))
        (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            UpdateHistoryEntry(row.getString("version"), UpdateEvent.valueOf(row.getString("event")), row.getLong("at"))
        }
    }.getOrDefault(emptyList())

    private fun recordEvent(version: String, event: UpdateEvent) = synchronized(updateHistoryLock) {
        val entries = readHistory()
        if (entries.lastOrNull()?.let { it.version == version && it.event == event } == true) return@synchronized
        val updated = (entries + UpdateHistoryEntry(version, event, System.currentTimeMillis())).takeLast(20)
        val encoded = org.json.JSONArray(updated.map {
            JSONObject().put("version", it.version).put("event", it.event.name).put("at", it.at)
        })
        prefs.edit().putString("history", encoded.toString()).apply()
    }

    fun history(): List<UpdateHistoryEntry> = synchronized(updateHistoryLock) {
        val installed = installedVersion
        val last = readHistory().lastOrNull { it.version == installed }
        if (last?.event == UpdateEvent.INSTALLER_OPENED && canUseGithubInstaller()) {
            recordEvent(installed, UpdateEvent.INSTALLED)
        }
        readHistory().asReversed()
    }

    fun installerOpened(update: OfficialUpdate) = recordEvent(update.version, UpdateEvent.INSTALLER_OPENED)

    fun cachedRelease(): OfficialUpdate? = prefs.getString("release", null)?.let {
        runCatching { parseOfficialUpdate(JSONObject(it)) }.getOrNull()
    }

    fun findVerified(update: OfficialUpdate): File? {
        val file = File(folder, update.apkName)
        return file.takeIf { runCatching { verifyBeforeOpening(it, update) }.isSuccess }
    }

    fun canUseGithubInstaller(): Boolean {
        val source = if (Build.VERSION.SDK_INT >= 30) manager.getInstallSourceInfo(app.packageName).installingPackageName
            else @Suppress("DEPRECATION") manager.getInstallerPackageName(app.packageName)
        return source !in setOf("com.android.vending", "org.fdroid.fdroid", "org.fdroid.basic", "com.sec.android.app.samsungapps") &&
            manager.getPackageInfo(app.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
                ?.apkContentsSigners?.singleOrNull()?.toByteArray()?.let(::sha256) == PRODUCTION_CERT
    }

    fun latest(): OfficialUpdate {
        val release = readHttp(LATEST, allowAssetRedirect = false, etag = prefs.getString("etag", null)) { input, etag, _ ->
            val json = if (input == null) prefs.getString("release", null) ?: error("Cached release is unavailable.")
                else readText(input, 256 * 1024)
            val update = parseOfficialUpdate(JSONObject(json))
            prefs.edit().putString("etag", etag).putString("release", json)
                .putLong("lastChecked", System.currentTimeMillis()).apply()
            update
        }
        return release
    }

    fun download(update: OfficialUpdate, onBytes: (Long) -> Unit): File = synchronized(updateTransferLock) {
        findVerified(update)?.let { return@synchronized it }
        downloadNew(update, onBytes)
    }

    private fun downloadNew(update: OfficialUpdate, onBytes: (Long) -> Unit): File {
        check(canUseGithubInstaller()) { "This installation is not eligible for GitHub APK updates." }
        check(folder.isDirectory || folder.mkdirs()) { "Update storage is unavailable." }
        val apk = File(folder, update.apkName)
        val staging = File(folder, "staging-${update.apkName}")
        val checkpointKey = "partial:${update.tag}"
        val published = readHttp(update.checksumUrl, allowAssetRedirect = true) { input, _, _ ->
            checksumForAsset(readText(checkNotNull(input), 16_384), update.apkName)
        }
        if (prefs.getString(checkpointKey, null) != published || staging.length() > update.size) {
            check(!staging.exists() || staging.delete()) { "Could not reset the incomplete APK." }
        }
        check(prefs.edit().putString(checkpointKey, published).commit())
        folder.listFiles()?.filter { it != staging && it.name.matches(Regex("staging-WearCast-v[0-9]+\\.[0-9]+\\.[0-9]+\\.apk")) }
            ?.forEach { prefs.edit().remove("partial:" + it.name.removePrefix("staging-WearCast-").removeSuffix(".apk")).apply(); it.delete() }
        try {
            val offset = staging.length()
            if (offset < update.size) {
                val range = offset.takeIf { it > 0 }?.let { DownloadRange(it, update.size) }
                check(folder.usableSpace >= update.size - offset + 10L * 1024 * 1024) { "Free some device storage and retry." }
                readHttp(update.apkUrl, allowAssetRedirect = true, range = range) { source, _, append ->
                    if (!append) check(folder.usableSpace + staging.length() >= update.size + 10L * 1024 * 1024) {
                        "Free some device storage and retry."
                    }
                    val input = checkNotNull(source)
                    java.io.FileOutputStream(staging, append).use { output ->
                        val bytes = ByteArray(64 * 1024)
                        var total = if (append) offset else 0
                        onBytes(total)
                        while (true) {
                            val count = input.read(bytes)
                            if (count == -1) break
                            total += count
                            if (total > update.size) throw InvalidResume("Download exceeds the published size.")
                            output.write(bytes, 0, count)
                            onBytes(total)
                        }
                        check(total == update.size) { "Download was interrupted. Retry the update." }
                    }
                }
            }
            try {
                check(staging.length() == update.size && hashFile(staging) == published) {
                    "The APK checksum did not match the official release."
                }
                verifyPackage(staging, update)
            } catch (failure: Exception) {
                staging.delete()
                prefs.edit().remove(checkpointKey).apply()
                throw failure
            }
            // Rename within app-private storage only after complete verification.
            check(staging.renameTo(apk)) { "Could not store the verified APK." }
            prefs.edit().remove(checkpointKey).putString("verified:${update.tag}", published).apply()
            recordEvent(update.version, UpdateEvent.VERIFIED)
            folder.listFiles()?.filter { it != apk && it.name.matches(Regex("WearCast-v[0-9]+\\.[0-9]+\\.[0-9]+\\.apk")) }
                ?.forEach { it.delete() }
            return apk
        } catch (failure: InvalidResume) {
            staging.delete()
            prefs.edit().remove(checkpointKey).apply()
            throw failure
        }
    }

    fun verifyBeforeOpening(file: File, update: OfficialUpdate) {
        check(canUseGithubInstaller() && file.canonicalFile == File(folder, update.apkName).canonicalFile) { "Invalid update file." }
        check(file.length() == update.size) { "The downloaded APK size changed." }
        check(hashFile(file) == prefs.getString("verified:${update.tag}", null)) { "The downloaded APK has not been verified." }
        verifyPackage(file, update)
    }

    private fun verifyPackage(file: File, update: OfficialUpdate) {
        val installed = manager.getPackageInfo(app.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val archive = manager.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            ?: error("Android could not read the downloaded APK.")
        val sdk = archive.applicationInfo ?: error("Android SDK requirements could not be read.")
        check(archive.packageName == "com.wearcast.app" && archive.packageName == installed.packageName) { "Unexpected APK package name." }
        check(archive.versionName == update.version && archive.longVersionCode > installed.longVersionCode) { "APK version is unexpected or would downgrade WearCast." }
        check(sdk.minSdkVersion <= Build.VERSION.SDK_INT) { "This update requires a newer Android version." }
        val signer = archive.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.let(::sha256)
        check(signer == PRODUCTION_CERT &&
            signer == installed.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.let(::sha256)) {
            "The APK signing certificate does not match the official installed app."
        }
    }
}

private fun readText(input: InputStream, maxBytes: Int): String {
    val output = java.io.ByteArrayOutputStream()
    val bytes = ByteArray(8192)
    while (true) {
        val count = input.read(bytes)
        if (count == -1) return output.toString(Charsets.UTF_8.name())
        check(output.size() <= maxBytes - count) { "Release metadata exceeds the expected size." }
        output.write(bytes, 0, count)
    }
}

private fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).toHex()
private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }

private fun hashFile(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val bytes = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(bytes)
            if (count < 0) break
            digest.update(bytes, 0, count)
        }
    }
    return digest.digest().toHex()
}

private class InvalidResume(message: String) : IllegalStateException(message)

internal data class DownloadRange(val offset: Long, val size: Long) {
    init { require(offset in 1 until size) }
    fun accepts(header: String?) = header?.trim() == "bytes $offset-${size - 1}/$size"
}

private fun <T> readHttp(url: String, allowAssetRedirect: Boolean, etag: String? = null,
    range: DownloadRange? = null, result: (InputStream?, String?, Boolean) -> T): T {
    var target = URL(url)
    val allowed = if (allowAssetRedirect) setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")
        else setOf("api.github.com")
    repeat(5) {
        check(target.protocol == "https" && target.host in allowed && target.userInfo == null &&
            target.port in setOf(-1, 443)) { "Unexpected update server." }
        val connection = (target.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("User-Agent", "WearCast Android update manager")
            if (etag != null) setRequestProperty("If-None-Match", etag)
            if (range != null) {
                setRequestProperty("Range", "bytes=${range.offset}-")
                setRequestProperty("Accept-Encoding", "identity")
            }
        }
        try {
            when (val status = connection.responseCode) {
                200 -> return connection.inputStream.use { result(it, connection.getHeaderField("ETag"), false) }
                206 -> {
                    if (range?.accepts(connection.getHeaderField("Content-Range")) != true) {
                        throw InvalidResume("GitHub returned an unexpected download range. Retry from the beginning.")
                    }
                    return connection.inputStream.use { result(it, connection.getHeaderField("ETag"), true) }
                }
                304 -> return result(null, etag, false)
                301, 302, 303, 307, 308 -> {
                    check(allowAssetRedirect) { "Unexpected release metadata redirect." }
                    target = URL(target, connection.getHeaderField("Location") ?: error("Update redirect is incomplete."))
                }
                403, 429 -> error("GitHub is limiting update requests. Try again later.")
                416 -> throw InvalidResume("This download range is no longer available. Retry from the beginning.")
                else -> error("GitHub update service returned HTTP $status.")
            }
        } finally {
            connection.disconnect()
        }
    }
    error("Too many update server redirects.")
}
