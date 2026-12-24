package com.deckwatch.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.sectionTextStyle
import com.deckwatch.core.designsystem.theme.tabular

/**
 * The pages of one tab, side by side under its title.
 *
 * For siblings an officer moves between, not for filters — [CountRail] is the one that filters.
 */
@Composable
fun PageTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Dimens.SpacingM)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .clip(RoundedCornerShape(Dimens.ChipCorner))
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = Dimens.TouchTargetMin - TabRule)
                        .padding(horizontal = Dimens.SpacingM),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = sectionTextStyle(),
                        color = if (selected) scheme.onBackground else scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.SpacingM)
                        .height(TabRule)
                        .background(if (selected) scheme.primary else Color.Transparent),
                )
            }
        }
    }
}

/** One cell of a [CountRail]. [color] marks a count that is itself a problem, such as overdue work. */
data class CountCell(val label: String, val count: Int, val color: Color? = null)

/**
 * Counts that are also the filter: every segment of a list, its number, and which one is showing.
 *
 * It replaces a scrolling strip of chips. The chips put the last segments off the right-hand edge, so
 * the officer saw three numbers of five and had to swipe to learn that there were more; here the whole
 * workload is one glance, and each number is the thing you tap to open it. At large font scales the
 * rail scrolls instead of squeezing.
 */
@Composable
fun CountRail(
    cells: List<CountCell>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().padding(horizontal = Dimens.SpacingM)) {
        val cellWidth = CellMinWidth * LocalDensity.current.fontScale
        val fits = cellWidth * cells.size + CellGap * (cells.size - 1) <= maxWidth
        Row(
            modifier = (if (fits) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                .height(IntrinsicSize.Min)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(CellGap),
        ) {
            cells.forEachIndexed { index, cell ->
                CountRailCell(
                    cell = cell,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    modifier = if (fits) Modifier.weight(1f) else Modifier.width(cellWidth),
                )
            }
        }
    }
}

@Composable
private fun CountRailCell(
    cell: CountCell,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val empty = cell.count == 0
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(Dimens.ChipCorner))
            .background(if (selected) scheme.secondaryContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${cell.label}, ${cell.count}" }
            .heightIn(min = CellMinHeight)
            .padding(horizontal = 2.dp, vertical = Dimens.SpacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = cell.count.toString(),
            style = MaterialTheme.typography.headlineMedium.tabular(),
            color = if (empty) scheme.outline else scheme.onBackground,
            maxLines = 1,
        )
        // The colour is a rule under the figure, not the figure itself: red digits on a tinted ground
        // lose contrast exactly when they matter.
        Box(
            modifier = Modifier
                .padding(vertical = 3.dp)
                .width(MarkWidth)
                .height(TabRule)
                .background(cell.color.takeIf { !empty } ?: Color.Transparent),
        )
        Text(
            text = cell.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val TabRule = 3.dp
private val CellGap = 4.dp
private val CellMinWidth = 62.dp
private val CellMinHeight = 72.dp
private val MarkWidth = 22.dp
