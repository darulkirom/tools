package com.tools.features.filetools

import android.content.Context
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.annotation.StringRes
import com.tools.domain.model.BackupFailure
import com.tools.domain.model.FileFailure
import com.tools.domain.model.ShizukuStatus

internal fun formatSize(context: Context, bytes: Long): String =
    if (bytes < 0) {
        context.getString(R.string.size_unknown)
    } else {
        Formatter.formatShortFileSize(context, bytes)
    }

internal fun formatDate(context: Context, millis: Long?): String =
    if (millis == null) {
        context.getString(R.string.date_unknown)
    } else {
        DateUtils.formatDateTime(
            context,
            millis,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
        )
    }

@StringRes
internal fun FileFailure.messageRes(): Int = when (this) {
    FileFailure.NOT_FOUND -> R.string.error_not_found
    FileFailure.PERMISSION_DENIED -> R.string.error_permission_denied
    FileFailure.SHIZUKU_UNAVAILABLE -> R.string.error_shizuku_unavailable
    FileFailure.TOO_LARGE -> R.string.error_too_large
    FileFailure.NO_SPACE -> R.string.error_no_space
    FileFailure.IO -> R.string.error_io
}

@StringRes
internal fun BackupFailure.messageRes(): Int = when (this) {
    BackupFailure.NOT_FOUND -> R.string.error_backup_missing
    BackupFailure.CORRUPTED -> R.string.error_backup_corrupted
    BackupFailure.WRITE_VERIFICATION_FAILED -> R.string.error_restore_verification
}

@StringRes
internal fun ShizukuStatus.summaryRes(): Int = when (this) {
    ShizukuStatus.NOT_INSTALLED -> R.string.shizuku_status_not_installed
    ShizukuStatus.NOT_RUNNING -> R.string.shizuku_status_not_running
    ShizukuStatus.UNSUPPORTED_VERSION -> R.string.shizuku_status_unsupported
    ShizukuStatus.PERMISSION_REQUIRED -> R.string.shizuku_status_permission_required
    ShizukuStatus.PERMISSION_DENIED -> R.string.shizuku_status_denied
    ShizukuStatus.READY -> R.string.shizuku_status_ready
}
