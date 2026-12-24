package com.deckwatch.core.designsystem.components

/**
 * UI labels for [RegulationCardView] so feature modules can localise them
 * (core-designsystem carries no string resources).
 */
data class RegulationCardLabels(
    val what: String = "What",
    val howOften: String = "How often",
    val byWhom: String = "By whom",
    val evidence: String = "Evidence",
    val flagNotes: String = "Flag notes",
    val appliesTo: String = "Applies to",
    val verifyStrip: String = "Verify against the current instrument",
    val revisionPrefix: String = "Captured",
)
