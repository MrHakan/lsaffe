package com.deckwatch.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.theme.DeckWatchTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChartComponentsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the cross on a date field clears the date`() {
        // The overlay that opens the picker covered the cross as well, so a date could never be removed.
        var date by mutableStateOf<Long?>(20_000L)
        compose.setContent { DeckWatchTheme { DateField(label = "Last service", epochDay = date, onChange = { date = it }) } }

        compose.onNodeWithContentDescription(DateFieldLabels().clear).performClick()

        compose.runOnIdle { assertThat(date).isNull() }
    }

    @Test
    fun `a required date offers no cross, because pressing it would do nothing`() {
        compose.setContent {
            DeckWatchTheme { DateField(label = "Done on", epochDay = 20_000L, onChange = {}, required = true) }
        }

        compose.onAllNodesWithContentDescription(DateFieldLabels().clear).fetchSemanticsNodes().let {
            assertThat(it).isEmpty()
        }
    }

    @Test
    fun `the five grades sit in one line on a narrow phone`() {
        compose.setContent {
            DeckWatchTheme { Box(Modifier.width(296.dp)) { ConditionChipRow(selected = null, onSelect = {}) } }
        }

        val tops = listOf("Good", "Acceptable", "Monitor", "Defective", "Out of service")
            .map { compose.onNodeWithText(it).fetchSemanticsNode().boundsInRoot.top }

        assertThat(tops.distinct()).hasSize(1)
    }

    @Test
    fun `a count is read with its label and opens its segment`() {
        var selected by mutableStateOf(0)
        compose.setContent {
            DeckWatchTheme {
                CountRail(
                    cells = listOf(CountCell("Overdue", 5), CountCell("This week", 38)),
                    selectedIndex = selected,
                    onSelect = { selected = it },
                )
            }
        }

        compose.onNodeWithContentDescription("This week, 38").performClick()

        compose.onNodeWithContentDescription("This week, 38").assertIsSelected()
    }
}
