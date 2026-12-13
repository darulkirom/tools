package com.tools.core.fileaccess.shizuku;

import android.os.ParcelFileDescriptor;

// Dijalankan di proses Shizuku (UID shell). Entri dikodekan oleh ShizukuEntryCodec.
interface IFileService {
    // Transaksi ini wajib ada untuk UserService Shizuku.
    void destroy() = 16777114;

    String[] list(String path, int offset, int limit) = 1;

    String stat(String path) = 2;

    ParcelFileDescriptor openRead(String path) = 3;

    ParcelFileDescriptor openWrite(String path) = 4;
}
