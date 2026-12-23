package com.deckwatch.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.deckwatch.core.model.ConditionGrade
import com.deckwatch.core.model.Severity
import com.deckwatch.core.model.TaskStatus
import kotlin.math.max
import kotlin.math.min

/**
 * Semantic, fixed condition colours — §14. These never change with the theme
 * so that a grade reads identically on deck, at night and on the bridge.
 */
object ConditionColors {
    val Good = Color(0xFF1B873F)
    val Acceptable = Color(0xFF6FA82C)
    val Monitor = Color(0xFFE8A317)
    val Defective = Color(0xFFE5661B)
    val OutOfService = Color(0xFFC2261B)
    val NotChecked = Color(0xFF8A8F98)

    fun of(grade: ConditionGrade): Color = when (grade) {
        ConditionGrade.GOOD -> Good
        ConditionGrade.ACCEPTABLE -> Acceptable
        ConditionGrade.MONITOR -> Monitor
        ConditionGrade.DEFECTIVE -> Defective
        ConditionGrade.OUT_OF_SERVICE -> OutOfService
        ConditionGrade.NOT_CHECKED -> NotChecked
    }

    fun of(status: TaskStatus): Color = when (status) {
        TaskStatus.OVERDUE -> OutOfService
        TaskStatus.DUE_SOON -> Monitor
        TaskStatus.PENDING -> NotChecked
        TaskStatus.DONE -> Good
        TaskStatus.SKIPPED -> Defective
        TaskStatus.NOT_APPLICABLE -> NotChecked
    }

    fun of(severity: Severity): Color = when (severity) {
        Severity.OBSERVATION -> NotChecked
        Severity.MINOR -> Monitor
        Severity.MAJOR -> Defective
        Severity.CRITICAL_DETAINABLE -> OutOfService
    }
}

/** Signage grounds — used for symbol tiles only, never as UI chrome — §14. */
object SignageColors {
    val LsaGreen = Color(0xFF009639)
    val FfeRed = Color(0xFFC8102E)
    val MandatoryBlue = Color(0xFF005EB8)
    val WarningYellow = Color(0xFFFFD100)

    /** Fire-control-plan media colour code — §10.1. */
    val MediaCo2Grey = Color(0xFF8A8F98)
    val MediaOtherGasBrown = Color(0xFF8B5A2B)
    val MediaPowderWhite = Color(0xFFF2F2F2)
    val MediaFoamYellow = Color(0xFFF0C419)
    val MediaWaterGreen = Color(0xFF2E8B57)
    val MediaSprinklerOrange = Color(0xFFE8731A)
}

/**
 * The structural palette, taken from the Admiralty chart — §14.
 *
 * A chart is the one document every deck officer already reads at arm's length, in daylight and at
 * night, and its colours carry fixed meanings: white paper for deep water, blue for the shallows,
 * buff for land, black for everything surveyed. The app borrows that ground so it reads as a ship's
 * document rather than as a phone app.
 *
 * ### Why the accent is magenta
 *
 * Charts print the navigator's own overlay — cautions, routeing, light flares — in magenta, because
 * nothing else on the sheet is. The same holds here, and it is arithmetic rather than taste: the
 * condition grades use green, lime, amber, orange, red and grey, the signage grounds use green, red,
 * blue and yellow, and the extinguisher media add brown. Magenta is the one hue left, so a button can
 * never be mistaken for a grade. The previous accent was amber, which *is* the Monitor grade.
 */
internal object Palette {
    val White = Color(0xFFFFFFFF)

    /** Ground of the neutral machinery and document symbols, which belong to no signage colour. */
    val SymbolSlate = Color(0xFF5C6779)

    // Day: chart paper.
    val Paper = Color(0xFFF1F6F9)
    val ShallowPale = Color(0xFFE6EFF4)
    val Shallow = Color(0xFFD9E8F0)
    val ShallowDeep = Color(0xFFC9DEE9)
    val Contour = Color(0xFFB7CCD8)
    val Sounding = Color(0xFF657E8E)
    val InkSoft = Color(0xFF354B5B)
    val Ink = Color(0xFF0B1F2E)
    val ChartBlue = Color(0xFF1D4D69)

    val Magenta = Color(0xFF9C1364)
    val MagentaLit = Color(0xFFB3247A)
    val MagentaPale = Color(0xFFF7DCEA)
    val MagentaDeep = Color(0xFF560636)

    val Buff = Color(0xFFF5E6B8)
    val BuffDeep = Color(0xFF6B5000)
    val BuffInk = Color(0xFF382A00)

    // Night: the same chart with the lamp out.
    val NightDeep = Color(0xFF050F17)
    val NightGround = Color(0xFF08151F)
    val NightSurface = Color(0xFF0D1E2B)
    val NightRaised = Color(0xFF132938)
    val NightHigh = Color(0xFF193445)
    val NightHighest = Color(0xFF214154)
    val NightContour = Color(0xFF2B4B5E)
    val NightSounding = Color(0xFF6D8898)
    val NightInkSoft = Color(0xFFA9BFCC)
    val NightInk = Color(0xFFDFEAF0)
    val NightBlue = Color(0xFF9FCBE2)
    val NightMagenta = Color(0xFFF291C8)
    val NightMagentaDeep = Color(0xFF611744)
    val NightMagentaPale = Color(0xFFFFD8EA)
    val NightBuff = Color(0xFFE6CF8C)
    val NightBuffDeep = Color(0xFF453912)
    val NightRed = Color(0xFFFF8674)

    /*
     * Bridge (night-vision) ramp.
     *
     * What preserves dark adaptation is the *spectrum*, not the dimness: rods are insensitive to
     * long wavelengths, so a red with almost no green or blue in it leaves night vision alone even
     * when it is bright enough to read. Absolute brightness is the phone's own slider, and dimming
     * the ink in the theme as well only produces text nobody can read on a moving bridge.
     *
     * So these are chosen for two things: green and blue held far below red, and enough contrast
     * against a near-black ground to clear WCAG AA. ThemeContrastTest holds both.
     */
    val BridgeRed = Color(0xFFFF2E1F)
    val BridgeRedDim = Color(0xFF7A1410)
    val BridgeOnDark = Color(0xFFE64337)
    val BridgeOutline = Color(0xFF962016)
    val BridgeRule = Color(0xFF3D0D09)
    val BridgeAccent = Color(0xFF3A0B07)
    val BridgeSurface = Color(0xFF0D0202)
    val BridgeSurfaceMid = Color(0xFF140303)
    val BridgeSurfaceHigh = Color(0xFF1A0505)
    val BridgeSurfaceHighest = Color(0xFF240807)
}

/**
 * The ink that reads on a solid [ground]: chart ink or white, whichever has the higher contrast.
 *
 * White was used on every filled chip, which is 2.1:1 on the Monitor amber — invisible through a
 * visor. Choosing per colour keeps every grade above 4.5:1 without touching the fixed grade colours.
 */
fun contentColorOn(ground: Color): Color =
    if (contrastRatio(Color.White, ground) >= contrastRatio(Palette.Ink, ground)) Color.White else Palette.Ink

/** WCAG relative-luminance contrast ratio between two opaque colours. */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance() + LUMINANCE_OFFSET
    val lb = b.luminance() + LUMINANCE_OFFSET
    return max(la, lb) / min(la, lb)
}

private const val LUMINANCE_OFFSET = 0.05f
