package com.deckwatch.feature.inspection.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deckwatch.core.common.Dates
import com.deckwatch.core.designsystem.components.CountChip
import com.deckwatch.core.designsystem.components.DeckWatchListRow
import com.deckwatch.core.designsystem.components.DeckWatchTopBar
import com.deckwatch.core.designsystem.components.EmptyState
import com.deckwatch.core.designsystem.components.GroupDivider
import com.deckwatch.core.designsystem.components.ListGroup
import com.deckwatch.core.designsystem.components.PrimaryButton
import com.deckwatch.core.designsystem.components.SectionHeader
import com.deckwatch.core.designsystem.components.SeverityChip
import com.deckwatch.core.designsystem.components.StatusChip
import com.deckwatch.core.designsystem.components.dueColor
import com.deckwatch.core.designsystem.theme.ConditionColors
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.model.Round
import com.deckwatch.feature.inspection.DueRow
import com.deckwatch.feature.inspection.JobRow
import com.deckwatch.feature.inspection.R
import com.deckwatch.feature.inspection.isTurkishLocale
import com.deckwatch.feature.inspection.labelOf
import com.deckwatch.feature.vessel.selector.VesselSelector
import java.time.format.DateTimeFormatter

/**
 * Today — the page the app opens on.
 *
 * It reads in the order a watch is handed over: what is wrong and where on the ship, the round that
 * is waiting, the jobs that are late, the ones coming this week, what is still open, and when the
 * certificate runs out. Each block links to the screen that owns it, and none of them can be edited
 * here — a brief that can be changed is not a brief.
 *
 * One primary action (DESIGN_OVERHAUL rule 1): the round. It is what an officer opening the app on
 * deck is about to do, and it used to be two taps deep in an overflow menu.
 */
@Composable
fun TodayScreen(
    modifier: Modifier = Modifier,
    onOpenEquipment: (String) -> Unit = {},
    onOpenVessel: () -> Unit = {},
    onOpenWork: () -> Unit = {},
    onOpenDeficiencies: () -> Unit = {},
    onStartRound: () -> Unit = {},
    onContinueRound: (String) -> Unit = {},
    onCreateVessel: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier,
        topBar = {
            DeckWatchTopBar(
                title = stringResource(R.string.today_title),
                titleContent = { VesselSelector(onAddVessel = onCreateVessel) },
                actions = actions,
            )
        },
    ) { padding ->
        when {
            state.loading -> Unit

            !state.hasVessel -> EmptyState(
                icon = Icons.Filled.DirectionsBoat,
                title = stringResource(R.string.due_no_vessel_title),
                body = stringResource(R.string.today_no_vessel),
                actionLabel = stringResource(R.string.today_create_vessel),
                onAction = onCreateVessel,
                modifier = Modifier.padding(padding),
            )

            else -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(bottom = Dimens.SpacingXl),
            ) {
                item(key = "headline") { Headline(state = state, onOpenVessel = onOpenVessel) }
                if (state.hasEquipment) {
                    item(key = "round") {
                        RoundBlock(round = state.openRound, onStart = onStartRound, onContinue = onContinueRound)
                    }
                }
                jobs(
                    key = "late",
                    title = R.string.today_late,
                    rows = state.late,
                    total = state.lateCount,
                    onOpenEquipment = onOpenEquipment,
                    onSeeAll = onOpenWork,
                )
                jobs(
                    key = "week",
                    title = R.string.today_week,
                    rows = state.week,
                    total = state.weekCount,
                    onOpenEquipment = onOpenEquipment,
                    onSeeAll = onOpenWork,
                )
                val next = state.next
                if (next != null && state.lateCount == 0 && state.weekCount == 0) {
                    jobs(
                        key = "next",
                        title = R.string.today_next,
                        rows = listOf(next),
                        total = 1,
                        onOpenEquipment = onOpenEquipment,
                        onSeeAll = onOpenWork,
                    )
                }
                if (state.deficiencyCount > 0) {
                    item(key = "deficiencies") { Deficiencies(state = state, onOpen = onOpenDeficiencies) }
                }
                state.daysToCertExpiry?.let { days ->
                    item(key = "certificate") {
                        Certificate(expiry = state.certExpiry ?: 0L, days = days, onOpen = onOpenWork)
                    }
                }
            }
        }
    }
}

/** What is wrong, in one line, over the picture of where. */
@Composable
private fun Headline(state: TodayUiState, onOpenVessel: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = Dimens.SpacingM)) {
        Column(modifier = Modifier.padding(horizontal = Dimens.SpacingXs)) {
            Text(
                text = todayLabel(state.today),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (state.lateCount > 0) {
                    pluralStringResource(R.plurals.today_headline_late, state.lateCount, state.lateCount)
                } else {
                    stringResource(R.string.today_headline_clear)
                },
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            if (state.unrecordedCount > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.today_headline_unrecorded,
                        state.unrecordedCount,
                        state.unrecordedCount,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = if (state.weekCount > 0) {
                    pluralStringResource(R.plurals.today_headline_week, state.weekCount, state.weekCount)
                } else {
                    stringResource(R.string.today_headline_week_none)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!state.profile.isEmpty) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.SpacingM),
                shape = RoundedCornerShape(Dimens.CardCorner),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(Dimens.Hairline, MaterialTheme.colorScheme.outlineVariant),
            ) {
                ShipProfileView(
                    profile = state.profile,
                    description = profileDescription(state.profile),
                    onClick = onOpenVessel,
                )
            }
        }
        if (!state.hasEquipment) {
            Text(
                text = stringResource(R.string.today_no_equipment),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.SpacingXs, vertical = Dimens.SpacingM),
            )
            PrimaryButton(onClick = onOpenVessel, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.today_open_vessel))
            }
        }
    }
}

