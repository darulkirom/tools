package com.tools.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tools.core.designsystem.DisplayLocation
import com.tools.core.designsystem.FileKind
import com.tools.core.designsystem.R
import com.tools.core.designsystem.ToolsIcons
import com.tools.core.designsystem.fileExtension

/** Lencana jenis file: ikon untuk folder, ekstensi untuk file agar mudah dipindai. */
@Composable
fun FileTypeBadge(
    name: String,
    kind: FileKind,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (kind) {
        FileKind.FOLDER -> scheme.secondaryContainer to scheme.onSecondaryContainer
        FileKind.AUDIO, FileKind.IMAGE, FileKind.VIDEO -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        FileKind.JSON, FileKind.XML, FileKind.TEXT, FileKind.DATABASE, FileKind.DATA ->
            scheme.primaryContainer to scheme.onPrimaryContainer
        FileKind.ARCHIVE, FileKind.OTHER -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
    }
    val extension = fileExtension(name)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        if (kind != FileKind.FOLDER && extension.isNotEmpty()) {
            Text(
                text = "." + extension.take(4).uppercase(),
                style = if (size >= 56.dp) {
                    MaterialTheme.typography.labelMedium
                } else {
                    MaterialTheme.typography.labelSmall
                },
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1,
            )
        } else {
            Icon(
                imageVector = if (kind == FileKind.FOLDER) ToolsIcons.Folder else ToolsIcons.File,
                contentDescription = null,
                modifier = Modifier.size(size / 2),
                tint = content,
            )
        }
    }
}

/** Kepala informasi file: lencana, nama (maks. dua baris), dan keterangan singkat. */
@Composable
fun FileHeader(
    name: String,
    kind: FileKind,
    supporting: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileTypeBadge(name = name, kind = kind, size = 64.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Wadah satu kelompok baris informasi. */
@Composable
fun InfoGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

/** Teks lokasi yang dapat dibaca pengguna, mis. "Penyimpanan internal · Download/voice". */
@Composable
fun DisplayLocation.asText(): String {
    val (labelRes, path) = when (this) {
        is DisplayLocation.Internal -> R.string.location_internal to this.path
        is DisplayLocation.External -> R.string.location_external to this.path
        is DisplayLocation.Shizuku -> R.string.location_shizuku to this.path
        DisplayLocation.Other -> R.string.location_other to ""
    }
    val label = stringResource(labelRes)
    return if (path.isBlank()) label else stringResource(R.string.location_with_path, label, path)
}
