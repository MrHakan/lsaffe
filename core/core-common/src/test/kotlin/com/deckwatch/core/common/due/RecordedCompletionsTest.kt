package com.deckwatch.core.common.due

import com.deckwatch.core.model.EquipmentType
import com.deckwatch.core.model.IntervalKind
import com.deckwatch.core.model.TaskInstance
import com.deckwatch.core.model.TaskStatus
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/** A "last done" date on the record counts as a completion — §11.1 (2). */
class RecordedCompletionsTest {

    private val today = day(2026, 12, 23)
    private val engine = DueEngine { today }

    private val definitions = mapOf(
        ANNUAL to taskDefinition(key = ANNUAL, intervalKind = IntervalKind.ANNUAL),
        DYNAMIC to taskDefinition(key = DYNAMIC, intervalKind = IntervalKind.FIVE_YEARLY),
    )

    private fun type(vararg taskKeys: String): EquipmentType =
        Extinguisher.type.copy(taskKeys = taskKeys.toList(), attributeSchema = emptyList())

    private fun dueDateOf(
        attributesJson: String,
        taskKey: String = ANNUAL,
        existing: List<TaskInstance> = emptyList(),
    ): Long = engine.computeForEquipment(
        equipment = equipment(attributesJson = attributesJson, installedDate = day(2019, 6, 23)),
        type = type(taskKey),
        definitions = definitions,
        existingInstances = existing,
        vessel = VesselDueContext(),
        todayEpochDay = today,
    ).instancesToUpsert.single { it.taskKey == taskKey }.dueDate

    @Test
    fun `the recorded service date schedules the next one, not the installation date`() {
        val serviced = day(2026, 11, 2)

        assertThat(dueDateOf("""{"lastAnnualServiceDate":$serviced}""")).isEqualTo(day(2027, 11, 2))
        // What every register saw before: one year after a 2019 installation, years overdue.
        assertThat(dueDateOf("{}")).isEqualTo(day(2020, 6, 23))
    }

    @Test
    fun `the later of the record and the completed job wins, whichever it is`() {
        val item = equipment(attributesJson = "{}")
        fun done(on: Long) = TaskInstance(
            id = "done",
            equipmentId = item.id,
            taskKey = ANNUAL,
            dueDate = on,
            windowOpens = on,
            windowCloses = on,
            status = TaskStatus.DONE,
            completedDate = on,
            createdAt = 0L,
            updatedAt = 0L,
        )
        val recorded = """{"lastAnnualServiceDate":${day(2026, 3, 1)}}"""

        assertThat(dueDateOf(recorded, existing = listOf(done(day(2026, 9, 1))))).isEqualTo(day(2027, 9, 1))
        assertThat(dueDateOf(recorded, existing = listOf(done(day(2025, 9, 1))))).isEqualTo(day(2027, 3, 1))
    }

    @Test
    fun `renewing a brake lining is not a dynamic test of the brake`() {
        // The two names share a word, and matching on it would have hidden a statutory test.
        val relined = """{"lastBrakeLiningRenewalDate":${day(2026, 12, 1)}}"""

        assertThat(dueDateOf(relined, taskKey = DYNAMIC)).isEqualTo(day(2024, 6, 23))
        assertThat(RecordedCompletions.taskFor("lastShoreTestDate", listOf("EPIRB_ANNUAL_PERFORMANCE_TEST"))).isNull()
    }

    @Test
    fun `a date in the future is a typing error, not a completion`() {
        assertThat(dueDateOf("""{"lastAnnualServiceDate":${today + 1}}""")).isEqualTo(day(2020, 6, 23))
    }

    @Test
    fun `a last inspection that could mean two tasks anchors neither`() {
        val monthly = "LSA_MONTHLY_CHECKLIST_INSPECTION"
        val weekly = "SC_WEEKLY_VISUAL_INSPECTION"

        assertThat(RecordedCompletions.taskFor("lastInspectionDate", listOf(monthly))).isEqualTo(monthly)
        assertThat(RecordedCompletions.taskFor("lastInspectionDate", listOf(monthly, weekly))).isNull()
    }

    @Test
    fun `text, blanks and broken JSON record nothing`() {
        for (attributes in listOf("not json", """{"lastAnnualServiceDate":null}""", """{"lastAnnualServiceDate":"soon"}""")) {
            assertThat(RecordedCompletions.of(attributes, listOf(ANNUAL), today)).isEmpty()
        }
    }

    private companion object {
        const val ANNUAL = "FE_ANNUAL_SERVICE"
        const val DYNAMIC = "WINCH_BRAKE_DYNAMIC_TEST"
    }
}
