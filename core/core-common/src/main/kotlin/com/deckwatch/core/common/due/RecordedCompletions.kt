package com.deckwatch.core.common.due

/**
 * The "last done" dates an officer types on an equipment record, read as completions — §9.3, §11.1.
 *
 * A form has always shown the consequence of such a date as it is typed ("→ next annual service
 * 2027-03-12"), but the engine then scheduled from the *installation* date instead, because only a
 * completed task instance counted as a completion. An extinguisher installed in 2019 and serviced last
 * month was therefore listed as years overdue the moment it was saved. This is the one place that says
 * which date answers which task, used by the preview and by the engine, so the two cannot differ.
 *
 * ### Why a table and not a rule
 *
 * The link used to be guessed from shared words in the two names, and the guesses were close enough to
 * be dangerous: *brake lining last renewed* matched the winch **dynamic test**, and an EPIRB's *shore
 * test* matched its annual **performance test**. As a preview that was misleading; as a completion it
 * would have hidden statutory work that had not been done. So every pair below was read against the
 * task it names, and a date that is not listed anchors nothing — a missing schedule shows up as work,
 * a wrong one does not show up at all (§8.5).
 *
 * Deliberately absent, because the words differ in a way that matters: `lastBrakeLiningRenewalDate`,
 * `lastShoreTestDate`, `lastBumpTestDate`, `lastFunctionTestDate`, `lastCylinderHydroTestDate`
 * (boat air-support cylinders, not SCBA), and `lastTestDate`.
 */
object RecordedCompletions {

    private val TASKS_BY_ATTRIBUTE: Map<String, Set<String>> = mapOf(
        "lastAirPressureTestDate" to setOf("IS_AIR_PRESSURE_TEST"),
        "lastAnnualExamDate" to setOf("SC_ANNUAL_THOROUGH_EXAM"),
        "lastAnnualPerformanceTestDate" to setOf("EPIRB_ANNUAL_PERFORMANCE_TEST"),
        "lastAnnualServiceDate" to setOf("FE_ANNUAL_SERVICE"),
        "lastContentCheckDate" to setOf("FIXED_GAS_CONTENT_CHECK"),
        "lastDischargeTestDate" to setOf("FE_FIVE_YEARLY_DISCHARGE"),
        "lastFiveYearlyOverloadTestDate" to setOf("RG_FIVE_YEARLY_OVERLOAD_TEST"),
        "lastFullTestDate" to setOf("FD_FIVE_YEARLY_FULL_TEST"),
        "lastHoseReplacementDate" to setOf("FIXED_SYSTEM_HOSE_REPLACEMENT"),
        "lastHydrostaticSamplingDate" to setOf("CO2_CYLINDER_HYDROSTATIC_SAMPLING"),
        "lastHydrostaticTestDate" to setOf("SCBA_CYLINDER_HYDROSTATIC_TEST", "FE_TEN_YEARLY_HYDROSTATIC"),
        // Survival-craft gear owes both a weekly look and a monthly checklist, and "last inspection"
        // does not say which. Listing both makes that case ambiguous, and ambiguous anchors nothing.
        "lastInspectionDate" to setOf("LSA_MONTHLY_CHECKLIST_INSPECTION", "SC_WEEKLY_VISUAL_INSPECTION"),
        "lastMovedFromStowedDate" to setOf("LB_MONTHLY_MOVE_FROM_STOWED"),
        "lastPressureCheckDate" to setOf("SCBA_WEEKLY_CYLINDER_PRESSURE_CHECK"),
        "lastReplacementDate" to setOf("HRU_REPLACEMENT"),
        "lastSampleTestDate" to setOf("FD_MONTHLY_SAMPLE_TEST"),
        "lastServiceDate" to setOf("LJ_INFLATABLE_ANNUAL_SERVICE", "LR_ANNUAL_SERVICING"),
        "lastWeeklyRunDate" to setOf("LB_ENGINE_WEEKLY_RUN"),
        "lastWeeklyTestDate" to setOf("GEA_WEEKLY_TEST"),
        "lastWinchBrakeDynamicTestDate" to setOf("WINCH_BRAKE_DYNAMIC_TEST"),
    )

    /** Every attribute key that can stand for a completion — for the test that checks the catalogue. */
    val attributeKeys: Set<String> get() = TASKS_BY_ATTRIBUTE.keys

    /** Every task key the table names — for the same test. */
    val taskKeys: Set<String> get() = TASKS_BY_ATTRIBUTE.values.flatten().toSet()

    /**
     * The task a date attribute records the last performance of, among the ones this item owes, or
     * null when it names none of them or more than one.
     */
    fun taskFor(attributeKey: String, derivedTaskKeys: Collection<String>): String? =
        TASKS_BY_ATTRIBUTE[attributeKey]?.filter { it in derivedTaskKeys }?.singleOrNull()

    /**
     * Task key to the date it was last done, from an item's stored attributes.
     *
     * A date after [todayEpochDay] is ignored: nothing can have been *last done* tomorrow, and a
     * mistyped year must not push a job out of sight.
     */
    fun of(
        attributesJson: String,
        derivedTaskKeys: Collection<String>,
        todayEpochDay: Long,
    ): Map<String, Long> {
        val result = LinkedHashMap<String, Long>()
        for ((key, values) in AttributeLookup.parse(attributesJson, flagName = "")) {
            val task = taskFor(key, derivedTaskKeys) ?: continue
            val day = values.singleOrNull()?.toLongOrNull() ?: continue
            if (day <= todayEpochDay) result[task] = maxOf(day, result[task] ?: day)
        }
        return result
    }
}
