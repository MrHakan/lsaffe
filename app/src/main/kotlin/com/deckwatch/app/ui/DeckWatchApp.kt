package com.deckwatch.app.ui

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.deckwatch.app.BuildConfig
import com.deckwatch.app.R
import com.deckwatch.core.datastore.UserPreferences
import com.deckwatch.core.designsystem.components.DeckWatchTopBar
import com.deckwatch.core.designsystem.theme.DeckWatchTheme
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.accentColors
import com.deckwatch.core.model.ThemeMode
import com.deckwatch.feature.deckview.VesselTabScreen
import com.deckwatch.feature.inspection.DeficienciesScreen
import com.deckwatch.feature.inspection.DueScreen
import com.deckwatch.feature.inspection.RoundsScreen
import com.deckwatch.feature.inspection.today.TodayScreen
import com.deckwatch.feature.notes.NotesScreen
import com.deckwatch.feature.report.ImportScreen
import com.deckwatch.feature.report.ReportsScreen
import com.deckwatch.feature.settings.MoreScreen
import com.deckwatch.feature.settings.ThemeSchedule
import com.deckwatch.feature.settings.about.AboutScreen
import com.deckwatch.feature.settings.onboarding.OnboardingScreen
import com.deckwatch.feature.settings.settings.SettingsScreen
import com.deckwatch.feature.vessel.category.CategoryManagerScreen
import com.deckwatch.feature.vessel.deck.DeckManagerScreen
import com.deckwatch.feature.vessel.edit.VesselEditScreen
import com.deckwatch.feature.vessel.list.VesselListModeScreen
import com.deckwatch.feature.vessel.manager.VesselManagerScreen
import com.deckwatch.feature.vessel.zone.ZoneManagerScreen
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------- routes

/** The five tabs of §5. Today is the one the app opens on. */
@Serializable object TodayRoute

@Serializable object NotesRoute

@Serializable object VesselRoute

@Serializable object DueRoute

@Serializable object MoreRoute

/** Detail destinations, pushed over a tab. Type-safe: the arguments are the route's own fields. */
@Serializable data class EquipmentDetailRoute(val equipmentId: String)

@Serializable data class RelatedEquipmentRoute(val typeKeys: List<String>)

@Serializable object VesselManagerRoute

@Serializable data class VesselEditRoute(val vesselId: String? = null)

@Serializable data class DeckManagerRoute(val vesselId: String? = null)

@Serializable data class ZoneManagerRoute(val deckId: String)

@Serializable data class CategoryManagerRoute(val vesselId: String? = null)

@Serializable object ReportsRoute

@Serializable object ImportRoute

@Serializable object SettingsRoute

@Serializable object AboutRoute

/** Rounds opened from Today: resuming [roundId], or picking a template when it is null. */
@Serializable data class TodayRoundRoute(val roundId: String? = null)

@Serializable object TodayDeficienciesRoute

/**
 * Which tab the shell should open on, and a nonce that makes a *repeat* request distinguishable
 * from the last one.
 *
 * Without the nonce, tapping the digest notification twice — the second time after the officer has
 * navigated away from the Due tab — would leave the value unchanged and the `LaunchedEffect` would
 * not re-fire, so the tap would appear to do nothing (§11.3 says it opens the Due tab, every time).
 * [nonce] 0 means "the app was launched normally"; the shell only navigates for a real request.
 */
@Immutable
data class StartDestination(val route: Any = TodayRoute, val nonce: Int = 0)

private data class TopLevelDestination(
    val route: Any,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(TodayRoute, R.string.tab_today, Icons.Filled.WbTwilight),
    TopLevelDestination(VesselRoute, R.string.tab_vessel, Icons.Filled.DirectionsBoat),
    TopLevelDestination(DueRoute, R.string.tab_work, Icons.Filled.Checklist),
    TopLevelDestination(NotesRoute, R.string.tab_notes, Icons.AutoMirrored.Filled.MenuBook),
    TopLevelDestination(MoreRoute, R.string.tab_more, Icons.Filled.MoreHoriz),
)

// ---------------------------------------------------------------- shell

