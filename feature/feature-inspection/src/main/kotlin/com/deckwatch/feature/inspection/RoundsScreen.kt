package com.deckwatch.feature.inspection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deckwatch.core.common.Dates
import com.deckwatch.core.designsystem.components.CountChip
import com.deckwatch.core.designsystem.components.DeckWatchListRow
import com.deckwatch.core.designsystem.components.EmptyState
import com.deckwatch.core.designsystem.components.PrimaryFab
import com.deckwatch.core.designsystem.components.StatusChip
import com.deckwatch.core.designsystem.theme.ConditionColors
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.model.Round

/**
 * Round history plus the start-a-round flow — §6.7, and the list-mode sweep §7.1 C requires.
 *
 * One primary action: "Start round" (DESIGN_OVERHAUL rule 1). Starting a round materialises it from
 * a bundled template (§19 (5)) and drops straight into the run screen, because the officer taps
 * "start" while already standing at the first item.
 *
 * @param onBack null while the screen is a page of the Work tab, which has nothing to go back to.
 * @param openRoundId resume this round straight away — the "Continue" button on Today.
 * @param startNew open the template picker straight away — the "Start" button on Today.
 * @param tabs the Work tab's page switcher, drawn under the bar.
 */
@Composable
fun RoundsScreen(
    onBack: (() -> Unit)? = {},
    modifier: Modifier = Modifier,
    openRoundId: String? = null,
    startNew: Boolean = false,
    onAddVessel: () -> Unit = {},
    tabs: @Composable () -> Unit = {},
    viewModel: RoundsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val turkish = isTurkishLocale()
    LaunchedEffect(turkish) { viewModel.setTurkish(turkish) }

    var runningRoundId by rememberSaveable { mutableStateOf(openRoundId) }
    var pickerOpen by rememberSaveable { mutableStateOf(startNew) }
    val snackbarHostState = remember { SnackbarHostState() }
    val noMatchMessage = stringResource(R.string.rounds_no_matching_equipment)

    LaunchedEffect(event) {
        when (val current = event) {
            is RoundsEvent.Started -> {
                runningRoundId = current.roundId
                viewModel.consumeEvent()
            }

            RoundsEvent.NoMatchingEquipment -> {
                snackbarHostState.showSnackbar(noMatchMessage)
                viewModel.consumeEvent()
            }

            null -> Unit
        }
    }

    val activeRound = runningRoundId
    if (activeRound != null) {
        RoundRunScreen(
            roundId = activeRound,
            // Opened straight into a round from Today, back goes to Today; otherwise to the history.
            onBack = { if (openRoundId != null && onBack != null) onBack() else runningRoundId = null },
            modifier = modifier,
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            WorkTopBar(
                title = stringResource(R.string.rounds_title),
                onBack = onBack,
                onAddVessel = onAddVessel,
            )
        },
        floatingActionButton = {
            // The empty state carries the same button; two of them would be two primary actions.
            if (state.hasVessel && state.rounds.isNotEmpty()) {
                PrimaryFab(
                    text = stringResource(R.string.rounds_start),
                    icon = Icons.Filled.PlayArrow,
                    onClick = { pickerOpen = true },
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            tabs()
            when {
                state.loading -> Unit

                !state.hasVessel -> EmptyState(
                    icon = Icons.Filled.PlayArrow,
                    title = stringResource(R.string.due_no_vessel_title),
                    body = stringResource(R.string.due_no_vessel),
                )

                state.rounds.isEmpty() -> EmptyState(
                    icon = Icons.Filled.PlayArrow,
                    title = stringResource(R.string.rounds_empty_title),
                    body = stringResource(R.string.rounds_empty),
                    actionLabel = stringResource(R.string.rounds_start),
                    onAction = { pickerOpen = true },
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = Dimens.SpacingS, bottom = Dimens.FabClearance),
                ) {
                    items(state.rounds, key = { it.id }) { round ->
                        RoundHistoryRow(
                            round = round,
                            onClick = { runningRoundId = round.id },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    // Waits for the catalogue: opened from Today, the picker would otherwise come up empty.
    if (pickerOpen && !state.loading) {
        StartRoundDialog(
            templates = state.templates,
            onDismiss = { pickerOpen = false },
            onStart = { templateKey, performedBy ->
                pickerOpen = false
                viewModel.startRound(templateKey, performedBy)
            },
        )
    }
}

@Composable
private fun RoundHistoryRow(round: Round, onClick: () -> Unit) {
    val progress = if (round.itemCount > 0) round.doneCount.toFloat() / round.itemCount else 0f
    val dates = listOfNotNull(
        stringResource(R.string.rounds_started, Dates.formatIso(round.startedAt.epochMillisToDay())),
        round.completedAt?.let {
            stringResource(R.string.rounds_completed, Dates.formatIso(it.epochMillisToDay()))
        },
        round.performedBy.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    Column(modifier = Modifier.fillMaxWidth()) {
        DeckWatchListRow(
            title = round.title,
            subtitle = "${stringResource(R.string.rounds_progress, round.doneCount, round.itemCount)}\n$dates",
            onClick = onClick,
            trailing = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
                ) {
                    if (round.completedAt == null) {
                        StatusChip(
                            text = stringResource(R.string.rounds_in_progress),
                            color = ConditionColors.Monitor,
                        )
                    }
                    if (round.deficiencyCount > 0) {
                        StatusChip(
                            text = stringResource(R.string.rounds_deficiency_count, round.deficiencyCount),
                            color = ConditionColors.Defective,
                        )
                    }
                }
            },
        )
        LinearProgressIndicator(
            progress = { progress },
            trackColor = MaterialTheme.colorScheme.secondaryContainer,
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.SpacingL, vertical = Dimens.SpacingXs),
        )
    }
}

@Composable
private fun StartRoundDialog(
    templates: List<RoundTemplateOption>,
    onDismiss: () -> Unit,
    onStart: (templateKey: String, performedBy: String) -> Unit,
) {
    val turkish = isTurkishLocale()
    var selected by rememberSaveable { mutableStateOf(templates.firstOrNull()?.key) }
    var performedBy by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rounds_pick_template)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = PickerMaxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (templates.isEmpty()) {
                    Text(
                        text = stringResource(R.string.rounds_no_templates),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                templates.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.TouchTargetMin)
                            .clickable { selected = option.key }
                            .padding(vertical = Dimens.SpacingXs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingS),
                    ) {
                        RadioButton(
                            selected = option.key == selected,
                            onClick = { selected = option.key },
                        )
                        Text(
                            text = option.title.resolve(turkish),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        CountChip(text = stringResource(R.string.rounds_template_matches, option.matchCount))
                    }
                }
                DialogField(
                    value = performedBy,
                    onValueChange = { performedBy = it },
                    label = stringResource(R.string.rounds_performed_by),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = selected != null,
                modifier = Modifier.heightIn(min = Dimens.TouchTargetMin),
                onClick = { selected?.let { onStart(it, performedBy) } },
            ) {
                Text(stringResource(R.string.rounds_start))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.TouchTargetMin),
            ) {
                Text(stringResource(R.string.insp_action_cancel))
            }
        },
    )
}

/** Epoch-millis to epoch-days for display — round stamps are millis (§6.7), dates are days (§6). */
internal fun Long.epochMillisToDay(): Long = Math.floorDiv(this, MILLIS_PER_DAY)

private const val MILLIS_PER_DAY = 86_400_000L
private val PickerMaxHeight = 380.dp
