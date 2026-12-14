@file:OptIn(ExperimentalMaterial3Api::class)

package com.tools.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tools.core.designsystem.R
import com.tools.core.designsystem.ToolAccent
import com.tools.core.designsystem.ToolPresentation
import com.tools.core.designsystem.ToolShapeKind
import com.tools.core.designsystem.toolPresentation
import com.tools.domain.model.ToolInfo

/** Bentuk Material Expressive untuk sebuah tool. Dibuat sekali lalu diingat. */
@Composable
fun rememberToolShape(kind: ToolShapeKind): Shape = remember(kind) {
    when (kind) {
        ToolShapeKind.COOKIE -> RoundedCornerShape(28.dp)
        ToolShapeKind.CLOVER -> RoundedCornerShape(
            topStart = 50f,
            topEnd = 18f,
            bottomEnd = 50f,
            bottomStart = 18f,
        )
        ToolShapeKind.SUNNY -> CutCornerShape(28.dp)
        ToolShapeKind.GEM -> RoundedCornerShape(
            topStart = 8.dp,
            topEnd = 28.dp,
            bottomEnd = 8.dp,
            bottomStart = 28.dp,
        )
    }
}

/**
 * Ikon tool di dalam bentuk expressive. [emphasized] memakai warna primary solid,
 * untuk dipakai di atas permukaan berwarna container.
 */
@Composable
fun ToolIcon(
    presentation: ToolPresentation,
    size: Dp,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = if (emphasized) {
        scheme.primary to scheme.onPrimary
    } else {
        when (presentation.accent) {
            ToolAccent.PRIMARY -> scheme.primaryContainer to scheme.onPrimaryContainer
            ToolAccent.SECONDARY -> scheme.secondaryContainer to scheme.onSecondaryContainer
            ToolAccent.TERTIARY -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(rememberToolShape(presentation.shapeKind))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = presentation.icon,
            contentDescription = null,
            modifier = Modifier.size(size / 2),
            tint = content,
        )
    }
}

@Composable
fun FavoriteButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = stringResource(
                if (isFavorite) R.string.cd_remove_favorite else R.string.cd_add_favorite,
            ),
            tint = if (isFavorite) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** Kartu tool untuk daftar Beranda dan Jelajah. */
@Composable
fun ToolCard(
    tool: ToolInfo,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presentation = toolPresentation(tool.id)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 4.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolIcon(presentation = presentation, size = 52.dp)
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = stringResource(presentation.name),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(presentation.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                AvailabilityBadge(
                    availability = tool.availability,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
            FavoriteButton(isFavorite = isFavorite, onClick = onFavoriteClick)
        }
    }
}

/** Kartu grid untuk katalog: ikon dan status di atas, teks sebagai fokus utama. */
@Composable
fun ToolGridCard(
    tool: ToolInfo,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presentation = toolPresentation(tool.id)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ToolIcon(presentation = presentation, size = 56.dp)
                FavoriteButton(isFavorite = isFavorite, onClick = onFavoriteClick)
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = stringResource(presentation.name),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(presentation.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AvailabilityBadge(availability = tool.availability)
        }
    }
}

/** Baris tool di dalam daftar bersegmen. */
@Composable
fun ToolListItem(
    tool: ToolInfo,
    isFavorite: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presentation = toolPresentation(tool.id)
    SegmentedItem(
        index = index,
        count = count,
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 4.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ToolIcon(presentation = presentation, size = 52.dp)
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(presentation.name),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(presentation.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                AvailabilityBadge(
                    availability = tool.availability,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            FavoriteButton(isFavorite = isFavorite, onClick = onFavoriteClick)
        }
    }
}

/** Ubin kompak untuk baris horizontal (favorit). */
@Composable
fun ToolTile(
    tool: ToolInfo,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presentation = toolPresentation(tool.id)
    Surface(
        onClick = onClick,
        modifier = modifier.width(152.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ToolIcon(presentation = presentation, size = 56.dp)
                FavoriteButton(isFavorite = isFavorite, onClick = onFavoriteClick)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(presentation.name),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                AvailabilityBadge(availability = tool.availability)
            }
        }
    }
}

/** Sorotan utama di Beranda: satu tool dengan bentuk dekoratif besar dan satu aksi. */
@Composable
fun ToolSpotlight(
    tool: ToolInfo,
    label: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presentation = toolPresentation(tool.id)
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(40.dp),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 56.dp, y = (-48).dp)
                    .size(208.dp)
                    .clip(rememberToolShape(presentation.shapeKind))
                    .background(scheme.primary.copy(alpha = 0.14f)),
            )
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(text = label, style = MaterialTheme.typography.labelLarge)
                ToolIcon(presentation = presentation, size = 64.dp, emphasized = true)
                Text(
                    text = stringResource(presentation.name),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = stringResource(presentation.description),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                PrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}
