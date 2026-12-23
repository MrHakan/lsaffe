package com.deckwatch.feature.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deckwatch.core.designsystem.components.CountChip
import com.deckwatch.core.designsystem.components.EmptyState
import com.deckwatch.core.designsystem.components.SearchField
import com.deckwatch.core.designsystem.components.SectionHeader
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.tagTextStyle

/**
 * The interval quick reference — §8.3.
 *
 * *Equipment type × interval × performed by*, assembled from the equipment catalogue, the task
 * definitions and the regulation cards. Rows group under their equipment type with a sticky heading.
 *
 * Each task is one stacked row — what is done, who may do it, the rule it comes from — with its
 * interval at the trailing edge, so the whole answer fits a phone held upright. It was a table once,
 * wider than the phone, and the interval was the column that had to be scrolled to.
 *
 * A task whose definition carries `flagOverrides` says in words which Administrations differ from
 * the base rule (§11.5).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IntervalMatrixScreen(
    onCardClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IntervalMatrixViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    Column(modifier = modifier.fillMaxSize()) {
        SearchField(
            query = state.query,
            onQueryChange = viewModel::onQueryChange,
            placeholder = stringResource(R.string.notes_intervals_filter_hint),
            clearContentDescription = stringResource(R.string.notes_search_clear),
            modifier = Modifier.padding(
                horizontal = Dimens.SpacingM,
                vertical = Dimens.SpacingS,
            ),
        )

        if (state.isEmpty) {
            MatrixEmptyState(
                query = state.query.trim(),
                filtering = state.isFilteredToNothing,
                onClearFilter = { viewModel.onQueryChange("") },
            )
            return@Column
        }

        if (state.loading) return@Column

        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            state.groups.forEach { group ->
                stickyHeader(key = "group-${group.typeKey ?: "orphans"}") {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                        SectionHeader(
                            text = group.typeName.ifBlank {
                                stringResource(R.string.notes_intervals_other_tasks)
                            },
                        )
                    }
                }
                items(items = group.rows, key = { "${group.typeKey}/${it.taskKey}" }) { row ->
                    MatrixRow(
                        row = row,
                        onClick = { row.cardRefKey?.let(onCardClick) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/** Rule 7: an empty matrix says which of the two emptinesses it is, and offers the way out. */
@Composable
private fun MatrixEmptyState(
    query: String,
    filtering: Boolean,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (filtering) {
        EmptyState(
            icon = Icons.Filled.SearchOff,
            title = stringResource(R.string.notes_search_none_title),
            body = stringResource(R.string.notes_intervals_no_match, query),
            actionLabel = stringResource(R.string.notes_action_clear_filter),
            onAction = onClearFilter,
            modifier = modifier,
        )
    } else {
        EmptyState(
            icon = Icons.Filled.Schedule,
            title = stringResource(R.string.notes_intervals_title),
            body = stringResource(R.string.notes_intervals_empty),
            modifier = modifier,
        )
    }
}

/**
 * One task of one type: what, how often, by whom, and where a flag differs.
 *
 * It was a four-column table 670dp wide on a 360dp phone, so *by whom* and the flag marker were off the
 * right-hand edge and nothing said they were there. Stacked, the whole answer is on the screen.
 */
@Composable
private fun MatrixRow(row: IntervalRow, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTargetPrimary)
            .clickable(enabled = row.cardRefKey != null, onClick = onClick)
            .padding(horizontal = Dimens.SpacingL, vertical = Dimens.SpacingM),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingM),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = row.title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(performedByRes(row.performedBy)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Dimens.SpacingXs),
            )
            row.cardCitation?.let { citation ->
                Text(
                    text = citation,
                    style = tagTextStyle(),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Dimens.SpacingXs),
                )
            }
            if (row.hasFlagDivergence) FlagDivergence(row.divergentFlags)
        }
        CountChip(text = intervalLabel(row.intervalKind, row.intervalMonths))
    }
}

@Composable
private fun FlagDivergence(flags: List<String>) {
    Row(
        modifier = Modifier.padding(top = Dimens.SpacingXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Flag,
            contentDescription = stringResource(R.string.notes_intervals_divergence, flags.joinToString(" · ")),
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(FlagMarkerSize),
        )
        Text(
            text = flags.joinToString(" · "),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
}

private val FlagMarkerSize = 16.dp
