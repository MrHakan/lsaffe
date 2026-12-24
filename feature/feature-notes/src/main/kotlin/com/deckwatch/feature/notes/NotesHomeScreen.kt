package com.deckwatch.feature.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FireExtinguisher
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deckwatch.core.designsystem.components.CountChip
import com.deckwatch.core.designsystem.components.DeckWatchListRow
import com.deckwatch.core.designsystem.components.EmptyState
import com.deckwatch.core.designsystem.components.GroupDivider
import com.deckwatch.core.designsystem.components.ListGroup
import com.deckwatch.core.designsystem.components.SearchField
import com.deckwatch.core.designsystem.components.SectionHeader
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.sectionTextStyle
import com.deckwatch.core.model.RegulationCard
import com.deckwatch.core.model.RegulationSection

/**
 * Top level of the Notes tab — DESIGN_OVERHAUL rule 9 ("search first, browse second").
 *
 * The shared [SearchField] is the very first thing on the screen. Below it are the two questions an
 * officer asks most, what a piece of equipment needs and how often, and then the six sections of the
 * library: icon, name, one line of what is inside, and how many cards that is.
 *
 * As soon as the officer types, the list gives way to a result list of [DeckWatchListRow]s: the
 * citation reads as the title in the tag face, the card title is the subtitle and the section is a
 * trailing chip. The full §8.2 card is deliberately *not* rendered here — twenty full cards in a
 * result list is a wall of text; the card opens in a dialog on tap.
 */
@Composable
internal fun NotesHomeScreen(
    onSectionClick: (RegulationSection) -> Unit,
    onCardClick: (String) -> Unit,
    onEquipmentGuideClick: () -> Unit,
    onIntervalsClick: () -> Unit,
    onTypeClick: (String) -> Unit,
    onNoteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotesHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(modifier = modifier.fillMaxSize()) {
        SearchField(
            query = state.query,
            onQueryChange = viewModel::onQueryChange,
            placeholder = stringResource(R.string.notes_search_hint),
            clearContentDescription = stringResource(R.string.notes_search_clear),
            modifier = Modifier
                .padding(
                    start = Dimens.SpacingM,
                    end = Dimens.SpacingM,
                    top = Dimens.SpacingS,
                    bottom = Dimens.SpacingS,
                ),
        )

        if (state.isSearching) {
            SearchResults(state = state, onCardClick = onCardClick, onTypeClick = onTypeClick, onNoteClick = onNoteClick)
        } else {
            SectionList(
                state = state,
                onSectionClick = onSectionClick,
                onEquipmentGuideClick = onEquipmentGuideClick,
                onIntervalsClick = onIntervalsClick,
                onCardClick = onCardClick,
            )
        }
    }
}

