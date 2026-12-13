package com.tools.core.designsystem

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Alias kecil agar ekspresi dp bisa dipakai di properti top-level tanpa import tambahan. */
internal val Int.dp_: Dp get() = this.dp
