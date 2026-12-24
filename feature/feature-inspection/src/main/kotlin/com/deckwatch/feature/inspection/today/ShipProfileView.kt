package com.deckwatch.feature.inspection.today

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.theme.ConditionColors
import com.deckwatch.core.designsystem.theme.tabular
import kotlin.math.max

/**
 * The ship from the side, bow to the right, afloat on the page.
 *
 * Every item in the register is one stroke at its own place along its own deck. Items in good order
 * are thin ink and recede into texture; the ones that need someone are tall, coloured and capped, so
 * the eye goes to them and to nothing else. The hull, the sea and its depth contours are drawn in the
 * chart's own blues and carry no state.
 *
 * On first showing, the marks appear from stern to bow in one sweep. It happens once per visit to the
 * app, not on every tab change, and Compose drops it to nothing when the system animator scale is 0.
 *
 * @param description the whole picture in words. It is the only accessible form of the drawing, so it
 *   names each deck that has something on it.
 */
@Composable
fun ShipProfileView(
    profile: ShipProfile,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    // The codes stand beside deck bands of a fixed height, so they grow with the font size up to what a
    // band can hold; the whole drawing is described in words for anyone who needs it larger.
    val fontScale = LocalDensity.current.fontScale
    val labelScale = fontScale.coerceIn(1f, MAX_LABEL_SCALE)
    val label = MaterialTheme.typography.labelMedium
    val codeStyle = label.copy(fontSize = label.fontSize * (labelScale / fontScale.coerceAtLeast(1f)))
    val countStyle = codeStyle.tabular()

    var swept by rememberSaveable { mutableStateOf(false) }
    val sweep = remember { Animatable(if (swept) 1f else 0f) }
    LaunchedEffect(Unit) {
        sweep.animateTo(1f, tween(durationMillis = SWEEP_MILLIS, easing = LinearOutSlowInEasing))
        swept = true
    }

    val bands = profile.decks.size.coerceAtLeast(1)
    val bandHeight = (MaxBandsHeight / bands).coerceIn(MinBand, MaxBand)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(SkyHeight + bandHeight * bands + KeelHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        val frame = ProfileFrame(
            labelWidth = LabelWidth.toPx() * labelScale,
            right = size.width - CountWidth.toPx() * labelScale,
            top = SkyHeight.toPx(),
            band = bandHeight.toPx(),
        )
        drawSea(profile, frame, scheme)
        drawHull(profile, frame, scheme)
        profile.decks.forEachIndexed { index, deck ->
            drawDeck(deck, index, profile, frame, scheme)
            drawTicks(deck, index, frame, scheme, sweep.value)
            drawDeckLabels(deck, index, frame, scheme, measurer, codeStyle, countStyle)
        }
    }
}

/** Where the ship sits on the canvas, shared by every pass so they cannot disagree. */
private class ProfileFrame(
    labelWidth: Float,
    val right: Float,
    val top: Float,
    val band: Float,
) {
    val left: Float = labelWidth
    private val width: Float = right - left

    fun x(along: Float): Float = left + along * width
    fun bandTop(index: Int): Float = top + index * band
}

/** Shallow water up to the waterline, with two depth contours below it — the chart's own idiom. */
private fun DrawScope.drawSea(profile: ShipProfile, frame: ProfileFrame, scheme: ColorScheme) {
    val hull = profile.hullDeckIndex ?: (profile.decks.size - 1)
    val waterline = frame.bandTop(hull) + frame.band * FREEBOARD_BANDS
    drawRect(
        color = scheme.secondaryContainer,
        topLeft = Offset(0f, waterline),
        size = Size(size.width, size.height - waterline),
    )
    val stroke = Stroke(width = ContourWidth.toPx())
    for (step in 1..CONTOURS) {
        val y = waterline + (size.height - waterline) * step / (CONTOURS + 1f)
        val dip = (size.height - y) * CONTOUR_DIP
        val contour = Path().apply {
            moveTo(0f, y)
            cubicTo(size.width * 0.25f, y - dip, size.width * 0.55f, y + dip, size.width, y - dip / 2f)
        }
        drawPath(contour, scheme.outlineVariant, style = stroke)
    }
    drawLine(scheme.outline, Offset(0f, waterline), Offset(size.width, waterline), ContourWidth.toPx())
}

/**
 * The hull envelope around every deck from the main deck down: raked bow, cut-away stern, flat keel.
 *
 * Drawn only when the register actually has a hull-shaped deck. The lower decks sit inside it.
 */
private fun DrawScope.drawHull(profile: ShipProfile, frame: ProfileFrame, scheme: ColorScheme) {
    val hullIndex = profile.hullDeckIndex ?: return
    val main = profile.decks[hullIndex]
    val deckY = frame.bandTop(hullIndex)
    val keelY = frame.bandTop(profile.decks.size) + frame.band * KEEL_BANDS
    val stern = frame.x(main.from)
    val bow = frame.x(main.to)
    val length = bow - stern
    val rake = length * BOW_RAKE
    val hull = Path().apply {
        moveTo(stern, deckY)
        lineTo(bow, deckY)
        quadraticTo(bow - rake * 0.35f, deckY + (keelY - deckY) * 0.55f, bow - rake, keelY)
        lineTo(stern + length * STERN_CUT, keelY)
        quadraticTo(stern, keelY, stern, deckY + (keelY - deckY) * 0.45f)
        close()
    }
    drawPath(hull, scheme.surface)
    drawPath(hull, scheme.onSurface, style = Stroke(width = HullWidth.toPx()))
}