@Composable
private fun SectionList(
    state: NotesHomeUiState,
    onSectionClick: (RegulationSection) -> Unit,
    onEquipmentGuideClick: () -> Unit,
    onIntervalsClick: () -> Unit,
    onCardClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var publicationsExpanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Dimens.SpacingXl),
    ) {
        // The two ways in that do not start from knowing the instrument: the kit in front of you, and
        // the question "how often".
        item(key = "ways-in") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = Dimens.SpacingM),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingS),
            ) {
                WayInTile(
                    icon = Icons.Filled.FireExtinguisher,
                    title = stringResource(R.string.notes_section_equipment),
                    detail = stringResource(R.string.guide_type_count, state.equipmentTypeCount),
                    onClick = onEquipmentGuideClick,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                WayInTile(
                    icon = Icons.Filled.Schedule,
                    title = stringResource(R.string.notes_intervals_tile),
                    detail = stringResource(R.string.notes_intervals_tile_desc),
                    onClick = onIntervalsClick,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
        item(key = "browse-heading") { SectionHeader(text = stringResource(R.string.notes_browse_rules)) }
        item(key = "sections") {
            ListGroup {
                RegulationSection.entries.filter { it != RegulationSection.MY_NOTES }.forEachIndexed { index, section ->
                    if (index > 0) GroupDivider()
                    SectionRow(
                        section = section,
                        count = state.countFor(section),
                        onClick = { onSectionClick(section) },
                    )
                }
            }
        }
        item(key = "own-heading") { SectionHeader(text = stringResource(R.string.notes_own_heading)) }
        item(key = "own") {
            ListGroup {
                DeckWatchListRow(
                    title = stringResource(R.string.notes_my_title),
                    subtitle = stringResource(R.string.notes_section_my_notes_desc),
                    trailing = { CountChip(text = state.countFor(RegulationSection.MY_NOTES).toString()) },
                    onClick = { onSectionClick(RegulationSection.MY_NOTES) },
                )
                if (state.publications.isNotEmpty()) {
                    GroupDivider()
                    DeckWatchListRow(
                        title = stringResource(R.string.notes_publications),
                        trailing = {
                            Icon(
                                imageVector = if (publicationsExpanded) {
                                    Icons.Filled.KeyboardArrowUp
                                } else {
                                    Icons.Filled.KeyboardArrowDown
                                },
                                contentDescription = stringResource(
                                    if (publicationsExpanded) {
                                        R.string.notes_publications_collapse
                                    } else {
                                        R.string.notes_publications_expand
                                    },
                                ),
                            )
                        },
                        onClick = { publicationsExpanded = !publicationsExpanded },
                    )
                    if (publicationsExpanded) {
                        state.publications.forEach { card ->
                            GroupDivider()
                            DeckWatchListRow(
                                title = card.title,
                                subtitle = card.citation,
                                onClick = { onCardClick(card.refKey) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One body of rules. The row is one target and one announcement. */
@Composable
private fun SectionRow(section: RegulationSection, count: Int, onClick: () -> Unit) {
    val title = stringResource(sectionTitleRes(section))
    val detail = stringResource(sectionDescriptionRes(section))
    val countLabel = stringResource(R.string.notes_card_count, count)
    DeckWatchListRow(
        title = title,
        subtitle = detail,
        onClick = onClick,
        leading = {
            Icon(
                imageVector = sectionIcon(section),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
        },
        trailing = { CountChip(text = count.toString()) },
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$title. $detail. $countLabel"
        },
    )
}

@Composable
private fun WayInTile(
    icon: ImageVector,
    title: String,
    detail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.CardCorner),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(modifier = Modifier.padding(Dimens.SpacingM)) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(TileIconSize))
            Text(
                text = title,
                style = sectionTextStyle(),
                modifier = Modifier.padding(top = Dimens.SpacingM),
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Dimens.SpacingXs),
            )
        }
    }
}

@Composable
private fun SearchResults(
    state: NotesHomeUiState,
    onCardClick: (String) -> Unit,
    onTypeClick: (String) -> Unit,
    onNoteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.results.isEmpty() && state.equipmentResults.isEmpty() && state.noteResults.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.SearchOff,
            title = stringResource(R.string.notes_search_none_title),
            body = stringResource(R.string.notes_search_no_results, state.query.trim()),
            modifier = modifier,
        )
        return
    }
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item(key = "count") {
            SectionHeader(text = stringResource(R.string.notes_search_results, state.results.size + state.equipmentResults.size + state.noteResults.size))
        }
        if (state.equipmentResults.isNotEmpty()) {
            item(key = "types-heading") { SectionHeader(text = stringResource(R.string.notes_section_equipment)) }
            items(state.equipmentResults, key = { "type-${it.typeKey}" }) { type ->
                DeckWatchListRow(title = type.nameEn, subtitle = type.nameTr, onClick = { onTypeClick(type.typeKey) })
            }
        }
        if (state.noteResults.isNotEmpty()) {
            item(key = "notes-heading") { SectionHeader(text = stringResource(R.string.notes_my_title)) }
            items(state.noteResults, key = { "note-${it.id}" }) { note ->
                DeckWatchListRow(title = note.title, subtitle = note.body.take(120), onClick = { onNoteClick(note.id) })
            }
        }
        if (state.results.isNotEmpty()) {
            item(key = "rules-heading") { SectionHeader(text = stringResource(R.string.notes_browse_rules)) }
        }
        items(items = state.results, key = { it.refKey }) { card ->
            SearchResultRow(card = card, onClick = { onCardClick(card.refKey) })
            HorizontalDivider()
        }
    }
}

@Composable
private fun SearchResultRow(
    card: RegulationCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DeckWatchListRow(
        title = card.citation,
        modifier = modifier,
        subtitle = card.title,
        onClick = onClick,
        titleIsTag = true,
        trailing = {
            CountChip(text = stringResource(sectionTitleRes(card.section)))
        },
    )
}

private val TileIconSize = 28.dp
