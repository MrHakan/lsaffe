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
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What someone sees who has just installed the app: no vessel, nothing accepted. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class FirstRunCapture {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val prepared = PreparedApp(withDemoVessel = false, onboarded = false)

    @get:Rule(order = 2)
    val app = createAndroidComposeRule<MainActivity>()

    private val directory get() = System.getProperty("deckwatch.screenshots")?.let(::File)

    @Before
    fun onlyWhenAsked() = assumeTrue(directory != null)

    @Test
    fun onboarding() {
        app.awaitText("I understand")
        app.screenshot(directory!!, "onboarding-0")
        app.tapText("I understand")
        app.awaitText("Next")
        app.screenshot(directory!!, "onboarding-1")
        app.tapText("Skip")
        app.awaitText("Create my vessel", substring = true)
        app.screenshot(directory!!, "onboarding-start")
    }
}
