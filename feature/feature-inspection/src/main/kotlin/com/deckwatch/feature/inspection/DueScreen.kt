package com.deckwatch.feature.inspection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.deckwatch.core.designsystem.components.DeckWatchTopBar
import com.deckwatch.core.designsystem.components.PageTabs
import com.deckwatch.feature.vessel.selector.VesselSelector

/**
 * Tab 3 — everything there is to do on this ship: the jobs that fall due (§12), the rounds that are
 * walked (§6.7) and the deficiencies that were found (§6.8).
 *
 * The three sit side by side under one title. Rounds and deficiencies used to hang off the job list's
 * overflow menu, behind three dots, which is where an app puts things it does not expect to be used;
 * a round is the most frequent thing an officer does with this one.
 *
 * Deliberately **zero-argument callable**, so the feature's internal structure stays its own business.
 *
 * @param onOpenEquipment hand-off to `feature-equipment` for one item's full record (§7.4).
 * @param onExportHtml hand-off to `feature-report` for the HTML scope of §13.3. The payload is
 *   [DueExportRequest]; the clipboard export needs no host and works today.
 * @param onAddVessel the "Add vessel" row of the selector in the title.
 */
@Composable
fun DueScreen(
    modifier: Modifier = Modifier,
    onOpenEquipment: (String) -> Unit = {},
    onExportHtml: (DueExportRequest) -> Unit = {},
    onAddVessel: () -> Unit = {},
) {
    var page by rememberSaveable { mutableStateOf(WorkPage.JOBS) }
    val pages = rememberSaveableStateHolder()
    val tabs: @Composable () -> Unit = { WorkTabs(page = page, onSelect = { page = it }) }

    // Back returns to the job list before it leaves the tab, as it did when the pages were pushed.
    BackHandler(enabled = page != WorkPage.JOBS) { page = WorkPage.JOBS }

    pages.SaveableStateProvider(page) {
        when (page) {
            WorkPage.JOBS -> DueWorkListScreen(
                modifier = modifier,
                onOpenEquipment = onOpenEquipment,
                onExportHtml = onExportHtml,
                onAddVessel = onAddVessel,
                tabs = tabs,
            )

            WorkPage.ROUNDS -> RoundsScreen(
                modifier = modifier,
                onBack = null,
                onAddVessel = onAddVessel,
                tabs = tabs,
            )

            WorkPage.DEFICIENCIES -> DeficienciesScreen(
                modifier = modifier,
                onBack = null,
                onAddVessel = onAddVessel,
                tabs = tabs,
            )
        }
    }
}

@Composable
private fun WorkTabs(page: WorkPage, onSelect: (WorkPage) -> Unit) {
    PageTabs(
        labels = listOf(
            stringResource(R.string.work_tab_jobs),
            stringResource(R.string.due_open_rounds),
            stringResource(R.string.due_open_deficiencies),
        ),
        selectedIndex = page.ordinal,
        onSelect = { onSelect(WorkPage.entries[it]) },
    )
}

/**
 * The bar of one Work page: the ship as its title while it is a page of the tab, or the page's own
 * name and a back arrow when it was opened on its own from Today.
 */
@Composable
internal fun WorkTopBar(
    title: String,
    onBack: (() -> Unit)?,
    onAddVessel: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    DeckWatchTopBar(
        title = title,
        onBack = onBack,
        backContentDescription = stringResource(R.string.insp_action_back),
        titleContent = if (onBack == null) {
            { VesselSelector(onAddVessel = onAddVessel) }
        } else {
            null
        },
        actions = actions,
    )
}
