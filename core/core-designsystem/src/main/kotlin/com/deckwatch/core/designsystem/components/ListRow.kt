package com.deckwatch.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.LocalListDensity
import com.deckwatch.core.designsystem.theme.sectionTextStyle

/**
 * The row height for the officer's §18 density, from the one composition local the theme
 * publishes. There is deliberately no second local here: two would let a row and a plate on the
 * same screen disagree about how tall a row is.
 */
@Composable
fun listRowMinHeight(): Dp = Dimens.rowHeight(LocalListDensity.current)

/**
 * The standard list row — DESIGN_OVERHAUL rule 3. 56dp / 72dp by density,
 * leading slot (symbol tile, dot), title + subtitle, trailing slot (chip,
 * count, chevron).
 *
 * @param spine a status colour drawn full height down the leading edge — see [StatusSpine] for why
 *   the edge and not a dot. The row must also say the same thing in words; colour is never the only
 *   carrier of meaning.
 */
@Composable
fun DeckWatchListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    titleIsTag: Boolean = false,
    spine: Color? = null,
) {
    val clickable = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    // Drawn behind rather than laid out: a fill-height child inside a wrap-height row needs an
    // intrinsic measurement pass on every row of the list, and a rectangle does not.
    val spineModifier = if (spine != null) {
        Modifier.drawBehind {
            val width = Dimens.SpineWidth.toPx()
            val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
            drawRect(color = spine, topLeft = Offset(x, 0f), size = Size(width, size.height))
        }
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = listRowMinHeight())
            .then(clickable)
            .then(spineModifier)
            .padding(horizontal = Dimens.SpacingL, vertical = Dimens.SpacingS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Box(modifier = Modifier.padding(end = Dimens.SpacingM)) { leading() }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(TitleGap),
        ) {
            // A tag is stencilled on a plate beside the equipment, so it is drawn as one here
            // rather than as a word in a monospace face. That is what makes `FE-UD-01` read as an
            // identifier when it is being called out against paperwork.
            if (titleIsTag) {
                TagPlate(tag = title)
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Box(modifier = Modifier.padding(start = Dimens.SpacingS)) { trailing() }
        }
    }
}

/**
 * A section heading inside lists and sheets: condensed, sentence case, with an optional count or
 * action at the end of the line.
 */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = Dimens.SpacingL,
                end = Dimens.SpacingL,
                top = Dimens.SpacingL,
                bottom = Dimens.SpacingS,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = sectionTextStyle(),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (trailing != null) {
            Box(modifier = Modifier.padding(start = Dimens.SpacingS)) { trailing() }
        }
    }
}

/**
 * A group of related rows on one sheet of paper — settings, a launcher menu, the sections of a brief.
 *
 * The ground behind it is the tinted `background`, so the white sheet does the grouping that a stack
 * of full-width dividers used to do. Pass [GroupDivider] between rows.
 */
@Composable
fun ListGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.SpacingM),
        shape = RoundedCornerShape(Dimens.CardCorner),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dimens.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(content = content)
    }
}

/** The rule between two rows of a [ListGroup], inset so it aligns with the text, not the edge. */
@Composable
fun GroupDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(start = Dimens.SpacingL),
        thickness = Dimens.Hairline,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

private val TitleGap = 2.dp
