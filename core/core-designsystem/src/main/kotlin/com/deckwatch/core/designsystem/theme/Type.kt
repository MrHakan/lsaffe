package com.deckwatch.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.deckwatch.core.designsystem.R

/*
 * Three voices — §14.
 *
 * The app used to carry no typeface at all, on the argument that a font file is weight for no gain.
 * One half of that turned out to be wrong in a way that matters: Android's `monospace` is Droid Sans
 * Mono, whose zero has neither slash nor dot, so `FE-UD-O1` and `FE-UD-01` were the same picture —
 * the exact mistake §14 asks a monospace to prevent. Fixing that needs a file, and once the app
 * ships one it may as well ship the right ones. All four together are under 250 kB and are licensed
 * under the SIL OFL; provenance is in docs/FONT_LICENSING.md.
 */

/**
 * Barlow, for reading. It descends from road signs and number plates — lettering cut to be read fast,
 * at an angle, by someone doing something else — and runs a little narrow, which is what gives Turkish
 * maintenance titles room on a phone. Its *Medium* stands in for regular on purpose: a 400 weight
 * thins out to nothing in direct sun.
 */
val BodyFontFamily: FontFamily = FontFamily(
    Font(R.font.barlow_medium, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_semibold, FontWeight.Bold),
)

/** Barlow Condensed, for headings and counts: the proportions of a draught mark on a hull. */
val DisplayFontFamily: FontFamily = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
)

/**
 * Red Hat Mono, for tags, serials and certificate numbers — those get read aloud and cross-checked
 * against paperwork. The zero is slashed, and 1, l and I are three different shapes.
 */
val TagFontFamily: FontFamily = FontFamily(
    Font(R.font.red_hat_mono_semibold, FontWeight.SemiBold),
)

private fun display(size: Int, line: Int) = TextStyle(
    fontFamily = DisplayFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = size.sp,
    lineHeight = line.sp,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Medium) = TextStyle(
    fontFamily = BodyFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
)

val DeckWatchTypography = Typography(
    displayLarge = display(size = 48, line = 50),
    displayMedium = display(size = 40, line = 42),
    displaySmall = display(size = 34, line = 37),
    headlineLarge = display(size = 32, line = 35),
    headlineMedium = display(size = 28, line = 31),
    headlineSmall = display(size = 25, line = 29),
    titleLarge = display(size = 23, line = 27),
    titleMedium = body(size = 17, line = 22, weight = FontWeight.SemiBold),
    titleSmall = body(size = 15, line = 20, weight = FontWeight.SemiBold),
    bodyLarge = body(size = 16, line = 22),
    bodyMedium = body(size = 15, line = 21),
    bodySmall = body(size = 13, line = 18),
    labelLarge = body(size = 15, line = 19, weight = FontWeight.SemiBold),
    labelMedium = body(size = 13, line = 17, weight = FontWeight.SemiBold),
    labelSmall = body(size = 11, line = 14, weight = FontWeight.SemiBold),
)

/**
 * A section heading: condensed, sentence case, on a hairline rule.
 *
 * Sentence case is a correctness fix as much as a style. Headings used to be upper-cased in code, and
 * `uppercase()` without a locale turns Turkish *Bitiş* into *BITIŞ* — a different, misspelt word.
 */
@Composable
@ReadOnlyComposable
fun sectionTextStyle(): TextStyle = TextStyle(
    fontFamily = DisplayFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 19.sp,
    lineHeight = 23.sp,
)

/** Monospace style for equipment tags / serial numbers. */
@Composable
@ReadOnlyComposable
fun tagTextStyle(): TextStyle = TextStyle(
    fontFamily = TagFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 18.sp,
)

/** Figures that line up in a column — counts, day deltas, dates. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