/**
 * The app shell: theme, density, the onboarding gate, the tab navigation of §5 and the single
 * `NavHost` every screen lives in.
 *
 * ### Theme and density
 *
 * Both come from the settings DataStore. The theme goes through
 * [ThemeSchedule][com.deckwatch.feature.settings.ThemeSchedule] so the §14 automatic schedule is
 * applied in one place — the same function the settings screen documents — and the resolved mode is
 * handed to `DeckWatchTheme`, which also publishes the density as `LocalListDensity` — the one
 * local every `DeckWatchListRow` in every module reads to pick 56dp or 72dp.
 *
 * ### The onboarding gate
 *
 * While `onboardingDone` is false the whole tab UI is replaced — no bottom bar, no NavHost — so
 * there is nothing to tap past. The flag is read from DataStore on every emission, so process death
 * mid-flow resumes the flow (§17.4).
 *
 * ### The tabs
 *
 * Shown only on the tab destinations. A pushed detail screen (equipment, reports, settings…) gets the
 * full height and its own back arrow, which is what makes "back" mean one thing. On a phone they are
 * a bottom bar; from [RAIL_MIN_WIDTH] up — a tablet, or a phone in landscape — they move to a rail,
 * because a landscape phone cannot spare a fifth of its height.
 *
 * @param start the tab to open on, used by the notification tap of §11.3.
 */
@Composable
fun DeckWatchApp(
    start: StartDestination = StartDestination(),
    viewModel: AppViewModel = hiltViewModel(),
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val settings = preferences ?: UserPreferences()
    val themeMode = rememberScheduledThemeMode(settings)

    // "Create my vessel" is chosen while there is no NavHost to navigate with — onboarding replaces
    // the whole shell. The choice is therefore remembered across the swap and acted on by the
    // scaffold as soon as it exists. rememberSaveable, so a process death between the tap and the
    // first frame does not swallow it (§17.4).
    var pendingCreateVessel by rememberSaveable { mutableStateOf(false) }

    SystemBarIcons(themeMode)
    DeckWatchTheme(themeMode = themeMode, density = settings.density) {
        if (preferences != null && !settings.onboardingDone) {
            // onDone needs no body: writing the flag flips the gate and replaces this screen.
            OnboardingScreen(
                onDone = {},
                onCreateVessel = { pendingCreateVessel = true },
            )
        } else {
            MainScaffold(
                start = start,
                openVesselEditor = pendingCreateVessel,
                onVesselEditorOpened = { pendingCreateVessel = false },
                onDisclaimerAccepted = viewModel::onDisclaimerAccepted,
                themeMode = themeMode,
                onThemeChange = viewModel::onThemeChange,
            )
        }
    }
}

