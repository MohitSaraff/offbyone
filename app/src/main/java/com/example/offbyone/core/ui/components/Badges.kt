package com.example.offbyone.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.offbyone.core.ui.theme.LocalSemanticColors

private val PillShape = RoundedCornerShape(999.dp)

@Composable
fun DifficultyBadge(
    difficulty: String,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticColors.current
    val (dotColor, textColor, containerColor) = when (difficulty.lowercase()) {
        "easy" -> Triple(semantics.easyDot, semantics.easyText, semantics.easyContainer)
        "medium" -> Triple(semantics.mediumDot, semantics.mediumText, semantics.mediumContainer)
        "hard" -> Triple(semantics.hardDot, semantics.hardText, semantics.hardContainer)
        else -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }

    Surface(
        modifier = modifier.semantics { contentDescription = "Difficulty: $difficulty" },
        shape = PillShape,
        color = containerColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.30f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = difficulty,
                color = textColor,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun VerdictBadge(
    verdict: String,
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticColors.current
    val (dotColor, textColor, containerColor, label) = when (verdict.uppercase()) {
        "AC" -> BadgeQuad(semantics.easyDot, semantics.ac, semantics.acContainer, "AC · Accepted")
        "WA" -> BadgeQuad(semantics.hardDot, semantics.wa, semantics.waContainer, "WA · Wrong Answer")
        "TLE" -> BadgeQuad(semantics.mediumDot, semantics.tle, semantics.tleContainer, "TLE · Time Limit")
        "RE" -> BadgeQuad(semantics.reCeDot, semantics.re, semantics.reContainer, "RE · Runtime Error")
        "CE" -> BadgeQuad(semantics.reCeDot, semantics.ce, semantics.ceContainer, "CE · Compile Error")
        else -> BadgeQuad(
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceContainerHigh,
            verdict
        )
    }

    Surface(
        modifier = modifier.semantics { contentDescription = "Verdict: $label" },
        shape = PillShape,
        color = containerColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                color = textColor,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun PracticeOnlyBadge(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.semantics { contentDescription = "Practice only, no automated Python judge" },
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = "Practice only",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private data class BadgeQuad(
    val dot: Color,
    val text: Color,
    val container: Color,
    val label: String
)
