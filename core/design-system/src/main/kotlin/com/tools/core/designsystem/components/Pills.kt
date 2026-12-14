package com.tools.core.designsystem.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tools.core.designsystem.labelRes
import com.tools.domain.model.ToolAvailability

enum class PillTone { POSITIVE, NEUTRAL, ATTENTION }

/** Label status kecil berbentuk pil. Warna menyampaikan nada, teks tetap menjadi sumber arti. */
@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.NEUTRAL,
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (tone) {
        PillTone.POSITIVE -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        PillTone.NEUTRAL -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
        PillTone.ATTENTION -> scheme.errorContainer to scheme.onErrorContainer
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container,
        contentColor = content,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

@Composable
fun AvailabilityBadge(
    availability: ToolAvailability,
    modifier: Modifier = Modifier,
) {
    StatusPill(
        text = stringResource(availability.labelRes()),
        modifier = modifier,
        tone = if (availability == ToolAvailability.AVAILABLE) PillTone.POSITIVE else PillTone.NEUTRAL,
    )
}
