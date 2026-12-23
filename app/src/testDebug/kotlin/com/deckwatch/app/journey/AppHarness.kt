package com.deckwatch.app.journey

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.IdlingPolicies
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.testing.WorkManagerTestInitHelper
import com.deckwatch.app.MainActivity
import com.deckwatch.core.common.repository.EquipmentRepository
import com.deckwatch.core.common.repository.InspectionRepository
import com.deckwatch.core.datastore.UserPreferencesRepository
import com.deckwatch.core.model.ConditionGrade
import com.deckwatch.core.model.Round
import com.deckwatch.core.model.RoundItem
import com.deckwatch.data.repository.DemoVessel
import com.deckwatch.data.repository.SeedInitializer
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

typealias AppRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HarnessEntryPoint {
    fun preferences(): UserPreferencesRepository
    fun seedInitializer(): SeedInitializer
    fun demoVessel(): DemoVessel
    fun equipment(): EquipmentRepository
    fun inspections(): InspectionRepository
}

/**
 * Puts the app in the state the test wants **before** the activity launches: WorkManager
 * initialised, the bundled content seeded and, unless told otherwise, onboarding behind us and the
 * demo vessel aboard.
 *
 * Runs between the Hilt rule, which creates the graph, and the Compose rule, which starts
 * `MainActivity` — so what the test drives is the real shell, the real view models, the real
 * repositories and the real seed.
 */
class PreparedApp(
    private val withDemoVessel: Boolean = true,
    private val onboarded: Boolean = true,
    private val configure: suspend (HarnessEntryPoint) -> Unit = {},
) : ExternalResource() {

    override fun before() {
        // A screen that never settles should fail in seconds, not at Espresso's default minute.
        IdlingPolicies.setMasterPolicyTimeout(IDLE_SECONDS, TimeUnit.SECONDS)
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val app = EntryPointAccessors.fromApplication(context, HarnessEntryPoint::class.java)
        runBlocking {
            app.preferences().clear()
            app.seedInitializer().ensureSeeded()
            if (withDemoVessel) app.demoVessel().install()
            if (onboarded) {
                app.preferences().setDisclaimerAccepted(true)
                app.preferences().setOnboardingDone(true)
            }
            configure(app)
        }
    }
}

/** A round left half done, as if the officer had been called away from it. */
suspend fun HarnessEntryPoint.leaveRoundOpen(title: String, itemCount: Int, doneCount: Int) {
    val vesselId = demoVessel().demoVesselId()
    val items = equipment().observeEquipment(vesselId).first().sortedBy { it.tag }.take(itemCount)
    val startedAt = System.currentTimeMillis()
    inspections().upsertRound(
        Round(
            id = OPEN_ROUND_ID,
            vesselId = vesselId,
            templateKey = "WEEKLY_FFE",
            title = title,
            startedAt = startedAt,
            itemCount = items.size,
            doneCount = doneCount,
        ),
    )
    items.forEachIndexed { index, item ->
        val done = index < doneCount
        inspections().upsertRoundItem(
            RoundItem(
                id = "$OPEN_ROUND_ID:${item.id}",
                roundId = OPEN_ROUND_ID,
                equipmentId = item.id,
                checkedAt = startedAt.takeIf { done },
                condition = ConditionGrade.GOOD.takeIf { done },
            ),
        )
    }
}

/** The tag the open round should stop on: the first of its items, in its own order, with no grade. */
suspend fun InspectionRepository.firstUncheckedTag(vesselId: String, equipment: EquipmentRepository): String {
    val tags = equipment.observeEquipment(vesselId).first().associate { it.id to it.tag }
    return tags.getValue(observeRoundItems(OPEN_ROUND_ID).first().first { it.condition == null }.equipmentId)
}

private const val OPEN_ROUND_ID = "journey-open-round"

/** Room emits on its own executor, so the test waits for content rather than assuming a frame. */
fun AppRule.awaitText(text: String, substring: Boolean = false) {
    waitUntil(WAIT_MILLIS) {
        onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()
    }
}

fun AppRule.tapText(text: String, substring: Boolean = false) {
    awaitText(text, substring)
    onAllNodes(hasText(text, substring = substring) and hasClickAction()).onFirst().performClick()
    waitForIdle()
}

/** Rows below the fold of a lazy list do not exist until they are scrolled to. */
fun AppRule.tapListRow(text: String) {
    onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(text))
    tapText(text)
}

fun AppRule.tapDescription(description: String) {
    waitUntil(WAIT_MILLIS) {
        onAllNodes(hasContentDescription(description)).fetchSemanticsNodes().isNotEmpty()
    }
    onAllNodes(hasContentDescription(description)).onFirst().performClick()
    waitForIdle()
}

/** A bottom-bar tab. The bar is drawn last, so its item is the last clickable with that label. */
fun AppRule.openTab(label: String): SemanticsNodeInteraction {
    val tab = onAllNodes(hasText(label) and hasClickAction()).onLast()
    tab.performClick()
    waitForIdle()
    return tab
}

/** Every window composited — sheets and dialogs included — which a node capture would miss. */
fun AppRule.screenshot(directory: File, name: String) {
    waitForIdle()
    val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
    directory.mkdirs()
    File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, FULL, it) }
}

private const val IDLE_SECONDS = 12L
const val WAIT_MILLIS = 10_000L
private const val FULL = 100
