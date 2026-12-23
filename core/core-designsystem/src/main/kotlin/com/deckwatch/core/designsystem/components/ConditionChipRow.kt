package com.deckwatch.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.theme.ConditionColors
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.contentColorOn
import com.deckwatch.core.model.ConditionGrade

/** The five gradable conditions in display order (NOT_CHECKED is a state, not a choice). */
val GradableConditions: List<ConditionGrade> = listOf(
    ConditionGrade.GOOD,
    ConditionGrade.ACCEPTABLE,
    ConditionGrade.MONITOR,
    ConditionGrade.DEFECTIVE,
    ConditionGrade.OUT_OF_SERVICE,
)

fun conditionIcon(grade: ConditionGrade): ImageVector = when (grade) {
    ConditionGrade.GOOD -> Icons.Filled.CheckCircle
    ConditionGrade.ACCEPTABLE -> Icons.Filled.ThumbUp
    ConditionGrade.MONITOR -> Icons.Filled.Visibility
    ConditionGrade.DEFECTIVE -> Icons.Filled.ErrorOutline
    ConditionGrade.OUT_OF_SERVICE -> Icons.Filled.Block
    ConditionGrade.NOT_CHECKED -> Icons.Filled.Visibility
}

/**
 * The ONLY control that sets a condition grade — §7.3 and DESIGN_OVERHAUL rule 5.
 *
 * Five cells in one line, best on the left and worst on the right, on any phone at a normal font size.
 * It used to wrap to three and two, which moved Defective to wherever the wrap put it; a round is a
 * hundred taps on this control, and a fixed place for each grade is what lets the thumb learn it.
 * At large font sizes the cells wrap rather than clip.
 *
 * Unselected, the grade is a coloured cap over ink text; selected, the cell fills. Either way the
 * words are at full contrast — the colour never has to be read.
 */
@Composable
fun ConditionChipRow(
    selected: ConditionGrade?,
    onSelect: (ConditionGrade) -> Unit,
    modifier: Modifier = Modifier,
    labels: ConditionLabels = ConditionLabels(),
    enabled: Boolean = true,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val minWidth = if (fontScale <= SINGLE_LINE_FONT_SCALE) CellMinWidth else WrappedMinWidth * fontScale
        val columns = (maxWidth / minWidth).toInt().coerceIn(1, GradableConditions.size)
        Column(verticalArrangement = Arrangement.spacedBy(CellGap)) {
            GradableConditions.chunked(columns).forEach { grades ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(CellGap),
                ) {
                    grades.forEach { grade ->
                        ConditionCell(
                            grade = grade,
                            label = labels.of(grade),
                            isSelected = grade == selected,
                            enabled = enabled,
                            onClick = { onSelect(grade) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    repeat(columns - grades.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ConditionCell(
    grade: ConditionGrade,
    label: String,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val colour = ConditionColors.of(grade)
    val content = if (isSelected) contentColorOn(colour) else scheme.onSurface
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.ChipCorner),
        color = if (isSelected) colour else scheme.surface,
        contentColor = content,
        border = BorderStroke(Dimens.Hairline, if (isSelected) colour else scheme.outlineVariant),
        modifier = modifier
            .heightIn(min = CellMinHeight)
            .semantics(mergeDescendants = true) {
                this.selected = isSelected
                this.role = Role.RadioButton
            },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CapHeight)
                    .background(colour),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp, vertical = Dimens.SpacingXs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = conditionIcon(grade),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** Up to this font scale "Out of service" still sets on two lines in a fifth of a phone's width. */
private const val SINGLE_LINE_FONT_SCALE = 1.15f

/** A fifth of the narrowest supported phone, 320dp, less its gutters. */
private val CellMinWidth = 54.dp
private val WrappedMinWidth = 104.dp
private val CellMinHeight = 68.dp
private val CapHeight = 5.dp
private val CellGap = 4.dp

/** A small filled dot for lists and markers. */
@Composable
fun ConditionDot(grade: ConditionGrade, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(50),
        color = ConditionColors.of(grade),
        content = {},
    )
}
