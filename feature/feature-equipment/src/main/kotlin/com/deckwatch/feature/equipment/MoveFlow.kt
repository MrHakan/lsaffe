package com.deckwatch.feature.equipment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.model.Deck
import com.deckwatch.core.model.Zone

/**
 * Moving an item: which deck, then which zone of it — §6.5.
 *
 * Shared by the sheet and the full record. The record's menu offered "Move to deck" and handed it to a
 * callback nobody had supplied, so it closed the menu and did nothing.
 */
@Composable
internal fun MoveFlow(viewModel: EquipmentSheetViewModel, onFinished: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val decks by viewModel.decks.collectAsStateWithLifecycle()
    val zones by viewModel.zonesForMove.collectAsStateWithLifecycle()
    var chosenDeckId by remember { mutableStateOf<String?>(null) }

    val deckId = chosenDeckId
    if (deckId == null) {
        MoveToDeckDialog(
            decks = decks,
            currentDeckId = state.equipment?.deckId,
            onPick = { picked ->
                if (picked == null) {
                    // Landed for service: no deck, so no zone to ask about.
                    viewModel.moveToDeck(null)
                    onFinished()
                } else {
                    chosenDeckId = picked
                    viewModel.selectDeckForMove(picked)
                }
            },
            onDismiss = onFinished,
        )
    } else {
        MoveToZoneDialog(
            zones = zones,
            currentZoneId = state.equipment?.zoneId,
            onPick = { zoneId ->
                viewModel.selectDeckForMove(null)
                viewModel.moveToDeck(deckId, zoneId)
                onFinished()
            },
            onBack = {
                chosenDeckId = null
                viewModel.selectDeckForMove(null)
            },
        )
    }
}

/**
 * Second step of the move: which zone of that deck — §6.4. Always offers "no zone", because a deck
 * without drawn zones is normal and an item does not have to sit in one.
 */
@Composable
private fun MoveToZoneDialog(
    zones: List<Zone>,
    currentZoneId: String?,
    onPick: (String?) -> Unit,
    onBack: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onBack,
        title = { Text(stringResource(R.string.equip_move_zone_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DeckChoiceRow(
                    label = stringResource(R.string.equip_move_zone_none),
                    selected = currentZoneId == null,
                    onClick = { onPick(null) },
                )
                zones.forEach { zone ->
                    DeckChoiceRow(
                        label = zone.name,
                        selected = zone.id == currentZoneId,
                        onClick = { onPick(zone.id) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onBack) { Text(stringResource(R.string.equip_move_zone_back)) }
        },
    )
}

/**
 * Where does this item live? — §6.5.
 *
 * The list is the vessel's decks in stack order plus "unplaced", which is where an item goes when
 * it is landed for service. Zones are not offered: a zone belongs to a deck plan, and picking one
 * without seeing the plan would be guessing.
 */
@Composable
private fun MoveToDeckDialog(
    decks: List<Deck>,
    currentDeckId: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.equip_move_deck_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (decks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.equip_move_deck_none),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                decks.forEach { deck ->
                    DeckChoiceRow(
                        label = deck.name,
                        selected = deck.id == currentDeckId,
                        onClick = { onPick(deck.id) },
                    )
                }
                DeckChoiceRow(
                    label = stringResource(R.string.equip_move_deck_unplaced),
                    selected = currentDeckId == null,
                    onClick = { onPick(null) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.equip_cancel)) }
        },
    )
}

@Composable
internal fun DeckChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.TouchTargetMin)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = Dimens.SpacingXs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingS),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
