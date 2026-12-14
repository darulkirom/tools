package com.tools.app.updater

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object UpdateApkDownloader {
    private const val MAX_APK_BYTES = 250L * 1024 * 1024
    private const val MAX_CHECKSUM_BYTES = 8192
    private val VERSION_PATTERN = Regex("""\d+(?:\.\d+)*(?:-[A-Za-z0-9.-]+)?""")
    private val CHECKSUM_PATTERN = Regex("[a-f0-9]{64}")

    fun downloadAndVerify(
        context: Context,
        version: String,
        apkUrl: String,
        checksumUrl: String,
    ): File {
        check(VERSION_PATTERN.matches(version)) { "Versi rilis tidak valid." }
        check(isAllowedUrl(apkUrl)) { "Host APK tidak diizinkan." }
        check(isAllowedUrl(checksumUrl)) { "Host checksum tidak diizinkan." }

        val checksum = fetch(checksumUrl, MAX_CHECKSUM_BYTES)
            .trim()
            .split(Regex("\\s+"))
            .firstOrNull()
            ?.lowercase()
            ?: error("Checksum kosong.")
        check(CHECKSUM_PATTERN.matches(checksum)) { "Format checksum SHA-256 tidak valid." }

        val directory = File(context.cacheDir, "updates")
        check(directory.isDirectory || directory.mkdirs()) { "Folder unduhan tidak dapat dibuat." }
        val target = File(directory, "Tools-$version.apk")
        val temporary = File(directory, "Tools-$version.apk.part")

        if (target.isFile && target.sha256() == checksum) {
            verifySigner(context, target)
            return target
        }
        if (target.exists()) check(target.delete()) { "Unduhan lama tidak dapat dihapus." }
        if (temporary.exists()) check(temporary.delete()) { "Unduhan sementara tidak dapat dihapus." }

        val connection = URL(apkUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 20_000
            connection.readTimeout = 30_000
            check(connection.responseCode in 200..299) {
                "Unduhan gagal: HTTP ${connection.responseCode}."
            }
            val expectedSize = connection.contentLengthLong
            check(expectedSize in 1..MAX_APK_BYTES) {
                "Ukuran APK tidak valid atau melebihi 250 MB."
            }
            connection.inputStream.use { input ->
                temporary.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        check(total <= MAX_APK_BYTES) { "APK melebihi batas 250 MB." }
                        output.write(buffer, 0, read)
                    }
                    check(total == expectedSize) { "Unduhan APK tidak lengkap." }
                }
            }
        } catch (error: Exception) {
            temporary.delete()
            throw error
        } finally {
            connection.disconnect()
        }

        try {
            check(temporary.sha256() == checksum) { "Checksum SHA-256 tidak cocok. APK ditolak." }
            verifySigner(context, temporary)
            check(temporary.renameTo(target)) { "APK terverifikasi tidak dapat disimpan." }
            return target
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    @Suppress("DEPRECATION")
    fun verifySigner(context: Context, file: File) {
        val packageManager = context.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val archive = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.getPackageArchiveInfo(
                file.path,
                PackageManager.PackageInfoFlags.of(flags.toLong()),
            )
        } else {
            packageManager.getPackageArchiveInfo(file.path, flags)
        } ?: error("APK tidak valid.")
        check(archive.packageName == context.packageName) { "Package ID APK tidak cocok." }

        val installed = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(flags.toLong()),
            )
        } else {
            packageManager.getPackageInfo(context.packageName, flags)
        }
        val installedSigners = installed.signerDigests()
        check(installedSigners.isNotEmpty() && installedSigners == archive.signerDigests()) {
            "Sertifikat APK berbeda dari aplikasi terpasang. Update dibatalkan."
        }
    }

    private fun fetch(url: String, limit: Int): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            check(connection.responseCode in 200..299) { "Gagal mengunduh checksum." }
            val bytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    check(total <= limit) { "Checksum terlalu besar." }
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private fun isAllowedUrl(value: String): Boolean =
        value.startsWith("https://github.com/") ||
            value.startsWith("https://objects.githubusercontent.com/")

    private fun PackageInfo.signerDigests(): Set<String> =
        signingInfo?.apkContentsSigners?.map { signer ->
            MessageDigest.getInstance("SHA-256")
                .digest(signer.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }?.toSet().orEmpty()

    private fun File.sha256(): String =
        inputStream().use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
}
