package com.deckwatch.app.journey

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.deckwatch.app.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class ScreenshotCapture {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val prepared = PreparedApp { it.leaveRoundOpen("Weekly FFE round", itemCount = 24, doneCount = 9) }

    @get:Rule(order = 2)
    val app = createAndroidComposeRule<MainActivity>()

    private val directory get() = System.getProperty(SCREENSHOT_DIR)?.let(::File)

    @Before
    fun onlyWhenAsked() = assumeTrue(directory != null)

    private fun shot(name: String) = app.screenshot(directory!!, name)

    /** For a change with no text of its own to wait for — a theme, a list arriving behind a title. */
    private fun settle() {
        repeat(SETTLE_TRIES) {
            Thread.sleep(SETTLE_MILLIS)
            app.waitForIdle()
        }
    }

    @Test
    fun tabs() {
        app.awaitText("Continue round")
        shot("today")
        app.openTab("Vessel")
        app.awaitText("Tap a deck", substring = true)
        shot("vessel")
        app.openTab("Work")
        app.awaitText("late", substring = true)
        shot("work")
        app.openTab("Notes")
        app.awaitText("Equipment guide")
        shot("notes")
        app.openTab("More")
        app.awaitText("Vessel manager")
        shot("more")
    }

    @Test
    fun equipment() {
        app.awaitText("Continue round")
        app.openTab("Vessel")
        app.awaitText("Tap a deck", substring = true)
        app.tapText("Deck")
        app.awaitText("Add equipment")
        shot("deck")
        app.tapText("List")
        app.awaitText("Bridge Deck")
        shot("list")
        app.tapText("FDP-01")
        app.awaitText("Take photo")
        shot("sheet")
    }

    @Test
    fun work() {
        app.awaitText("Continue round")
        shot("today-round")
        app.tapText("Continue round")
        app.awaitText("Item 1 of", substring = true)
        shot("round-run")
        app.tapDescription("Back")
        app.openTab("Work")
        app.tapText("Rounds")
        app.awaitText("In progress")
        shot("rounds")
        app.tapText("Deficiencies")
        settle()
        shot("deficiencies")
    }

    @Test
    fun more() {
        app.awaitText("Continue round")
        app.openTab("More")
        app.tapListRow("Settings")
        settle()
        shot("settings")
        app.tapDescription("Back")
        app.tapListRow("Decks & zones")
        settle()
        shot("decks")
        app.tapDescription("Back")
        app.tapListRow("Vessel manager")
        settle()
        shot("vessels")
        app.tapDescription("Back")
        app.tapListRow("Reports & export")
        settle()
        shot("reports")
    }

    @Test
    fun largeText() {
        app.awaitText("Continue round", substring = true)
        RuntimeEnvironment.setFontScale(2f)
        app.activityRule.scenario.recreate()
        settle()
        shot("large-today")
        app.openTab("Work")
        settle()
        shot("large-work")
        app.openTab("Vessel")
        settle()
        shot("large-vessel")
        RuntimeEnvironment.setFontScale(1f)
    }

    @Test
    @Config(qualifiers = "w840dp-h400dp-land-xhdpi")
    fun landscape() {
        app.awaitText("Continue round")
        settle()
        shot("land-today")
        app.openTab("Vessel")
        settle()
        shot("land-vessel")
    }

    @Test
    @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun turkish() {
        app.awaitText("Tura devam et")
        settle()
        shot("tr-today")
        for ((tab, name) in listOf("Gemi" to "vessel", "İşler" to "work", "Notlar" to "notes", "Diğer" to "more")) {
            app.openTab(tab)
            settle()
            shot("tr-$name")
        }
    }

    @Test
    fun rules() {
        app.awaitText("Continue round")
        app.openTab("Notes")
        app.tapText("How often")
        settle()
        shot("intervals")
        app.tapDescription("Back")
        app.tapText("SOLAS")
        settle()
        shot("solas")
    }

    @Test
    fun settings() {
        app.awaitText("Continue round")
        app.tapDescription("Change theme")
        app.tapText("Bridge", substring = true)
        settle()
        shot("today-bridge")
        app.openTab("Vessel")
        app.awaitText("Tap a deck", substring = true)
        shot("vessel-bridge")
        app.openTab("Today")
        app.tapDescription("Change theme")
        app.tapText("Night")
        settle()
        shot("today-night")
        app.openTab("Work")
        app.awaitText("late", substring = true)
        shot("work-night")
    }

    private companion object {
        const val SETTLE_TRIES = 4
        const val SETTLE_MILLIS = 120L
        const val SCREENSHOT_DIR = "deckwatch.screenshots"
    }
}
