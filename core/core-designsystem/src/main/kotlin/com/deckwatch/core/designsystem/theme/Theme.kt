package com.deckwatch.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.deckwatch.core.model.ListDensity
import com.deckwatch.core.model.ThemeMode

/*
 * Every scheme below names **every** Material role. The container ramp, the inverse roles and the
 * scrim were once left at Material's defaults, and those defaults are lavender: dialogs, sheets, menus
 * and the bottom bar came out violet-grey in all three themes — including Bridge, where a snackbar was
 * a near-white panel on a darkened bridge. ThemeContrastTest now fails if a role is forgotten.
 */

/** Day — chart paper: white and shallow-water blue under black ink, built for sunlight — §14. */
private val DayColorScheme: ColorScheme = lightColorScheme(
    primary = Palette.Magenta,
    onPrimary = Palette.White,
    primaryContainer = Palette.MagentaPale,
    onPrimaryContainer = Palette.MagentaDeep,
    inversePrimary = Palette.NightMagenta,
    secondary = Palette.ChartBlue,
    onSecondary = Palette.White,
    secondaryContainer = Palette.Shallow,
    onSecondaryContainer = Palette.Ink,
    tertiary = Palette.BuffDeep,
    onTertiary = Palette.White,
    tertiaryContainer = Palette.Buff,
    onTertiaryContainer = Palette.BuffInk,
    background = Palette.Paper,
    onBackground = Palette.Ink,
    surface = Palette.White,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.Shallow,
    onSurfaceVariant = Palette.InkSoft,
    surfaceTint = Palette.White,
    inverseSurface = Palette.Ink,
    inverseOnSurface = Palette.Paper,
    error = ConditionColors.OutOfService,
    onError = Palette.White,
    errorContainer = Color(0xFFFBE0DC),
    onErrorContainer = Color(0xFF5A0B05),
    outline = Palette.Sounding,
    outlineVariant = Palette.Contour,
    scrim = Palette.Ink,
    surfaceBright = Palette.White,
    surfaceDim = Palette.ShallowDeep,
    surfaceContainerLowest = Palette.White,
    surfaceContainerLow = Palette.White,
    surfaceContainer = Palette.Paper,
    surfaceContainerHigh = Palette.White,
    surfaceContainerHighest = Palette.ShallowPale,
)

/** Night — the same chart with the lamp out: true dark, OLED-friendly. */
private val NightColorScheme: ColorScheme = darkColorScheme(
    primary = Palette.NightMagenta,
    onPrimary = Palette.MagentaDeep,
    primaryContainer = Palette.NightMagentaDeep,
    onPrimaryContainer = Palette.NightMagentaPale,
    inversePrimary = Palette.Magenta,
    secondary = Palette.NightBlue,
    onSecondary = Palette.NightDeep,
    secondaryContainer = Palette.NightHigh,
    onSecondaryContainer = Palette.NightInk,
    tertiary = Palette.NightBuff,
    onTertiary = Palette.BuffInk,
    tertiaryContainer = Palette.NightBuffDeep,
    onTertiaryContainer = Palette.Buff,
    background = Palette.NightGround,
    onBackground = Palette.NightInk,
    surface = Palette.NightSurface,
    onSurface = Palette.NightInk,
    surfaceVariant = Palette.NightRaised,
    onSurfaceVariant = Palette.NightInkSoft,
    surfaceTint = Palette.NightSurface,
    inverseSurface = Palette.NightInk,
    inverseOnSurface = Palette.NightGround,
    error = Palette.NightRed,
    onError = Color(0xFF3A0803),
    errorContainer = Color(0xFF5C160D),
    onErrorContainer = Color(0xFFFFDAD3),
    outline = Palette.NightSounding,
    outlineVariant = Palette.NightContour,
    scrim = Color.Black,
    surfaceBright = Palette.NightHighest,
    surfaceDim = Palette.NightDeep,
    surfaceContainerLowest = Palette.NightDeep,
    surfaceContainerLow = Palette.NightSurface,
    surfaceContainer = Palette.NightGround,
    surfaceContainerHigh = Palette.NightRaised,
    surfaceContainerHighest = Palette.NightHigh,
)

/**
 * Bridge — red-only palette for a darkened bridge at night — §14.
 *
 * It is a theme, not a filter: every role is a red, the ground is near-black, and nothing carries
 * green or blue. See [Palette] for why readable brightness and night vision are not in conflict.
 */