@Composable
private fun MainScaffold(
    start: StartDestination,
    openVesselEditor: Boolean = false,
    onVesselEditorOpened: () -> Unit = {},
    onDisclaimerAccepted: () -> Unit = {},
    themeMode: ThemeMode = ThemeMode.DAY,
    onThemeChange: (ThemeMode) -> Unit = {},
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val exportViewModel: DueExportViewModel = hiltViewModel()

    LaunchedEffect(start) {
        // The notification tap of §11.3 arrives as a start destination; switching here rather than
        // by changing the graph's start destination keeps the back stack sane.
        if (start.nonce > 0) navController.switchTab(start.route)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val exportFailed = stringResource(R.string.export_failed)

    LaunchedEffect(exportViewModel) {
        exportViewModel.shareIntents.collect { intent -> context.startActivity(intent) }
    }
    LaunchedEffect(exportViewModel) {
        exportViewModel.failures.collect { snackbarHostState.showSnackbar(exportFailed) }
    }

    LaunchedEffect(openVesselEditor) {
        if (openVesselEditor) {
            navController.navigate(VesselEditRoute())
            onVesselEditorOpened()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val selectedTab = topLevelDestinations.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
    }
    val wide = LocalConfiguration.current.screenWidthDp.dp >= RAIL_MIN_WIDTH

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (selectedTab != null && !wide) {
                TabBar(selected = selectedTab, onSelect = { navController.switchTab(it.route) })
            }
        },
    ) { padding ->
        Row(modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            if (selectedTab != null && wide) {
                TabRail(selected = selectedTab, onSelect = { navController.switchTab(it.route) })
            }
            NavHost(
                navController = navController,
                startDestination = TodayRoute,
                modifier = Modifier.weight(1f),
            ) {
                composable<TodayRoute> {
                    TodayScreen(
                        onOpenEquipment = { id -> navController.navigate(EquipmentDetailRoute(id)) },
                        onOpenVessel = { navController.switchTab(VesselRoute) },
                        onOpenWork = { navController.switchTab(DueRoute) },
                        onOpenDeficiencies = { navController.navigate(TodayDeficienciesRoute) },
                        onStartRound = { navController.navigate(TodayRoundRoute()) },
                        onContinueRound = { id -> navController.navigate(TodayRoundRoute(id)) },
                        onCreateVessel = { navController.navigate(VesselEditRoute()) },
                        actions = { ThemeSwitch(mode = themeMode, onChange = onThemeChange) },
                    )
                }

                composable<TodayRoundRoute> { entry ->
                    val roundId = entry.toRoute<TodayRoundRoute>().roundId
                    RoundsScreen(
                        onBack = { navController.popBackStack() },
                        openRoundId = roundId,
                        startNew = roundId == null,
                    )
                }

                composable<TodayDeficienciesRoute> {
                    DeficienciesScreen(onBack = { navController.popBackStack() })
                }

                composable<NotesRoute> {
                    NotesScreen(
                        onShowEquipmentForCard = { keys ->
                            navController.navigate(RelatedEquipmentRoute(keys))
                        },
                        // §17.6: the acknowledgement moves from the tab's own remembered state into
                        // DataStore, so it is asked once per install rather than once per process.
                        onDisclaimerAccepted = onDisclaimerAccepted,
                    )
                }

                composable<RelatedEquipmentRoute> { entry ->
                    val route = entry.toRoute<RelatedEquipmentRoute>()
                    Scaffold(
                        topBar = {
                            DeckWatchTopBar(
                                title = stringResource(R.string.related_equipment_title),
                                onBack = { navController.popBackStack() },
                                backContentDescription = stringResource(R.string.action_back),
                            )
                        },
                    ) { contentPadding ->
                        VesselListModeScreen(
                            typeKeys = route.typeKeys,
                            modifier = Modifier.padding(contentPadding),
                            onOpenEquipment = { id -> navController.navigate(EquipmentDetailRoute(id)) },
                        )
                    }
                }

                composable<VesselRoute> {
                    VesselTabScreen(
                        onManageDecks = { navController.navigate(DeckManagerRoute()) },
                        onCreateVessel = { navController.navigate(VesselEditRoute()) },
                        onOpenEquipmentDetail = { id -> navController.navigate(EquipmentDetailRoute(id)) },
                    )
                }

                composable<DueRoute> {
                    DueScreen(
                        onOpenEquipment = { id -> navController.navigate(EquipmentDetailRoute(id)) },
                        onExportHtml = exportViewModel::exportAndShare,
                        onAddVessel = { navController.navigate(VesselEditRoute()) },
                    )
                }

                composable<MoreRoute> {
                    MoreScreen(
                        onAddVessel = { navController.navigate(VesselEditRoute()) },
                        onOpenVesselManager = { navController.navigate(VesselManagerRoute) },
                        onOpenDeckManager = { navController.navigate(DeckManagerRoute()) },
                        onOpenCategories = { navController.navigate(CategoryManagerRoute()) },
                        onOpenReports = { navController.navigate(ReportsRoute) },
                        onOpenImport = { navController.navigate(ImportRoute) },
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        onOpenAbout = { navController.navigate(AboutRoute) },
                    )
                }

                composable<EquipmentDetailRoute> { entry ->
                    // The survival-craft rule of §7.6 is applied inside the destination — see
                    // EquipmentDestination for why the choice is made here and not at the call site.
                    EquipmentDestination(
                        equipmentId = entry.toRoute<EquipmentDetailRoute>().equipmentId,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<VesselManagerRoute> {
                    VesselManagerScreen(
                        onBack = { navController.popBackStack() },
                        onOpenVessel = { navController.switchTab(VesselRoute) },
                        onAddVessel = { navController.navigate(VesselEditRoute()) },
                        onEditVessel = { id -> navController.navigate(VesselEditRoute(id)) },
                    )
                }

                composable<VesselEditRoute> { entry ->
                    VesselEditScreen(
                        vesselId = entry.toRoute<VesselEditRoute>().vesselId,
                        onDone = { navController.popBackStack() },
                    )
                }

                composable<DeckManagerRoute> { entry ->
                    DeckManagerScreen(
                        vesselId = entry.toRoute<DeckManagerRoute>().vesselId,
                        onBack = { navController.popBackStack() },
                        onOpenZones = { deckId -> navController.navigate(ZoneManagerRoute(deckId)) },
                    )
                }

                composable<ZoneManagerRoute> { entry ->
                    ZoneManagerScreen(
                        deckId = entry.toRoute<ZoneManagerRoute>().deckId,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<CategoryManagerRoute> { entry ->
                    CategoryManagerScreen(
                        vesselId = entry.toRoute<CategoryManagerRoute>().vesselId,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<ReportsRoute> { ReportsScreen(onBack = { navController.popBackStack() }) }

                composable<ImportRoute> { ImportScreen(onBack = { navController.popBackStack() }) }

                composable<SettingsRoute> { SettingsScreen(onBack = { navController.popBackStack() }) }

                composable<AboutRoute> {
                    AboutScreen(
                        onBack = { navController.popBackStack() },
                        versionName = BuildConfig.VERSION_NAME,
                    )
                }
            }
        }
    }
}

@Composable
private fun TabBar(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(thickness = Dimens.Hairline, color = scheme.outlineVariant)
        // Material's NavigationBar spends 8dp between items, which on a 360dp phone pushes the first
        // pill against the edge of the glass and clips the longest label. Same bar, no gaps.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(scheme.surface)
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .defaultMinSize(minHeight = TAB_BAR_HEIGHT)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            topLevelDestinations.forEach { destination ->
                val label = stringResource(destination.labelRes)
                NavigationBarItem(
                    selected = destination == selected,
                    onClick = { onSelect(destination) },
                    // The label is always shown, so the icon would only make TalkBack say it twice.
                    icon = { Icon(imageVector = destination.icon, contentDescription = null) },
                    label = { TabLabel(label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = accentColors().content,
                        selectedTextColor = scheme.onSurface,
                        indicatorColor = accentColors().container,
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

/**
 * A tab's name, growing with the system font size only as far as a fifth of the bar allows.
 *
 * At 200 % "Vessel" lost its last two letters. Capping it keeps every name whole, and the icon and the
 * position carry on saying the same thing.
 */
@Composable
private fun TabLabel(text: String) {
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_SCALE))
    CompositionLocalProvider(LocalDensity provides capped) {
        Text(text = text, maxLines = 1, softWrap = false)
    }
}

private val TAB_BAR_HEIGHT = 80.dp

private const val MAX_LABEL_SCALE = 1.35f

@Composable
private fun TabRail(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    NavigationRail(containerColor = scheme.surface) {
        // Centred and scrollable: five items are taller than a small phone on its side.
        Column(
            modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            topLevelDestinations.forEach { destination ->
                NavigationRailItem(
                    selected = destination == selected,
                    onClick = { onSelect(destination) },
                    icon = { Icon(imageVector = destination.icon, contentDescription = null) },
                    label = { TabLabel(stringResource(destination.labelRes)) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = accentColors().content,
                        selectedTextColor = scheme.onSurface,
                        indicatorColor = accentColors().container,
                        unselectedIconColor = scheme.onSurfaceVariant,
                        unselectedTextColor = scheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

/** Where a landscape phone or a tablet has more width than height to spend — §5. */
private val RAIL_MIN_WIDTH = 600.dp

/**
 * Dark status-bar icons on the Day theme, light ones on Night and Bridge.
 *
 * `enableEdgeToEdge` picks them from the *phone's* dark setting, but the theme here is the officer's
 * own choice — so a phone in dark mode showing the Day theme had a white clock on white paper.
 */
@Composable
private fun SystemBarIcons(themeMode: ThemeMode) {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    LaunchedEffect(themeMode, window) {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = themeMode == ThemeMode.DAY
            isAppearanceLightNavigationBars = themeMode == ThemeMode.DAY
        }
    }
}

/** The standard tab switch: single top, state saved and restored, popped back to the start. */
private fun NavHostController.switchTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * The theme to render, re-evaluated as the clock crosses the §14 schedule boundary.
 *
 * Polling once a minute rather than setting an alarm: the app is only interested while it is on
 * screen, a minute of lag either side of 20:00 is invisible, and one coroutine that wakes 60 times
 * an hour costs less than an exact alarm the platform would rather not grant. With the schedule off
 * the loop never runs at all and `ThemeSchedule.resolve` ignores the hour entirely.
 */
@Composable
private fun rememberScheduledThemeMode(preferences: UserPreferences): ThemeMode {
    val hour by produceState(
        initialValue = LocalTime.now().hour,
        key1 = preferences.themeFollowSchedule,
    ) {
        while (preferences.themeFollowSchedule) {
            value = LocalTime.now().hour
            delay(THEME_TICK_MILLIS)
        }
    }
    return ThemeSchedule.resolve(preferences, hour)
}

private const val THEME_TICK_MILLIS = 60_000L
