package com.tools.core.fileaccess

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.RemoteException
import android.webkit.MimeTypeMap
import com.tools.core.fileaccess.shizuku.FileService
import com.tools.core.fileaccess.shizuku.IFileService
import com.tools.core.fileaccess.shizuku.ShizukuEntryCodec
import com.tools.core.fileaccess.shizuku.ShizukuErrors
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileFailure
import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Akses file lewat UserService Shizuku (UID shell). Akses mengikuti izin shell:
 * tidak otomatis mencakup data privat aplikasi lain.
 */
@Singleton
internal class ShizukuFileSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val controller: ShizukuController,
) : FileSource {

    private val bindMutex = Mutex()

    @Volatile
    private var service: IFileService? = null

    private val serviceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(context.packageName, FileService::class.java.name))
            .processNameSuffix("file")
            .debuggable(false)
            .daemon(false)
            .version(SERVICE_VERSION)
    }

    override suspend fun metadata(location: String): FileMetadata = call { remote ->
        val entry = ShizukuEntryCodec.decode(remote.stat(location))
            ?: throw FileAccessException(FileFailure.IO, "Respons Shizuku tidak valid")
        entry.toMetadata(location)
    }

    override suspend fun list(location: String): List<FileMetadata> = call { remote ->
        val base = location.trimEnd('/')
        buildList {
            var offset = 0
            while (true) {
                val page = remote.list(location, offset, PAGE_SIZE)
                for (line in page) {
                    val entry = ShizukuEntryCodec.decode(line) ?: continue
                    add(entry.toMetadata("$base/${entry.name}"))
                }
                if (page.size < PAGE_SIZE) break
                offset += page.size
            }
        }
    }

    override suspend fun openInput(location: String): InputStream = call { remote ->
        ParcelFileDescriptor.AutoCloseInputStream(remote.openRead(location))
    }

    override suspend fun openOutput(location: String): OutputStream = call { remote ->
        ParcelFileDescriptor.AutoCloseOutputStream(remote.openWrite(location))
    }

    private suspend fun <T> call(block: (IFileService) -> T): T {
        val remote = connect()
        try {
            return block(remote)
        } catch (e: FileAccessException) {
            throw e
        } catch (e: IllegalArgumentException) {
            val notFound = e.message.orEmpty().startsWith(ShizukuErrors.NOT_FOUND)
            throw FileAccessException(if (notFound) FileFailure.NOT_FOUND else FileFailure.IO, e.message, e)
        } catch (e: SecurityException) {
            throw FileAccessException(FileFailure.PERMISSION_DENIED, e.message, e)
        } catch (e: RemoteException) {
            service = null
            throw FileAccessException(FileFailure.SHIZUKU_UNAVAILABLE, e.message, e)
        } catch (e: IllegalStateException) {
            throw FileAccessException(FileFailure.IO, e.message, e)
        }
    }

    private suspend fun connect(): IFileService {
        service?.let { if (it.asBinder().pingBinder()) return it }
        return bindMutex.withLock {
            service?.let { if (it.asBinder().pingBinder()) return@withLock it }
            controller.requireReady()
            val bound = withTimeoutOrNull(BIND_TIMEOUT_MS) { bind() }
                ?: throw FileAccessException(FileFailure.SHIZUKU_UNAVAILABLE, "Layanan Shizuku tidak merespons")
            service = bound
            bound
        }
    }

    private suspend fun bind(): IFileService = suspendCancellableCoroutine { continuation ->
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                if (binder != null && binder.pingBinder() && continuation.isActive) {
                    continuation.resume(IFileService.Stub.asInterface(binder))
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
        continuation.invokeOnCancellation {
            try {
                Shizuku.unbindUserService(serviceArgs, connection, true)
            } catch (e: RuntimeException) {
                // Binder Shizuku sudah hilang; tidak ada yang perlu dilepas.
            }
        }
        try {
            Shizuku.bindUserService(serviceArgs, connection)
        } catch (e: RuntimeException) {
            if (continuation.isActive) {
                continuation.resumeWithException(
                    FileAccessException(FileFailure.SHIZUKU_UNAVAILABLE, e.message, e),
                )
            }
        }
    }

    private fun ShizukuEntryCodec.Entry.toMetadata(path: String): FileMetadata =
        FileMetadata(
            ref = FileRef(AccessMethod.SHIZUKU, path),
            name = name.ifEmpty { path },
            sizeBytes = if (isDirectory) FileMetadata.UNKNOWN_SIZE else size,
            lastModified = lastModified.takeIf { it > 0 },
            mimeType = if (isDirectory) null else mimeFor(name),
            isDirectory = isDirectory,
        )

    private fun mimeFor(name: String): String? =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())

    private companion object {
        const val SERVICE_VERSION = 1
        const val PAGE_SIZE = 1000
        const val BIND_TIMEOUT_MS = 10_000L
    }
}
