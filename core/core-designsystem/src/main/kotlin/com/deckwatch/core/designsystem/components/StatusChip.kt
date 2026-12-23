package com.deckwatch.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.theme.ConditionColors
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.contentColorOn
import com.deckwatch.core.designsystem.theme.isBridgeTheme
import com.deckwatch.core.designsystem.theme.tabular
import com.deckwatch.core.model.DeficiencyStatus
import com.deckwatch.core.model.Severity
import com.deckwatch.core.model.TaskStatus

/**
 * Status reads at a glance — DESIGN_OVERHAUL rule 6. The text carries the meaning; colour reinforces
 * it.
 *
 * The colour is a solid swatch and the words are ink. They used to share the colour — amber words on
 * pale amber, 2:1 — which fails WCAG AA by half and vanishes in sunlight, on the very chips that say
 * something is wrong. A swatch keeps the hue at full strength and the text at full contrast.
 *
 * @param filled the loud form, for the states that must not be scrolled past: solid ground, with
 *   whichever ink reads on it.
 */
@Composable
fun StatusChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val bridge = isBridgeTheme()
    // White lettering is the one thing the bridge theme may not show, and white is what reads on the
    // Out-of-service red. There the loud form inverts: near-black words on the theme's bright red.
    val loud = if (bridge) scheme.error else color
    Surface(
        modifier = modifier.heightIn(min = ChipHeight),
        shape = RoundedCornerShape(Dimens.ChipCorner),
        color = when {
            filled -> loud
            bridge -> scheme.secondaryContainer
            else -> color.copy(alpha = GroundTint).compositeOver(scheme.surface)
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.SpacingS, vertical = Dimens.SpacingXs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SwatchGap),
        ) {
            if (!filled) {
                Box(
                    modifier = Modifier
                        .size(SwatchSize)
                        .background(color, RoundedCornerShape(SwatchCorner)),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = when {
                    !filled -> scheme.onSurface
                    bridge -> scheme.onError
                    else -> contentColorOn(color)
                },
            )
        }
    }
}

/** A plain count or label that carries no status: no swatch, no colour, nothing to misread. */
@Composable
fun CountChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.heightIn(min = ChipHeight),
        shape = RoundedCornerShape(Dimens.ChipCorner),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = Dimens.SpacingS, vertical = Dimens.SpacingXs),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

private val ChipHeight = 28.dp
private val SwatchSize = 9.dp
private val SwatchCorner = 2.dp
private val SwatchGap = 6.dp
private const val GroundTint = 0.14f

@Composable
fun TaskStatusChip(status: TaskStatus, text: String, modifier: Modifier = Modifier) =
    StatusChip(text = text, color = ConditionColors.of(status), modifier = modifier, filled = status == TaskStatus.OVERDUE)

@Composable
fun SeverityChip(severity: Severity, text: String, modifier: Modifier = Modifier) =
    StatusChip(text = text, color = ConditionColors.of(severity), modifier = modifier, filled = severity == Severity.CRITICAL_DETAINABLE)

@Composable
fun DeficiencyStatusChip(status: DeficiencyStatus, text: String, modifier: Modifier = Modifier) {
    val color = when (status) {
        DeficiencyStatus.OPEN -> ConditionColors.Defective
        DeficiencyStatus.IN_PROGRESS -> ConditionColors.Monitor
        DeficiencyStatus.CLOSED -> ConditionColors.Good
        DeficiencyStatus.DEFERRED_TO_OFFICE -> ConditionColors.NotChecked
    }
    StatusChip(text = text, color = color, modifier = modifier)
}

/**
 * How urgent a due date is, as one of the fixed semantic colours: late, today, inside
 * [warnWithinDays], or comfortably ahead. Shared by the chip and the row spine so they cannot differ.
 */
fun dueColor(daysUntilDue: Long, warnWithinDays: Long = DueWarningDays): Color = when {
    daysUntilDue < 0 -> ConditionColors.OutOfService
    daysUntilDue == 0L -> ConditionColors.Defective
    daysUntilDue <= warnWithinDays -> ConditionColors.Monitor
    else -> ConditionColors.NotChecked
}

/** A due-date delta chip, filled when late — see [dueColor]. */
@Composable
fun DueDeltaChip(
    daysUntilDue: Long,
    text: String,
    modifier: Modifier = Modifier,
    warnWithinDays: Long = DueWarningDays,
) = StatusChip(
    text = text,
    color = dueColor(daysUntilDue, warnWithinDays),
    modifier = modifier,
    filled = daysUntilDue < 0,
)

private const val DueWarningDays = 30L