/** The drawing in words: the totals, then every deck that has something on it. */
@Composable
private fun profileDescription(profile: ShipProfile): String {
    val total = stringResource(R.string.today_profile_summary, profile.decks.size, profile.itemCount, profile.attentionCount)
    val decks = profile.decks
        .filter { it.attentionCount > 0 }
        .map { stringResource(R.string.today_profile_deck, it.name, it.attentionCount) }
    return (listOf(total) + decks).joinToString(". ")
}

@Composable
private fun RoundBlock(round: Round?, onStart: () -> Unit, onContinue: (String) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = Dimens.SpacingM).padding(top = Dimens.SpacingM)) {
        if (round == null) {
            PrimaryButton(onClick = onStart, icon = Icons.Filled.PlayArrow, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.today_start_round))
            }
            return@Column
        }
        Text(
            text = "${round.title} · ${stringResource(R.string.rounds_progress, round.doneCount, round.itemCount)}",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = Dimens.SpacingXs),
        )
        LinearProgressIndicator(
            progress = { if (round.itemCount > 0) round.doneCount.toFloat() / round.itemCount else 0f },
            trackColor = MaterialTheme.colorScheme.secondaryContainer,
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.SpacingS)
                .heightIn(min = ProgressHeight),
        )
        PrimaryButton(
            onClick = { onContinue(round.id) },
            icon = Icons.Filled.PlayArrow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.today_continue_round))
        }
    }
}

@Suppress("LongParameterList") // One block of the brief; the caller is the only one that builds it.
private fun LazyListScope.jobs(
    key: String,
    title: Int,
    rows: List<DueRow>,
    total: Int,
    onOpenEquipment: (String) -> Unit,
    onSeeAll: () -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = key) {
        SectionHeader(
            text = stringResource(title),
            trailing = {
                if (total > rows.size) SeeAll(total = total, onClick = onSeeAll) else CountChip(total.toString())
            },
        )
        ListGroup {
            Separated(rows) { row -> JobRow(row = row, onClick = { onOpenEquipment(row.equipmentId) }) }
        }
    }
}

@Composable
private fun Deficiencies(state: TodayUiState, onOpen: () -> Unit) {
    SectionHeader(
        text = stringResource(R.string.today_deficiencies),
        trailing = { SeeAll(total = state.deficiencyCount, onClick = onOpen) },
    )
    ListGroup {
        Separated(state.deficiencies) { row ->
            DeckWatchListRow(
                title = row.deficiency.title,
                subtitle = listOfNotNull(
                    row.equipmentTag,
                    row.deficiency.targetDate?.let { stringResource(R.string.deficiency_target, Dates.formatIso(it)) },
                ).joinToString(" · "),
                spine = ConditionColors.of(row.deficiency.severity),
                onClick = onOpen,
                trailing = {
                    SeverityChip(severity = row.deficiency.severity, text = labelOf(row.deficiency.severity))
                },
            )
        }
    }
}

@Composable
private fun Certificate(expiry: Long, days: Long, onOpen: () -> Unit) {
    SectionHeader(text = stringResource(R.string.today_certificate))
    ListGroup {
        DeckWatchListRow(
            title = stringResource(R.string.today_certificate_name),
            subtitle = stringResource(R.string.today_certificate_expiry, Dates.formatIso(expiry)),
            onClick = onOpen,
            trailing = {
                StatusChip(
                    text = if (days < 0) {
                        stringResource(R.string.today_certificate_expired)
                    } else {
                        pluralStringResource(R.plurals.today_certificate_days, days.toInt(), days.toInt())
                    },
                    color = dueColor(days, warnWithinDays = CertificateWarningDays),
                    filled = days < 0,
                )
            },
        )
    }
}

@Composable
private fun SeeAll(total: Int, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.heightIn(min = Dimens.TouchTargetMin)) {
        Text(stringResource(R.string.today_see_all, total))
    }
}

@Composable
private fun <T> ColumnScope.Separated(items: List<T>, row: @Composable ColumnScope.(T) -> Unit) {
    items.forEachIndexed { index, item ->
        if (index > 0) GroupDivider()
        row(item)
    }
}

/** The day in words, in the app's own language rather than the phone's. */
@Composable
private fun todayLabel(epochDay: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = if (isTurkishLocale()) "d MMMM yyyy EEEE" else "EEEE d MMMM yyyy"
    return Dates.epochDayToLocalDate(epochDay).format(DateTimeFormatter.ofPattern(pattern, locale))
}

/** A renewal survey is booked about three months out, so that is when the date starts to matter. */
private const val CertificateWarningDays = 90L
private val ProgressHeight = 6.dp
