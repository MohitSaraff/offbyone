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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.sp
import com.example.offbyone.core.ui.theme.LocalSemanticColors
import com.example.offbyone.core.ui.theme.MonoTabularStyle

private val EditorialBadgeShape = RoundedCornerShape(10.dp)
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
        shape = EditorialBadgeShape,
        color = containerColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.34f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = difficulty,
                color = textColor,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp
                ),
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
        shape = EditorialBadgeShape,
        color = containerColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.42f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                color = textColor,
                style = MonoTabularStyle.copy(
                    fontSize = MaterialTheme.typography.labelLarge.fontSize,
                    fontWeight = FontWeight.Bold
                ),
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
        shape = EditorialBadgeShape,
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
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun QualityVerificationBadge(
    verificationStatus: String,
    dataQualityStatus: String,
    qualityFlags: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val semantics = LocalSemanticColors.current
    val isWarning = verificationStatus.equals("unverified", ignoreCase = true) ||
        dataQualityStatus.equals("needs-review", ignoreCase = true) ||
        dataQualityStatus.equals("unverified", ignoreCase = true) ||
        qualityFlags.isNotEmpty()
    val isVerified = verificationStatus.contains("verified", ignoreCase = true) && !isWarning

    if (!isWarning && !isVerified && verificationStatus.isBlank() && dataQualityStatus.isBlank()) {
        return
    }

    val label = when {
        isWarning && qualityFlags.isNotEmpty() -> "Review · ${qualityFlags.size} flag(s)"
        verificationStatus.equals("unverified", ignoreCase = true) -> "Unverified"
        dataQualityStatus.equals("needs-review", ignoreCase = true) -> "Needs Review"
        isVerified -> "Verified"
        else -> verificationStatus.ifBlank { dataQualityStatus }
    }

    val (bg, fg, border) = when {
        isWarning -> Triple(semantics.mediumContainer, semantics.mediumText, semantics.mediumDot.copy(alpha = 0.35f))
        isVerified -> Triple(semantics.easyContainer, semantics.easyText, semantics.easyDot.copy(alpha = 0.32f))
        else -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outlineVariant
        )
    }

    Surface(
        modifier = modifier,
        shape = PillShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = when {
                    isWarning -> AppIcons.WarningAmber
                    isVerified -> AppIcons.Verified
                    else -> AppIcons.Info
                },
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun HeuristicDisclaimerRow(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = AppIcons.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class BadgeQuad(
    val dot: Color,
    val text: Color,
    val container: Color,
    val label: String
)
