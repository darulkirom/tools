package com.tools.app.updater

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tools.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.DateFormat
import java.util.Date

data class UpdateUiState(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val version: String? = null,
    val notes: String = "",
    val message: String = "Belum diperiksa.",
    val downloaded: Boolean = false,
)

class UpdateViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences(PREFERENCES, 0)
    private val mutable = MutableStateFlow(saved())
    val state = mutable.asStateFlow()

    private fun saved(): UpdateUiState {
        val version = prefs.getString("latest_tag", null)?.takeIf {
            isNewer(it, BuildConfig.VERSION_NAME)
        }
        val downloadedFile = prefs.getString(DOWNLOADED_APK_PATH, null)?.let(::File)
        val downloaded = version != null &&
            prefs.getString(DOWNLOADED_TAG, null) == version &&
            downloadedFile?.isFile == true
        val lastChecked = prefs.getLong("last_checked_at", 0L)
        val message = when {
            downloaded -> "Versi $version sudah diunduh dan siap dipasang."
            lastChecked == 0L -> "Belum diperiksa."
            else -> "Terakhir diperiksa: " +
                DateFormat.getDateTimeInstance().format(Date(lastChecked))
        }
        return UpdateUiState(
            version = version,
            notes = prefs.getString("latest_release_body", "").orEmpty(),
            message = message,
            downloaded = downloaded,
        )
    }

    fun refresh() {
        mutable.value = saved()
    }

    fun check() {
        if (mutable.value.checking || mutable.value.downloading) return
        mutable.value = mutable.value.copy(checking = true, message = "Memeriksa GitHub Releases…")
        viewModelScope.launch {
            try {
                mutable.value = withContext(Dispatchers.IO) { checkLatest() }
            } catch (error: Exception) {
                mutable.value = mutable.value.copy(
                    checking = false,
                    message = error.message ?: "Pemeriksaan gagal.",
                )
            }
        }
    }

    private fun checkLatest(): UpdateUiState {
        val connection = URL(API).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "Tools-Android-Updater")
            check(connection.responseCode in 200..299) {
                "GitHub mengembalikan HTTP ${connection.responseCode}."
            }
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            check(!release.optBoolean("draft", true) && !release.optBoolean("prerelease", true)) {
                "Belum ada rilis stabil."
            }
            val version = release.optString("tag_name").removePrefix("v")
            prefs.edit().putLong("last_checked_at", System.currentTimeMillis()).apply()
            if (!isNewer(version, BuildConfig.VERSION_NAME)) {
                return UpdateUiState(message = "Aplikasi sudah versi terbaru (${BuildConfig.VERSION_NAME}).")
            }

            val assets = release.getJSONArray("assets")
            val releaseAssets = (0 until assets.length()).map { assets.getJSONObject(it) }
            val apk = releaseAssets.firstOrNull {
                it.optString("name").matches(Regex("""Tools-.+\.apk"""))
            } ?: error("APK tidak ditemukan.")
            val checksum = releaseAssets.firstOrNull {
                it.optString("name").endsWith(".apk.sha256")
            } ?: error("Checksum SHA-256 tidak tersedia.")
            val apkUrl = apk.getString("browser_download_url")
            val checksumUrl = checksum.getString("browser_download_url")

            prefs.edit()
                .putString("latest_tag", version)
                .putString("latest_apk_url", apkUrl)
                .putString("latest_checksum_url", checksumUrl)
                .putString("latest_release_url", release.optString("html_url"))
                .putString("latest_release_body", release.optString("body"))
                .apply()
            val downloadedApk = UpdateApkDownloader.downloadAndVerify(
                getApplication<Application>(),
                version,
                apkUrl,
                checksumUrl,
            )
            saveDownloadedApk(version, downloadedApk)
            prefs.edit().putString(LAST_NOTIFIED_TAG, version).apply()
            return UpdateUiState(
                version = version,
                notes = release.optString("body"),
                message = "Versi $version sudah diunduh dan siap dipasang.",
                downloaded = true,
            )
        } finally {
            connection.disconnect()
        }
    }

    fun download() {
        if (mutable.value.downloading || mutable.value.checking) return
        val version = mutable.value.version ?: return
        if (mutable.value.downloaded) {
            installDownloaded()
            return
        }
        mutable.value = mutable.value.copy(
            downloading = true,
            message = "Mengunduh dan memverifikasi APK…",
        )
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) { downloadVerify(version) }
                saveDownloadedApk(version, file)
                mutable.value = mutable.value.copy(
                    downloading = false,
                    downloaded = true,
                    message = "APK lolos verifikasi dan siap dipasang.",
                )
                install(file)
            } catch (error: Exception) {
                mutable.value = mutable.value.copy(
                    downloading = false,
                    message = error.message ?: "Gagal mengunduh pembaruan.",
                )
            }
        }
    }

    fun installDownloaded() {
        if (mutable.value.downloading || mutable.value.checking) return
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val version = mutable.value.version ?: error("Tidak ada pembaruan untuk dipasang.")
                    check(prefs.getString(DOWNLOADED_TAG, null) == version) {
                        "APK pembaruan belum diunduh."
                    }
                    val path = prefs.getString(DOWNLOADED_APK_PATH, null)
                        ?: error("APK pembaruan belum diunduh.")
                    File(path).also { cached ->
                        check(cached.isFile) { "APK unduhan tidak ditemukan." }
                        UpdateApkDownloader.verifySigner(getApplication<Application>(), cached)
                    }
                }
                install(file)
            } catch (error: Exception) {
                mutable.value = mutable.value.copy(
                    message = error.message ?: "Gagal memasang pembaruan.",
                )
            }
        }
    }

    private fun downloadVerify(version: String): File {
        val apkUrl = prefs.getString("latest_apk_url", null)
            ?: error("Periksa pembaruan terlebih dahulu.")
        val checksumUrl = prefs.getString("latest_checksum_url", null)
            ?: error("Checksum rilis tidak tersedia.")
        return UpdateApkDownloader.downloadAndVerify(
            getApplication<Application>(),
            version,
            apkUrl,
            checksumUrl,
        )
    }

    private fun saveDownloadedApk(version: String, file: File) {
        prefs.edit()
            .putString(DOWNLOADED_TAG, version)
            .putString(DOWNLOADED_APK_PATH, file.absolutePath)
            .apply()
    }

    private fun install(file: File) {
        val app = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
            app.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${app.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            mutable.value = mutable.value.copy(
                message = "Izinkan pemasangan aplikasi dari sumber ini, lalu tekan Pasang pembaruan.",
            )
            return
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.updates", file)
        app.startActivity(
            Intent(Intent.ACTION_INSTALL_PACKAGE)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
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

    companion object {
        private const val API = "https://api.github.com/repos/darulkirom/tools/releases/latest"
        private const val PREFERENCES = "release_updates"
        private const val LAST_NOTIFIED_TAG = "last_notified_tag"
        private const val DOWNLOADED_TAG = "downloaded_tag"
        private const val DOWNLOADED_APK_PATH = "downloaded_apk_path"
    }
}
