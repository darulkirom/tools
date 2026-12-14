package com.tools.core.designsystem

import com.tools.domain.model.AccessMethod
import com.tools.domain.model.FileRef
import java.net.URLDecoder

/**
 * Lokasi file yang dapat dibaca pengguna. URI content mentah tidak pernah ditampilkan;
 * lokasi diturunkan menjadi volume penyimpanan dan path relatif.
 */
sealed interface DisplayLocation {
    data class Internal(val path: String) : DisplayLocation

    data class External(val path: String) : DisplayLocation

    data class Shizuku(val path: String) : DisplayLocation

    /** Provider lain (mis. Downloads atau Media) yang path-nya tidak dapat dibaca dengan aman. */
    data object Other : DisplayLocation
}

private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"
private const val PRIMARY_VOLUME = "primary"

fun FileRef.toDisplayLocation(): DisplayLocation = when (method) {
    AccessMethod.SHIZUKU -> DisplayLocation.Shizuku(location)
    AccessMethod.SAF -> parseSafLocation(location)
}

internal fun parseSafLocation(location: String): DisplayLocation {
    if (!location.contains(EXTERNAL_STORAGE_AUTHORITY)) return DisplayLocation.Other
    val rawId = location.substringAfter("/document/", missingDelimiterValue = "")
        .ifEmpty { location.substringAfter("/tree/", missingDelimiterValue = "") }
        .substringBefore('/')
    if (rawId.isEmpty()) return DisplayLocation.Other
    val documentId = try {
        URLDecoder.decode(rawId.replace("+", "%2B"), "UTF-8")
    } catch (_: IllegalArgumentException) {
        return DisplayLocation.Other
    }
    val volume = documentId.substringBefore(':')
    val path = documentId.substringAfter(':', missingDelimiterValue = "").trim('/')
    return if (volume.equals(PRIMARY_VOLUME, ignoreCase = true)) {
        DisplayLocation.Internal(path)
    } else {
        DisplayLocation.External(path)
    }
}
