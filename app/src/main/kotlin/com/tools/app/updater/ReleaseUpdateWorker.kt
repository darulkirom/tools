package com.tools.app.updater

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tools.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ReleaseUpdateWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val connection = try {
            URL(RELEASES_API).openConnection() as HttpURLConnection
        } catch (_: Exception) {
            return@withContext Result.retry()
        }
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "Tools-Android-Updater")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@withContext if (responseCode == 404) Result.success() else Result.retry()
            }
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            if (release.optBoolean("draft", true) || release.optBoolean("prerelease", true)) {
                return@withContext Result.success()
            }
            val version = release.optString("tag_name").removePrefix("v")
            if (!isNewer(version, BuildConfig.VERSION_NAME)) return@withContext Result.success()

            val assets = release.optJSONArray("assets") ?: return@withContext Result.success()
            val releaseAssets = (0 until assets.length()).map { assets.getJSONObject(it) }
            val apk = releaseAssets.firstOrNull {
                it.optString("name").matches(Regex("""Tools-.+\.apk"""))
            } ?: return@withContext Result.success()
            val checksum = releaseAssets.firstOrNull {
                it.optString("name").endsWith(".apk.sha256")
            } ?: return@withContext Result.success()
            val apkUrl = apk.optString("browser_download_url")
            val checksumUrl = checksum.optString("browser_download_url")
            val prefs = applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            prefs.edit()
                .putString("latest_tag", version)
                .putString("latest_apk_url", apkUrl)
                .putString("latest_checksum_url", checksumUrl)
                .putString("latest_release_url", release.optString("html_url"))
                .putString("latest_release_body", release.optString("body"))
                .apply()

            val downloadedApk = UpdateApkDownloader.downloadAndVerify(
                applicationContext,
                version,
                apkUrl,
                checksumUrl,
            )
            prefs.edit()
                .putString(DOWNLOADED_TAG, version)
                .putString(DOWNLOADED_APK_PATH, downloadedApk.absolutePath)
                .putLong("last_checked_at", System.currentTimeMillis())
                .apply()
            if (prefs.getString(LAST_NOTIFIED_TAG, null) != version) {
                val notified = UpdateNotifications.showAvailable(
                    applicationContext, version, release.optString("html_url"),
                )
                if (notified) prefs.edit().putString(LAST_NOTIFIED_TAG, version).apply()
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        } finally {
            connection.disconnect()
        }
    }

    private fun isNewer(remote: String, local: String): Boolean {
        val remoteParts = remote.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val localParts = local.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        for (index in 0 until maxOf(remoteParts.size, localParts.size)) {
            val difference = (remoteParts.getOrNull(index) ?: 0) - (localParts.getOrNull(index) ?: 0)
            if (difference != 0) return difference > 0
        }
        return false
    }

    private companion object {
        const val RELEASES_API = "https://api.github.com/repos/darulkirom/tools/releases/latest"
        const val PREFERENCES = "release_updates"
        const val LAST_NOTIFIED_TAG = "last_notified_tag"
        const val DOWNLOADED_TAG = "downloaded_tag"
        const val DOWNLOADED_APK_PATH = "downloaded_apk_path"
    }
}
