package com.deckwatch.feature.inspection.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deckwatch.core.common.Dates
import com.deckwatch.core.common.repository.EquipmentRepository
import com.deckwatch.core.common.repository.InspectionRepository
import com.deckwatch.core.common.repository.MaintenanceRepository
import com.deckwatch.core.common.repository.ReferenceRepository
import com.deckwatch.core.common.repository.VesselRepository
import com.deckwatch.core.model.Deficiency
import com.deckwatch.core.model.Round
import com.deckwatch.core.model.Vessel
import com.deckwatch.feature.inspection.DueBucketing
import com.deckwatch.feature.inspection.DueProjection
import com.deckwatch.feature.inspection.DueRow
import com.deckwatch.feature.inspection.DueSegment
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/** One open deficiency as the brief shows it. */
data class TodayDeficiency(val deficiency: Deficiency, val equipmentTag: String?)

/** The start-of-watch brief for one vessel. */
data class TodayUiState(
    val loading: Boolean = true,
    val hasVessel: Boolean = false,
    /** Epoch-day the brief was computed against. */
    val today: Long = 0L,
    val profile: ShipProfile = ShipProfile(),
    val lateCount: Int = 0,
    val weekCount: Int = 0,
    /** How many of the late jobs have never been recorded at all — see [DueRow.isUnrecorded]. */
    val unrecordedCount: Int = 0,
    /** The first few of each; the counts above are the whole truth. */
    val late: List<DueRow> = emptyList(),
    val week: List<DueRow> = emptyList(),
    /** What comes after this week, shown only when nothing nearer is owed. */
    val next: DueRow? = null,
    val deficiencyCount: Int = 0,
    val deficiencies: List<TodayDeficiency> = emptyList(),
    /** The most recently started round that has not been finished. */
    val openRound: Round? = null,
    /** Epoch-days; null when the vessel record has none. */
    val certExpiry: Long? = null,
) {
    val hasEquipment: Boolean get() = profile.itemCount > 0
    val daysToCertExpiry: Long? get() = certExpiry?.minus(today)
}

/**
 * Today — what this ship needs from the officer coming on watch.
 *
 * It owns no data and writes none. Everything on it is a projection of the work list, the round
 * history and the deficiency register, computed by the same functions those screens use, so the brief
 * cannot disagree with the screen it links to.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel(
    private val vesselRepository: VesselRepository,
    private val equipmentRepository: EquipmentRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val inspectionRepository: InspectionRepository,
    private val referenceRepository: ReferenceRepository,
    private val today: () -> Long,
) : ViewModel() {

    /** The graph's entry point; the clock is ambient state, not a dependency to be bound. */
    @Inject
    constructor(
        vesselRepository: VesselRepository,
        equipmentRepository: EquipmentRepository,
        maintenanceRepository: MaintenanceRepository,
        inspectionRepository: InspectionRepository,
        referenceRepository: ReferenceRepository,
    ) : this(
        vesselRepository = vesselRepository,
        equipmentRepository = equipmentRepository,
        maintenanceRepository = maintenanceRepository,
        inspectionRepository = inspectionRepository,
        referenceRepository = referenceRepository,
        today = Dates::todayEpochDay,
    )

    val uiState: StateFlow<TodayUiState> = vesselRepository.observeActiveVessel()
        .flatMapLatest { vessel -> if (vessel == null) flowOf(TodayUiState(loading = false)) else brief(vessel) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
            initialValue = TodayUiState(),
        )

    private fun brief(vessel: Vessel): Flow<TodayUiState> {
        val catalogue = combine(
            maintenanceRepository.observeTaskDefinitions(),
            referenceRepository.observeEquipmentTypes(),
        ) { definitions, types -> definitions to types }
        val work = combine(
            vesselRepository.observeDecks(vessel.id),
            equipmentRepository.observeEquipment(vessel.id),
            maintenanceRepository.observeOpenInstancesForVessel(vessel.id),
            maintenanceRepository.observeCompletedTasks(vessel.id),
            catalogue,
        ) { decks, equipment, instances, completed, (definitions, types) ->
            val now = today()
            val rows = DueBucketing.sortForWorkList(
                DueProjection.rows(
                    instances = instances,
                    equipment = equipment,
                    decks = decks,
                    definitions = definitions,
                    types = types,
                    completed = completed,
                    todayEpochDay = now,
                    certExpiry = vessel.safetyEquipmentCertExpiry,
                ),
            )
            val late = rows.filter { it.segment == DueSegment.OVERDUE }
            val week = rows.filter { it.segment == DueSegment.THIS_WEEK }
            TodayUiState(
                loading = false,
                hasVessel = true,
                today = now,
                profile = ShipProfile.of(decks, equipment, late.mapTo(mutableSetOf()) { it.equipmentId }),
                lateCount = late.size,
                weekCount = week.size,
                unrecordedCount = late.count { it.isUnrecorded },
                late = late.take(LATE_SHOWN),
                week = week.take(WEEK_SHOWN),
                next = rows.firstOrNull { it.segment == DueSegment.THIS_MONTH || it.segment == DueSegment.BEFORE_SURVEY },
                certExpiry = vessel.safetyEquipmentCertExpiry,
            ) to equipment.associate { it.id to it.tag }
        }
        return combine(
            work,
            inspectionRepository.observeOpenDeficiencies(vessel.id),
            inspectionRepository.observeRounds(vessel.id),
        ) { (state, tags), deficiencies, rounds ->
            state.copy(
                deficiencyCount = deficiencies.size,
                deficiencies = deficiencies
                    .sortedWith(compareByDescending<Deficiency> { it.severity }.thenBy { it.raisedDate })
                    .take(DEFICIENCIES_SHOWN)
                    .map { TodayDeficiency(it, it.equipmentId?.let(tags::get)) },
                openRound = rounds.filter { it.completedAt == null }.maxByOrNull { it.startedAt },
            )
        }
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
        const val LATE_SHOWN = 5
        const val WEEK_SHOWN = 4
        const val DEFICIENCIES_SHOWN = 3
    }
}