/** A superstructure deck is a white block; a deck inside the hull is one ink line with its own ends. */
private fun DrawScope.drawDeck(
    deck: ProfileDeck,
    index: Int,
    profile: ShipProfile,
    frame: ProfileFrame,
    scheme: ColorScheme,
) {
    val top = frame.bandTop(index)
    val from = frame.x(deck.from)
    val to = frame.x(deck.to)
    val hullIndex = profile.hullDeckIndex
    val insideHull = hullIndex != null && index > hullIndex
    if (hullIndex == null || index < hullIndex) {
        drawRect(scheme.surface, Offset(from, top), Size(to - from, frame.band))
        drawRect(
            scheme.onSurface,
            Offset(from, top),
            Size(to - from, frame.band),
            style = Stroke(width = HullWidth.toPx()),
        )
    } else if (insideHull) {
        drawLine(scheme.outline, Offset(from, top), Offset(to, top), DeckWidth.toPx())
        drawLine(scheme.outline, Offset(from, top), Offset(from, top + frame.band), DeckWidth.toPx())
        drawLine(scheme.outline, Offset(to, top), Offset(to, top + frame.band), DeckWidth.toPx())
    }
}

private fun DrawScope.drawTicks(
    deck: ProfileDeck,
    index: Int,
    frame: ProfileFrame,
    scheme: ColorScheme,
    sweep: Float,
) {
    val base = frame.bandTop(index) + frame.band
    // Quiet marks first — the list is sorted by severity — so an alarm is never drawn under one.
    for (tick in deck.ticks) {
        if (tick.along > sweep) continue
        val x = frame.x(tick.along)
        val colour = colourOf(tick.mark)
        if (colour == null) {
            drawLine(
                color = scheme.outline,
                start = Offset(x, base - frame.band * QUIET_FOOT),
                end = Offset(x, base - frame.band * QUIET_HEAD),
                strokeWidth = QuietWidth.toPx(),
            )
        } else {
            val head = base - frame.band * ALERT_HEAD
            drawLine(colour, Offset(x, base - 1f), Offset(x, head), AlertWidth.toPx())
            // A white collar keeps neighbouring caps apart where several items share one station.
            drawCircle(scheme.surface, AlertCap.toPx() + CollarWidth.toPx(), Offset(x, head))
            drawCircle(colour, AlertCap.toPx(), Offset(x, head))
        }
    }
}

@Suppress("LongParameterList") // Draw helper: the two text styles and the measurer come from composition.
private fun DrawScope.drawDeckLabels(
    deck: ProfileDeck,
    index: Int,
    frame: ProfileFrame,
    scheme: ColorScheme,
    measurer: TextMeasurer,
    codeStyle: TextStyle,
    countStyle: TextStyle,
) {
    val centreY = frame.bandTop(index) + frame.band / 2f
    val code = measurer.measure(
        text = deck.shortCode,
        style = codeStyle.copy(color = scheme.onSurface),
        maxLines = 1,
        overflow = TextOverflow.Clip,
        constraints = Constraints(maxWidth = max(1, (frame.left - LabelInset.toPx()).toInt())),
    )
    drawText(code, topLeft = Offset(LabelInset.toPx(), centreY - code.size.height / 2f))

    if (deck.attentionCount == 0) return
    val worst = deck.ticks.maxOf { it.mark }
    val count = measurer.measure(deck.attentionCount.toString(), countStyle.copy(color = scheme.onSurface), maxLines = 1)
    val swatch = SwatchSize.toPx()
    val left = frame.right + LabelInset.toPx()
    drawRoundRect(
        color = colourOf(worst) ?: scheme.outline,
        topLeft = Offset(left, centreY - swatch / 2f),
        size = Rect(0f, 0f, swatch, swatch).size,
        cornerRadius = CornerRadius(2.dp.toPx()),
    )
    drawText(count, topLeft = Offset(left + swatch + SwatchGap.toPx(), centreY - count.size.height / 2f))
}

private fun colourOf(mark: ProfileMark): Color? = when (mark) {
    ProfileMark.QUIET -> null
    ProfileMark.MONITOR -> ConditionColors.Monitor
    ProfileMark.DEFECTIVE -> ConditionColors.Defective
    ProfileMark.OUT_OF_SERVICE, ProfileMark.LATE -> ConditionColors.OutOfService
}

private const val MAX_LABEL_SCALE = 1.4f
private const val SWEEP_MILLIS = 700
private const val CONTOURS = 2
private const val CONTOUR_DIP = 0.35f

/** The waterline sits this many deck heights below the main deck. */
private const val FREEBOARD_BANDS = 0.85f
private const val KEEL_BANDS = 0.4f
private const val BOW_RAKE = 0.12f
private const val STERN_CUT = 0.07f

private const val QUIET_FOOT = 0.14f
private const val QUIET_HEAD = 0.52f
private const val ALERT_HEAD = 0.72f

private val SkyHeight = 12.dp
private val KeelHeight = 26.dp
private val MaxBand: Dp = 26.dp
private val MinBand: Dp = 13.dp
private val MaxBandsHeight = 170.dp
private val LabelWidth = 40.dp
private val CountWidth = 42.dp
private val LabelInset = 10.dp
private val HullWidth = 1.75.dp
private val DeckWidth = 1.dp
private val ContourWidth = 1.dp
private val QuietWidth = 1.25.dp
private val AlertWidth = 2.5.dp
private val AlertCap = 3.5.dp
private val CollarWidth = 1.dp
private val SwatchSize = 9.dp
private val SwatchGap = 5.dp
