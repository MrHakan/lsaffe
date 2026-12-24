package com.deckwatch.feature.inspection.today

import app.cash.turbine.test
import com.deckwatch.core.model.ConditionGrade
import com.deckwatch.core.model.PlanShape
import com.deckwatch.core.model.Severity
import com.deckwatch.core.model.TaskStatus
import com.deckwatch.core.testing.FakeRepositories
import com.deckwatch.core.testing.TestData
import com.deckwatch.feature.inspection.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/** The start-of-watch brief and the ship it draws. */
class TodayTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = TestData.referenceDay
    private val fakes = FakeRepositories()

    private val hull = TestData.deck(
        id = "upper",
        vesselId = VESSEL,
        shortCode = "UD",
        levelIndex = 0,
        plan = TestData.deckPlan(shape = PlanShape.SHIP_HULL).copy(lengthRatio = 1f, bowAtTop = true),
    )
    private val bridge = TestData.deck(
        id = "bridge",
        vesselId = VESSEL,
        shortCode = "BR",
        levelIndex = 20,
        plan = TestData.deckPlan(shape = PlanShape.RECTANGLE).copy(lengthRatio = 0.2f, bowAtTop = true),
    )

    private fun item(id: String, deckId: String, posY: Float, condition: ConditionGrade = ConditionGrade.GOOD) =
        TestData.equipment(id = id, vesselId = VESSEL, deckId = deckId, tag = id, condition = condition).copy(posY = posY)

    @Test
    fun `the profile puts the bow to the right and the bridge on top`() {
        val profile = ShipProfile.of(listOf(hull, bridge), listOf(item("fwd", "upper", posY = 0.1f)), emptySet())

        assertThat(profile.decks.map { it.shortCode }).containsExactly("BR", "UD").inOrder()
        assertThat(profile.hullDeckIndex).isEqualTo(1)
        assertThat(profile.decks[1].ticks.single().along).isWithin(0.001f).of(0.9f)
        assertThat(profile.decks[0].to - profile.decks[0].from).isWithin(0.001f).of(0.2f)
    }

    @Test
    fun `a deck drawn bow-down is mirrored rather than drawn backwards`() {
        val flipped = hull.copy(plan = hull.plan.copy(bowAtTop = false))

        val profile = ShipProfile.of(listOf(flipped), listOf(item("fwd", "upper", posY = 0.9f)), emptySet())

        assertThat(profile.decks.single().ticks.single().along).isWithin(0.001f).of(0.9f)
    }

    @Test
    fun `only what needs someone is marked, and late outranks a grade`() {
        val profile = ShipProfile.of(
            decks = listOf(hull),
            equipment = listOf(
                item("fine", "upper", 0.5f),
                item("unchecked", "upper", 0.5f, ConditionGrade.NOT_CHECKED),
                item("watch", "upper", 0.5f, ConditionGrade.MONITOR),
                item("late", "upper", 0.5f, ConditionGrade.MONITOR),
            ),
            lateEquipmentIds = setOf("late"),
        )

        assertThat(profile.attentionCount).isEqualTo(2)
        assertThat(profile.decks.single().ticks.last().mark).isEqualTo(ProfileMark.LATE)
    }

    @Test
    fun `a ship with no hull-shaped deck is not given an invented one`() {
        assertThat(ShipProfile.of(listOf(bridge), emptyList(), emptySet()).hullDeckIndex).isNull()
    }

    @Test
    fun `the brief counts what the work list counts and offers the round left open`() = runTest {
        fakes.seed(
            vessel = TestData.vessel(id = VESSEL, isActive = true, safetyEquipmentCertExpiry = today + 40),
            decks = listOf(hull),
            equipmentItems = listOf(item("a", "upper", 0.4f), item("b", "upper", 0.6f)),
            recomputeDue = false,
        )
        fakes.maintenance.upsertInstances(
            listOf(
                TestData.taskInstance(id = "late", equipmentId = "a", dueDate = today - 9, windowCloses = today - 2, status = TaskStatus.OVERDUE),
                TestData.taskInstance(id = "week", equipmentId = "b", dueDate = today + 3, windowCloses = today + 6, status = TaskStatus.DUE_SOON),
            ),
        )
        fakes.inspections.upsertRound(TestData.round(id = "finished", vesselId = VESSEL).copy(startedAt = 9L, completedAt = 10L))
        fakes.inspections.upsertRound(TestData.round(id = "open", vesselId = VESSEL).copy(startedAt = 5L, completedAt = null))
        fakes.inspections.upsertDeficiency(TestData.deficiency(id = "minor", vesselId = VESSEL).copy(severity = Severity.MINOR))
        fakes.inspections.upsertDeficiency(
            TestData.deficiency(id = "major", vesselId = VESSEL).copy(severity = Severity.MAJOR, equipmentId = "a"),
        )

        viewModel().uiState.test {
            var state = awaitItem()
            while (state.loading || state.deficiencyCount < 2 || state.lateCount == 0) state = awaitItem()

            assertThat(state.lateCount).isEqualTo(1)
            assertThat(state.weekCount).isEqualTo(1)
            assertThat(state.openRound?.id).isEqualTo("open")
            assertThat(state.deficiencies.map { it.deficiency.id }).containsExactly("major", "minor").inOrder()
            assertThat(state.deficiencies.first().equipmentTag).isEqualTo("a")
            assertThat(state.daysToCertExpiry).isEqualTo(40)
            assertThat(state.profile.decks.single().attentionCount).isEqualTo(1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `with no vessel the page asks for one instead of reporting an empty ship`() = runTest {
        viewModel().uiState.test {
            var state = awaitItem()
            while (state.loading) state = awaitItem()

            assertThat(state.hasVessel).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun viewModel() = TodayViewModel(
        vesselRepository = fakes.vessels,
        equipmentRepository = fakes.equipment,
        maintenanceRepository = fakes.maintenance,
        inspectionRepository = fakes.inspections,
        referenceRepository = fakes.reference,
        today = { today },
    )

    private companion object {
        const val VESSEL = "vessel-1"
    }
}
