package com.tools.domain.model

/**
 * Metadata sebuah tool. Teks yang tampil ke pengguna sengaja tidak disimpan di sini;
 * UI memetakan [id] ke string resource.
 *
 * @property plannedPhase fase pengembangan tempat tool ini direncanakan selesai.
 */
data class ToolInfo(
    val id: String,
    val category: ToolCategory,
    val availability: ToolAvailability,
    val plannedPhase: Int,
)
