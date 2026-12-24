package com.deckwatch.feature.inspection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deckwatch.core.common.Dates
import com.deckwatch.core.designsystem.components.StatusChip
import com.deckwatch.core.designsystem.components.SymbolTile
import com.deckwatch.core.designsystem.components.TagPlate
import com.deckwatch.core.designsystem.components.TaskStatusChip
import com.deckwatch.core.designsystem.components.dueColor
import com.deckwatch.core.designsystem.components.listRowMinHeight
import com.deckwatch.core.designsystem.theme.ConditionColors
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.tabular
import com.deckwatch.core.model.TaskStatus

/**
 * One job, on the work list and on Today — §12.
 *
 * The job leads and the tag follows: an officer scanning for what to do next reads "Weigh CO₂
 * cartridge" first and "which one" second. The spine down the edge and the chip at the end say how
 * urgent it is, the first in colour and the second in words.
 */
@Composable
internal fun JobRow(row: DueRow, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val title = row.taskTitle.resolve(isTurkishLocale())
    val delta = urgencyLabel(row)
    val dueIso = Dates.formatIso(row.dueDate)
    val description = stringResource(R.string.due_row_semantics, row.tag, title, dueIso, delta)
    val urgency = row.urgencyColor()
    // Beside the text at a normal size, under it at a large one. Kept beside it, the chip squeezed the
    // tag down to "LR N…" — and a tag that cannot be read out is not a tag.
    val stacked = LocalDensity.current.fontScale > STACK_FROM_SCALE
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = listRowMinHeight())
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .drawBehind { drawRect(urgency, size = Size(Dimens.SpineWidth.toPx(), size.height)) }
            .padding(
                start = Dimens.SpacingL,
                end = Dimens.SpacingM,
                top = Dimens.SpacingM,
                bottom = Dimens.SpacingM,
            ),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingM),
    ) {
        SymbolTile(symbolKey = row.symbolKey, size = SymbolSize)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingS),
            ) {
                TagPlate(tag = row.tag, modifier = Modifier.weight(1f, fill = false))
                if (row.deckShortName.isNotBlank()) {
                    Text(
                        text = row.deckShortName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            if (stacked) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingS),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) { Urgency(row = row, label = delta, colour = urgency) }
            }
            Text(
                text = labelOf(row.performedBy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!stacked) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
            ) { Urgency(row = row, label = delta, colour = urgency) }
        }
    }
}

/** How urgent the job is: the chip, the date behind it, and whether it has been deferred. */
@Composable
private fun Urgency(row: DueRow, label: String, colour: Color) {
    StatusChip(text = label, color = colour, filled = row.segment == DueSegment.OVERDUE && !row.isUnrecorded)
    if (!row.isUnrecorded) {
        Text(
            text = Dates.formatIso(row.dueDate),
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
    if (row.status == TaskStatus.SKIPPED) {
        TaskStatusChip(status = TaskStatus.SKIPPED, text = stringResource(R.string.due_deferred))
    }
}

/**
 * Red only for work the due engine calls overdue. A job past its nominal date but inside its tolerance
 * window is not a finding, and used to be painted as one; it now reads as "today".
 */
internal fun DueRow.urgencyColor(): Color = when {
    segment == DueSegment.OVERDUE -> ConditionColors.OutOfService
    else -> dueColor(dayDelta.coerceAtLeast(0))
}

private val SymbolSize = 40.dp
private const val STACK_FROM_SCALE = 1.3f
