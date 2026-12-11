package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class UpdateReleaseInfo(
    val tagName: String,
    val title: String,
    val body: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val publishedAt: String
)

sealed class AppUpdateState {
    data object Idle : AppUpdateState()
    data object Checking : AppUpdateState()
    data class UpToDate(val currentVersion: String, val latestTag: String) : AppUpdateState()
    data class UpdateAvailable(val release: UpdateReleaseInfo) : AppUpdateState()
    data class Downloading(val release: UpdateReleaseInfo, val progress: Float) : AppUpdateState()
    data class ReadyToInstall(val release: UpdateReleaseInfo, val apkFile: File) : AppUpdateState()
    data class Error(val message: String) : AppUpdateState()
}

/**
 * Pure semantic / alpha-tag comparator (unit-tested in CI).
 */
object ReleaseVersionComparator {
    private val ALPHA_REGEX = Regex("""alpha[_-]?(\d+)\.(\d+)""", RegexOption.IGNORE_CASE)
    private val SEMVER_REGEX = Regex("""(\d+)\.(\d+)(?:\.(\d+))?""")

    private data class VersionKey(val track: Int, val major: Int, val minor: Int, val patch: Int) : Comparable<VersionKey> {
        override fun compareTo(other: VersionKey): Int {
            if (track != other.track) return track.compareTo(other.track)
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            return patch.compareTo(other.patch)
        }
    }

    private fun parse(raw: String): VersionKey {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        ALPHA_REGEX.find(cleaned)?.let { m ->
            return VersionKey(
                track = 2,
                major = m.groupValues[1].toIntOrNull() ?: 0,
                minor = m.groupValues[2].toIntOrNull() ?: 0,
                patch = 0
            )
        }
        if (cleaned.contains("alpha", ignoreCase = true)) {
            SEMVER_REGEX.find(cleaned)?.let { m ->
                val maj = m.groupValues[1].toIntOrNull() ?: 0
                val min = m.groupValues[2].toIntOrNull() ?: 0
                val pat = m.groupValues[3].toIntOrNull() ?: 0
                // Normalize "1.0.0-alpha" -> track=2, major=1, minor=0 (matches alpha_1.00)
                // Normalize "1.0.1-alpha" -> track=2, major=1, minor=1 (matches alpha_1.01)
                return VersionKey(track = 2, major = maj, minor = min * 10 + pat, patch = 0)
            }
        }
        SEMVER_REGEX.find(cleaned)?.let { m ->
            return VersionKey(
                track = 1,
                major = m.groupValues[1].toIntOrNull() ?: 0,
                minor = m.groupValues[2].toIntOrNull() ?: 0,
                patch = m.groupValues[3].toIntOrNull() ?: 0
            )
        }
        val single = Regex("""(\d+)""").find(cleaned)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return VersionKey(track = 0, major = single, minor = 0, patch = 0)
    }

    fun isNewerRelease(currentVersionName: String, candidateTag: String): Boolean {
        if (currentVersionName.equals(candidateTag, ignoreCase = true)) return false
        return parse(candidateTag) > parse(currentVersionName)
    }
}

/**
 * In-App GitHub Releases Updater.
 * Checks https://api.github.com/repos/delta0228/Alerts/releases, downloads the newest APK,
 * and launches Android package installer via FileProvider.
 */
class AppUpdateManager(
    private val owner: String = "delta0228",
    private val repo: String = "Alerts"
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun checkLatestRelease(): Result<UpdateReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$owner/$repo/releases?per_page=10")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "STOCKY-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("GitHub API 응답 오류 (HTTP ${resp.code})")
                }
                val body = resp.body?.string().orEmpty()
                val releases = JSONArray(body)
                var best: UpdateReleaseInfo? = null
                for (i in 0 until releases.length()) {
                    val obj = releases.getJSONObject(i)
                    if (obj.optBoolean("draft", false)) continue
                    val tag = obj.optString("tag_name", "")
                    val assets = obj.optJSONArray("assets") ?: continue
                    var apkAssetName = ""
                    var apkUrl = ""
                    var apkSize = 0L
                    for (j in 0 until assets.length()) {
                        val a = assets.getJSONObject(j)
                        val name = a.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkAssetName = name
                            apkUrl = a.optString("browser_download_url", "")
                            apkSize = a.optLong("size", 0L)
                            break
                        }
                    }
                    if (apkUrl.isNotBlank()) {
                        val candidate = UpdateReleaseInfo(
                            tagName = tag,
                            title = obj.optString("name", tag),
                            body = obj.optString("body", ""),
                            apkName = apkAssetName,
                            apkDownloadUrl = apkUrl,
                            apkSizeBytes = apkSize,
                            publishedAt = obj.optString("published_at", "")
                        )
                        if (best == null || ReleaseVersionComparator.isNewerRelease(best.tagName, candidate.tagName)) {
                            best = candidate
                        }
                    }
                }
                best
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: UpdateReleaseInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val safeName = release.apkName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
            val outFile = File(updatesDir, safeName)

            val req = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("User-Agent", "STOCKY-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("APK 다운로드 실패 (HTTP ${resp.code})")
                }
                val body = resp.body ?: error("빈 APK 응답")
                val total = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes
                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }
            onProgress(1f)
            outFile
        }
    }

    companion object {
        fun canInstallPackages(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.packageManager.canRequestPackageInstalls()
            } else {
                true
            }
        }

        fun createUnknownSourcesSettingsIntent(context: Context): Intent {
            return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        fun createInstallApkIntent(context: Context, apkFile: File): Intent {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
