package com.tools.core.fileaccess

import android.content.Context
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileFailure
import com.tools.domain.model.ShizukuStatus
import com.tools.domain.repository.ShizukuRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku
import android.content.pm.PackageManager
import javax.inject.Inject
import javax.inject.Singleton

/** Memantau status Shizuku (terpasang, berjalan, izin) dan meminta izin ke pengguna. */
@Singleton
internal class ShizukuController @Inject constructor(
    @ApplicationContext private val context: Context,
) : ShizukuRepository {

    private val mutableStatus = MutableStateFlow(computeStatus())
    override val status: StateFlow<ShizukuStatus> = mutableStatus.asStateFlow()

    init {
        Shizuku.addBinderReceivedListenerSticky { refresh() }
        Shizuku.addBinderDeadListener { refresh() }
        Shizuku.addRequestPermissionResultListener { _, _ -> refresh() }
    }

    override fun refresh() {
        mutableStatus.value = computeStatus()
    }

    override fun requestPermission() {
        try {
            if (Shizuku.pingBinder() && !Shizuku.isPreV11()) {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        } catch (e: RuntimeException) {
            // Binder hilang saat permintaan; status dihitung ulang di bawah.
        }
        refresh()
    }

    /** Melempar [FileAccessException] bila Shizuku belum siap dipakai. */
    fun requireReady() {
        refresh()
        val current = mutableStatus.value
        if (current != ShizukuStatus.READY) {
            throw FileAccessException(FileFailure.SHIZUKU_UNAVAILABLE, "Shizuku belum siap: $current")
        }
    }

    private fun computeStatus(): ShizukuStatus =
        try {
            when {
                !Shizuku.pingBinder() ->
                    if (isManagerInstalled()) ShizukuStatus.NOT_RUNNING else ShizukuStatus.NOT_INSTALLED
                Shizuku.isPreV11() || Shizuku.getVersion() < MIN_VERSION -> ShizukuStatus.UNSUPPORTED_VERSION
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> ShizukuStatus.READY
                Shizuku.shouldShowRequestPermissionRationale() -> ShizukuStatus.PERMISSION_DENIED
                else -> ShizukuStatus.PERMISSION_REQUIRED
            }
        } catch (e: RuntimeException) {
            ShizukuStatus.NOT_RUNNING
        }

    private fun isManagerInstalled(): Boolean =
        context.packageManager.getLaunchIntentForPackage(MANAGER_PACKAGE) != null

    private companion object {
        const val MANAGER_PACKAGE = "moe.shizuku.privileged.api"
        const val REQUEST_CODE = 4711
        const val MIN_VERSION = 11
    }
}
