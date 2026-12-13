package com.tools.core.designsystem

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable

/**
 * Inset untuk Scaffold di dalam layar. Sisi bawah sengaja dilepas karena
 * navigation bar/rail sudah ditangani oleh scaffold navigasi di level aplikasi.
 */
val toolsContentInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
    )
