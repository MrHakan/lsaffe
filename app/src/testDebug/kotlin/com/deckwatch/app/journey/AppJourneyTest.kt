package com.deckwatch.app.journey

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.deckwatch.app.MainActivity
import com.deckwatch.core.model.ThemeMode
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What an officer does with the app, done to the whole app — §17.2.
 *
 * The unit tests hold each screen to its contract with a fake behind it. These hold the *wiring*: that
 * a control on one screen reaches the thing it names on another. Most of what the 0.2 overhaul found
 * broken was of that kind — a button handed to a callback nobody supplied — and no unit test can see
 * it, because each side is correct on its own.
 *
 * Native graphics, because the legacy text measurer gives a lazy list different rows from a phone's.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class AppJourneyTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val prepared = PreparedApp { it.leaveRoundOpen("Weekly FFE round", itemCount = 24, doneCount = 9) }

    @get:Rule(order = 2)
    val app = createAndroidComposeRule<MainActivity>()

    private val graph: HarnessEntryPoint
        get() = EntryPointAccessors.fromApplication(
            ApplicationProvider.getApplicationContext(),
            HarnessEntryPoint::class.java,
        )

    @Test
    fun `the app opens on what is wrong with the ship`() {
        app.awaitText("5 jobs are late")
        app.awaitText("Continue round")
    }

    @Test
    fun `every tab opens on its own content`() {
        app.awaitText("5 jobs are late")
        app.openTab("Vessel")
        app.awaitText("Tap a deck", substring = true)
        app.openTab("Work")
        app.awaitText("Deficiencies")
        app.openTab("Notes")
        app.awaitText("Equipment guide")
        app.openTab("More")
        app.awaitText("Vessel manager")
        app.openTab("Today")
        app.awaitText("5 jobs are late")
    }

    @Test
    fun `a late job on Today opens the equipment it is about`() {
        app.awaitText("FE-UD-06")
        app.onAllNodes(hasText("FE-UD-06") and hasClickAction()).onFirst().performScrollTo().performClick()

        app.awaitText("Condition")
        app.awaitText("Portable fire extinguisher — annual service")
    }

    @Test
    fun `a round left open resumes at the first item not yet checked`() {
        app.tapText("Continue round")

        app.awaitText("9 of 24 checked")
        val vesselId = runBlocking { graph.demoVessel().demoVesselId() }
        val firstUnchecked = runBlocking { graph.inspections().firstUncheckedTag(vesselId, graph.equipment()) }
        app.awaitText(firstUnchecked)
        app.tapText("Good")
        app.awaitText("10 of 24 checked")
    }

    @Test
    fun `finishing a round early asks first and can be refused`() {
        app.tapText("Continue round")
        app.awaitText("9 of 24 checked")
        app.tapText("Finish round")

        app.awaitText("15 items have not been checked", substring = true)
        app.tapText("Keep checking")

        val round = runBlocking {
            graph.inspections().observeRounds(graph.demoVessel().demoVesselId()).first().single()
        }
        assertThat(round.completedAt).isNull()
    }

    @Test
    fun `rounds and deficiencies are one tap from the job list`() {
        app.awaitText("5 jobs are late")
        app.openTab("Work")
        app.tapText("Rounds")
        app.awaitText("In progress")
        app.tapText("Deficiencies")
        app.awaitText("No.1 lifeboat aft hook reset indicator stiff")
    }

    @Test
    fun `equipment deleted by mistake can be put back`() {
        app.awaitText("5 jobs are late")
        app.openTab("Vessel")
        app.tapText("List")
        app.awaitText("Bridge Deck")
        app.tapText("FDP-01")
        app.awaitText("Take photo")
        app.onNodeWithText("Delete").performScrollTo().performClick()
        app.onAllNodes(hasText("Delete") and hasClickAction()).onLast().performClick()

        app.awaitText("FDP-01 deleted")
        app.tapText("Undo")

        app.waitUntil(WAIT_MILLIS) {
            runBlocking {
                graph.equipment().observeEquipment(graph.demoVessel().demoVesselId()).first().any { it.tag == "FDP-01" }
            }
        }
    }

    @Test
    fun `the vessel selector's last row really adds a vessel`() {
        app.awaitText("5 jobs are late")
        app.tapText("MV Example")
        app.tapText("Add vessel")

        app.awaitText("IMO number", substring = true)
    }

    @Test
    fun `the theme is one tap from the first page, and a choice by hand beats the schedule`() {
        runBlocking { graph.preferences().setThemeFollowSchedule(true) }
        app.awaitText("5 jobs are late")
        app.tapDescription("Change theme")
        app.tapText("Bridge", substring = true)

        app.waitUntil(WAIT_MILLIS) { runBlocking { graph.preferences().get().themeMode == ThemeMode.BRIDGE } }
        assertThat(runBlocking { graph.preferences().get().themeFollowSchedule }).isFalse()
    }

    @Test
    fun `a rule section opens on rules, not on a list of book editions`() {
        app.awaitText("5 jobs are late")
        app.openTab("Notes")
        app.tapText("SOLAS")

        app.awaitText("Verify against the current instrument")
        assertThat(app.onAllNodesWithText("IAMSAR Volume III 2025 edition").fetchSemanticsNodes()).isEmpty()
    }

    @Test
    @Config(qualifiers = "w840dp-h400dp-land-xhdpi")
    fun `on its side the phone keeps its height and moves the tabs to a rail`() {
        app.awaitText("5 jobs are late")

        val today = app.onAllNodes(hasText("Today") and hasClickAction()).onLast()
        today.assertIsDisplayed().assertIsSelected()
        val bounds = today.fetchSemanticsNode().boundsInRoot
        assertThat(bounds.right).isLessThan(with(app.density) { RAIL_EDGE_DP * density })
        app.openTab("Work")
        app.awaitText("Deficiencies")
    }

    private companion object {
        const val RAIL_EDGE_DP = 120
    }
}