private val BridgeColorScheme: ColorScheme = darkColorScheme(
    primary = Palette.BridgeRed,
    onPrimary = Palette.BridgeSurface,
    primaryContainer = Palette.BridgeAccent,
    onPrimaryContainer = Palette.BridgeRed,
    inversePrimary = Palette.BridgeRed,
    secondary = Palette.BridgeOnDark,
    onSecondary = Palette.BridgeSurface,
    secondaryContainer = Palette.BridgeSurfaceHighest,
    onSecondaryContainer = Palette.BridgeRed,
    tertiary = Palette.BridgeRed,
    onTertiary = Palette.BridgeSurface,
    tertiaryContainer = Palette.BridgeSurfaceHighest,
    onTertiaryContainer = Palette.BridgeRed,
    background = Palette.BridgeSurface,
    onBackground = Palette.BridgeRed,
    surface = Palette.BridgeSurfaceMid,
    onSurface = Palette.BridgeRed,
    surfaceVariant = Palette.BridgeSurfaceHigh,
    onSurfaceVariant = Palette.BridgeOnDark,
    surfaceTint = Palette.BridgeSurfaceMid,
    inverseSurface = Palette.BridgeSurfaceHighest,
    inverseOnSurface = Palette.BridgeRed,
    error = Palette.BridgeRed,
    onError = Palette.BridgeSurface,
    errorContainer = Palette.BridgeSurfaceHighest,
    onErrorContainer = Palette.BridgeRed,
    outline = Palette.BridgeOutline,
    outlineVariant = Palette.BridgeRule,
    scrim = Color.Black,
    surfaceBright = Palette.BridgeSurfaceHighest,
    surfaceDim = Palette.BridgeSurface,
    surfaceContainerLowest = Palette.BridgeSurface,
    surfaceContainerLow = Palette.BridgeSurfaceMid,
    surfaceContainer = Palette.BridgeSurface,
    surfaceContainerHigh = Palette.BridgeSurfaceHigh,
    surfaceContainerHighest = Palette.BridgeSurfaceHighest,
)

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.DAY }

/**
 * @param themeMode the officer's choice from §18. Null follows the system's dark setting, which is
 *   the right default for a preview and for the first frame before preferences have loaded.
 * @param density the officer's §18 list density, published as [LocalListDensity] so that every
 *   list can honour it without taking it as a parameter.
 */
@Composable
fun DeckWatchTheme(
    themeMode: ThemeMode? = null,
    density: ListDensity = ListDensity.COMPACT,
    content: @Composable () -> Unit,
) {
    val resolved = themeMode ?: if (isSystemInDarkTheme()) ThemeMode.NIGHT else ThemeMode.DAY
    val colorScheme = when (resolved) {
        ThemeMode.DAY -> DayColorScheme
        ThemeMode.NIGHT -> NightColorScheme
        ThemeMode.BRIDGE -> BridgeColorScheme
    }
    CompositionLocalProvider(
        LocalThemeMode provides resolved,
        LocalListDensity provides density,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DeckWatchTypography,
            shapes = DeckWatchShapes,
            content = content,
        )
    }
}

/** The three schemes, for a picker that shows what it is offering — §18. */
fun colorSchemeFor(mode: ThemeMode): ColorScheme = when (mode) {
    ThemeMode.DAY -> DayColorScheme
    ThemeMode.NIGHT -> NightColorScheme
    ThemeMode.BRIDGE -> BridgeColorScheme
}

/** The colours of a solid accent surface — a primary button, the selected tab. */
@Immutable
data class AccentColors(val container: Color, val content: Color)

/**
 * The accent fill for the theme in force.
 *
 * On Day that is `primary`. Night's `primary` is a pale magenta, because it has to be read as text on
 * black; poured into a button it turned candy pink, so the fill keeps the chart's own magenta. On Bridge a 56dp bar of full red is a lamp: its hue spares the
 * rods but its area still lights the wheelhouse, so the fill drops to a dark red under bright lettering
 * and the button is found by its shape and outline instead.
 */
@Composable
@ReadOnlyComposable
fun accentColors(): AccentColors {
    val scheme = MaterialTheme.colorScheme
    return when (LocalThemeMode.current) {
        ThemeMode.DAY -> AccentColors(container = scheme.primary, content = scheme.onPrimary)
        ThemeMode.NIGHT -> AccentColors(container = Palette.MagentaLit, content = Palette.White)
        ThemeMode.BRIDGE -> AccentColors(container = scheme.primaryContainer, content = scheme.onPrimaryContainer)
    }
}

/** True while the red night-vision theme is showing, for the few things that must not keep their hue. */
@Composable
@ReadOnlyComposable
fun isBridgeTheme(): Boolean = LocalThemeMode.current == ThemeMode.BRIDGE
