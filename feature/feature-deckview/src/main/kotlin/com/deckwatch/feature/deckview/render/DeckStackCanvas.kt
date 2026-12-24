package com.deckwatch.feature.deckview.render

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.components.MarkerLod
import com.deckwatch.core.designsystem.theme.ConditionColors
import com.deckwatch.core.designsystem.theme.isBridgeTheme
import com.deckwatch.core.model.PlanShape
import com.deckwatch.feature.deckview.geometry.IsoProjection
import com.deckwatch.feature.deckview.geometry.Vec2
import com.deckwatch.feature.deckview.model.ConditionAggregate
import com.deckwatch.feature.deckview.model.DeckNode
import com.deckwatch.feature.deckview.model.MarkerNode
import com.deckwatch.feature.deckview.model.StackRenderModel
import com.deckwatch.feature.deckview.model.ZoneNode
import kotlin.math.min

/** Screen-space constants of the 2.5D renderer — §7.2. */
object DeckRenderDefaults {
    /**
     * §7.2 fixes the deck separation at 64dp. It is now the *minimum-comfort* value of a range: a
     * five-deck ship at 64dp used less than half of a phone's height and piled its decks onto each
     * other, so the stack spreads to fill the viewport it has, within these bounds.
     */
    val MinDeckHeight: Dp = 24.dp
    val MaxDeckHeight: Dp = 128.dp

    /** §7.2: "a thin extruded edge (6–10dp) on the near sides to give it physical thickness". */
    val Extrusion: Dp = 8.dp

    val OutlineWidth: Dp = 1.5.dp
    val GridWidth: Dp = 0.75.dp

    /** How much of the viewport one deck spans at zoom 1, in stack mode and in deck mode. */
    const val STACK_PLAN_FRACTION: Float = 0.56f
    const val DECK_PLAN_FRACTION: Float = 0.78f

    /** Below this zoom individual markers are replaced by one aggregated dot per zone (§7.2). */
    const val AGGREGATE_ZOOM: Float = 0.7f

    /**
     * From this zoom the stack draws full symbol tiles; below it, one sounding per item.
     *
     * A hundred 24dp tiles on a deck 200dp wide is a heap: nothing in it can be read and nothing under
     * it can be seen. At stack scale the question is *where is something wrong*, so an item in good
     * order is a small ink dot and only the others get size and colour. Which symbol it is matters
     * once you have gone to look, and by then you are on the deck's own plan.
     */
    const val SYMBOL_ZOOM: Float = 1.45f

    /** Tag labels appear at zoom ≥ 1.5× (§10.4). */
    const val LABEL_ZOOM: Float = 1.5f

    /** Touch radius for picking a marker, generous for a gloved thumb (C6). */
    val MarkerHitRadius: Dp = 26.dp

    /** How far outside the viewport a marker is still drawn, so panning does not pop. */
    val CullMargin: Dp = 48.dp

    val ZoneDotRadius: Dp = 7.dp
    val OverdueDotRadius: Dp = 4.dp
    val ShakeAmplitude: Dp = 10.dp

    val SoundingRadius: Dp = 2.dp
    val AlertRadius: Dp = 4.5.dp
    val AlertCollar: Dp = 1.5.dp

    /** Clear space kept above and below the stack when it spreads to fill the viewport. */
    private const val STACK_FILL = 0.88f

    /** How large one plan is drawn and how far apart the decks sit, for one viewport. */
    data class Metrics(val planSizePx: Float, val deckHeightPx: Float)

    /**
     * The frame's metrics, shared by the canvas and its accessibility tree so a TalkBack node is
     * always exactly over the deck it names.
     */
    fun metrics(
        viewport: Size,
        density: Density,
        deckMode: Boolean,
        model: StackRenderModel,
        activeDeckId: String?,
        angleDeg: Float,
    ): Metrics {
        val shortest = min(viewport.width, viewport.height)
        // Deck mode shows one deck, so the stack's vertical offset collapses: a deck with rank 7 must
        // sit in the middle of the screen, not seven deck heights above it.
        if (deckMode) {
            val outline = model.deck(activeDeckId)?.outline.orEmpty()
            return Metrics(fittedPlanSize(viewport, outline, angleDeg) ?: (shortest * DECK_PLAN_FRACTION), 0f)
        }
        val planSize = shortest * STACK_PLAN_FRACTION
        val deckCount = model.decks.size
        if (deckCount < 2) return Metrics(planSize, 0f)
        val projection = IsoProjection(angleDeg = angleDeg, scale = planSize, deckHeightPx = 0f)
        val corners = listOf(0f to 0f, 1f to 0f, 1f to 1f, 0f to 1f).map { (x, y) -> projection.project(x, y).y }
        val planHeight = corners.max() - corners.min()
        val spare = (viewport.height * STACK_FILL - planHeight) / (deckCount - 1)
        return with(density) {
            Metrics(planSize, spare.coerceIn(MinDeckHeight.toPx(), MaxDeckHeight.toPx()))
        }
    }

    /**
     * The plan size at which [outline] fills the viewport.
     *
     * Every deck used to be drawn at the size of a full-length hull, so a bridge deck — a sixth of the
     * ship's length — opened as a strip across the middle of an empty screen with its equipment heaped
     * on it. The fit is taken over the plan lying both along and across, so turning the ship with the
     * compass does not make it grow and shrink.
     */
    private fun fittedPlanSize(viewport: Size, outline: List<Vec2>, angleDeg: Float): Float? {
        if (outline.size < MIN_OUTLINE) return null
        val fits = listOf(0f, QUARTER_TURN).map { yaw ->
            val unit = IsoProjection(angleDeg = angleDeg, scale = 1f, deckHeightPx = 0f, yawDeg = yaw)
            val points = outline.map { unit.project(it.x, it.y) }
            val width = points.maxOf { it.x } - points.minOf { it.x }
            val height = points.maxOf { it.y } - points.minOf { it.y }
            min(viewport.width * DECK_FILL_WIDTH / width, viewport.height * DECK_FILL_HEIGHT / height)
        }
        return fits.min()
    }

    private const val MIN_OUTLINE = 3
    private const val QUARTER_TURN = 90f
    private const val DECK_FILL_WIDTH = 0.88f
    private const val DECK_FILL_HEIGHT = 0.80f
}

/** Published by the canvas each frame so the gesture layer hit-tests the pixels actually drawn. */
class DeckLayoutHolder {
    /** Not snapshot state on purpose: writing it during draw must not invalidate anything. */
    @Volatile
    var layout: StackLayout? = null
}

/**
 * The 2.5D deck stack — §7.2.
 *
 * One `Canvas`, painter's algorithm from the bottom deck up. Per deck: the extruded near edge, the
 * plan fill, the zone polygons, the optional grid, the outline, then the markers, their labels and
 * the selection overlay. Everything that changes while a finger is down is read from
 * [transform] *inside* the draw lambda, so a pan or a pinch invalidates the draw phase only.
 *
 * @param layoutHolder receives the layout drawn each frame, so the gesture layer resolves taps
 *   against exactly the pixels on screen.
 */
@Composable
@Suppress("LongParameterList") // A renderer: every argument is a distinct visual input.
fun DeckStackCanvas(
    model: StackRenderModel,
    transform: DeckTransformState,
    layoutHolder: DeckLayoutHolder,
    modifier: Modifier = Modifier,
    deckMode: Boolean = false,
    activeDeckId: String? = null,
    focusedDeckId: String? = null,
    selectedEquipmentId: String? = null,
    showGrid: Boolean = false,
    reduceMotion: Boolean = false,
) {
    val density = LocalDensity.current
    val pathCache = remember(density) { ProjectedPathCache() }
    val markerCache = remember(density) { MarkerBitmapCache(density) }
    val labelCache = remember { LabelCache() }
    val measurer = rememberTextMeasurer()
    val scheme = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = scheme.onSurface)

    val bridge = isBridgeTheme()
    val palette = remember(scheme, bridge) {
        DeckPalette(
            tinted = !bridge,
            surface = scheme.surface,
            edge = scheme.outline,
            outline = scheme.onSurface,
            grid = scheme.outlineVariant.copy(alpha = GRID_ALPHA),
            sounding = scheme.onSurfaceVariant,
            contour = scheme.outlineVariant,
            focusRing = scheme.primary,
            labelShade = scheme.surface.copy(alpha = LABEL_SHADE_ALPHA),
        )
    }
    val pulse = rememberPulse(reduceMotion)

    // Clipped: a deck panned or zoomed past the edge used to be painted over the mode switch above it.
    Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (size.minDimension <= 0f) return@Canvas
        val metrics = DeckRenderDefaults.metrics(size, this, deckMode, model, activeDeckId, transform.angleDeg)
        val decks = DeckVisibility.visibleDecks(
            model = model,
            deckMode = deckMode,
            activeDeckId = activeDeckId,
            isolatedDeckId = transform.isolatedDeckId,
        )
        val layout = StackLayout.of(
            viewport = size,
            planSizePx = metrics.planSizePx,
            deckHeightPx = metrics.deckHeightPx,
            deckCount = if (deckMode) 1 else model.decks.size,
            angleDeg = transform.angleDeg,
            zoom = transform.zoom,
            spread = transform.spread,
            pan = transform.pan + Offset(transform.shakePx, 0f),
            yawDeg = transform.yawDeg,
        )
        layoutHolder.layout = layout

        val frame = FrameContext(
            layout = layout,
            palette = palette,
            pathCache = pathCache,
            markerCache = markerCache,
            labelCache = labelCache,
            measurer = measurer,
            labelStyle = labelStyle,
            lod = MarkerLod.forZoom(layout.zoom),
            aggregated = layout.zoom < DeckRenderDefaults.AGGREGATE_ZOOM,
            soundings = !deckMode && layout.zoom < DeckRenderDefaults.SYMBOL_ZOOM,
            showLabels = layout.zoom >= DeckRenderDefaults.LABEL_ZOOM,
            showGrid = showGrid,
            selectedEquipmentId = selectedEquipmentId,
            pulse = pulse,
            dragged = transform.drag,
            occupied = decks.flatMap { deck ->
                val half = markerCache.sizePx(MarkerLod.forZoom(layout.zoom)) / 2f
                deck.markers.map { marker ->
                    val centre = layout.toScreen(deck.levelZ, marker.position)
                    Rect(centre.x - half, centre.y - half, centre.x + half, centre.y + half)
                }
            }.toMutableList(),
        )

        // The ship floats on the page: depth contours around the lowest deck, as a chart draws them
        // around anything that stands out of the water. They carry no state and sit under everything.
        if (!deckMode && transform.isolatedDeckId == null) {
            decks.firstOrNull()?.let { drawContours(it, frame) }
        }
        for (deck in decks) {
            val alpha = if (deckMode || transform.isolatedDeckId != null) {
                1f
            } else {
                DeckVisibility.alphaFor(deck, focusedDeckId, model)
            }
            if (alpha <= 0f) continue
            drawDeckSurface(deck, frame, alpha, focused = deck.deckId == focusedDeckId)
            drawDeckMarkers(deck, frame, alpha)
        }
        frame.dragged?.let { drag -> drawDraggedMarker(drag, model, frame) }
    }
}

// --------------------------------------------------------------------- frame plumbing

private data class DeckPalette(
    /** False on Bridge, where an officer's grey or blue deck tint would be the only cold light on screen. */
    val tinted: Boolean,
    val surface: Color,
    val edge: Color,
    val outline: Color,
    val grid: Color,
    val sounding: Color,
    val contour: Color,
    val focusRing: Color,
    val labelShade: Color,
)

@Suppress("LongParameterList") // Value bundle for the draw helpers; built once per frame.
private class FrameContext(
    val layout: StackLayout,
    val palette: DeckPalette,
    val pathCache: ProjectedPathCache,
    val markerCache: MarkerBitmapCache,
    val labelCache: LabelCache,
    val measurer: TextMeasurer,
    val labelStyle: TextStyle,
    val lod: MarkerLod,
    val aggregated: Boolean,
    val soundings: Boolean,
    val showLabels: Boolean,
    val showGrid: Boolean,
    val selectedEquipmentId: String?,
    /** Read inside the draw lambda, never in composition — the pulse must not recompose anything. */
    val pulse: State<Float>,
    val dragged: MarkerDrag?,
    val occupied: MutableList<Rect>,
)

@Composable
private fun rememberPulse(reduceMotion: Boolean): State<Float> {
    if (reduceMotion) return remember { mutableStateOf(STATIC_PULSE) }
    val transition = rememberInfiniteTransition(label = "deck-selection-pulse")
    return transition.animateFloat(
        initialValue = 1f,
        targetValue = MAX_PULSE,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = PULSE_MILLIS, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "deck-selection-pulse-scale",
    )
}

// --------------------------------------------------------------------- deck surface

/** Extruded near edge → fill → zones → grid → outline (§7.2 draw order). */
private fun DrawScope.drawDeckSurface(
    deck: DeckNode,
    frame: FrameContext,
    alpha: Float,
    focused: Boolean,
) {
    val layout = frame.layout
    val origin = layout.deckOrigin(deck.levelZ)
    val zoom = layout.zoom
    val outlinePath = frame.pathCache.path(deck.planHash, layout.basePathProjection) { deck.outline }
    // The officer's own tint, washed over the theme's paper. Painted solid it ignored the theme: a
    // light-grey deck stayed a light-grey slab at night and on the bridge.
    val fill = deck.colorTint?.takeIf { frame.palette.tinted }?.let { Color(it).copy(alpha = TINT_WASH).compositeOver(frame.palette.surface) }
        ?: frame.palette.surface
    val extrusion = DeckRenderDefaults.Extrusion.toPx() / zoom

    withTransform({
        translate(origin.x, origin.y)
        scale(zoom, zoom, pivot = Offset.Zero)
    }) {
        translate(0f, extrusion) {
            drawPath(outlinePath, frame.palette.edge, alpha = alpha * EDGE_ALPHA)
        }
        drawPath(outlinePath, fill, alpha = alpha * FILL_ALPHA)

        for (zone in deck.zones) {
            drawZone(zone, frame, alpha)
        }
        if (frame.showGrid && focused) {
            drawPlanGrid(frame, alpha)
        }
        if (deck.plan.shape == PlanShape.SHIP_HULL) drawCentreline(deck, frame, alpha)
        drawPath(
            path = outlinePath,
            color = if (focused) frame.palette.focusRing else frame.palette.outline,
            alpha = alpha,
            style = Stroke(width = DeckRenderDefaults.OutlineWidth.toPx() / zoom * if (focused) 2f else 1f),
        )
    }
}

/**
 * The chain line a general arrangement drawing carries from stern to stem. It is how the officer can
 * tell which way the hull is lying after turning it with the compass.
 */
private fun DrawScope.drawCentreline(deck: DeckNode, frame: FrameContext, alpha: Float) {
    val projection = frame.layout.basePathProjection
    val half = deck.plan.lengthRatio / 2f
    val bow = projection.project(PLAN_CENTRE, PLAN_CENTRE - half)
    val stern = projection.project(PLAN_CENTRE, PLAN_CENTRE + half)
    val unit = CentrelineDash.toPx() / frame.layout.zoom
    drawLine(
        color = frame.palette.contour,
        start = Offset(bow.x, bow.y),
        end = Offset(stern.x, stern.y),
        strokeWidth = DeckRenderDefaults.GridWidth.toPx() / frame.layout.zoom,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 3f, unit, unit * 0.6f, unit)),
        alpha = alpha,
    )
}

private fun DrawScope.drawContours(deck: DeckNode, frame: FrameContext) {
    val layout = frame.layout
    val origin = layout.deckOrigin(deck.levelZ)
    val path = frame.pathCache.path(deck.planHash, layout.basePathProjection) { deck.outline }
    val lineWidth = 1.dp.toPx()
    val drop = DeckRenderDefaults.Extrusion.toPx()
    for (step in 1..CONTOUR_COUNT) {
        val scale = layout.zoom * (1f + step * CONTOUR_STEP)
        withTransform({
            translate(origin.x, origin.y + drop)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawPath(
                path = path,
                color = frame.palette.contour,
                alpha = 1f - (step - 1f) / CONTOUR_COUNT,
                style = Stroke(width = lineWidth / scale, join = StrokeJoin.Round),
            )
        }
    }
}

private fun DrawScope.drawZone(zone: ZoneNode, frame: FrameContext, alpha: Float) {
    if (zone.polygon.size < MIN_POLYGON) return
    val path = frame.pathCache.path(zone.polygon.hashCode(), frame.layout.basePathProjection) {
        zone.polygon
    }
    val colour = if (frame.palette.tinted) Color(zone.colorArgb) else frame.palette.contour
    drawPath(path, colour, alpha = alpha * ZONE_ALPHA)
}

/** The optional placement grid of §7.2, projected with the deck so it lies flat on it. */
private fun DrawScope.drawPlanGrid(frame: FrameContext, alpha: Float) {
    val projection = frame.layout.basePathProjection
    val width = DeckRenderDefaults.GridWidth.toPx() / frame.layout.zoom
    for (step in 0..GRID_DIVISIONS) {
        val t = step.toFloat() / GRID_DIVISIONS
        val top = projection.project(t, 0f)
        val bottom = projection.project(t, 1f)
        val left = projection.project(0f, t)
        val right = projection.project(1f, t)
        drawLine(frame.palette.grid, Offset(top.x, top.y), Offset(bottom.x, bottom.y), width, alpha = alpha)
        drawLine(frame.palette.grid, Offset(left.x, left.y), Offset(right.x, right.y), width, alpha = alpha)
    }
}

// --------------------------------------------------------------------- markers

private fun DrawScope.drawDeckMarkers(deck: DeckNode, frame: FrameContext, alpha: Float) {
    if (frame.aggregated) {
        drawAggregatedDots(deck, frame, alpha)
        return
    }
    val layout = frame.layout
    val margin = DeckRenderDefaults.CullMargin.toPx()
    val markerSize = frame.markerCache.sizePx(frame.lod)
    val soundingRadius = DeckRenderDefaults.SoundingRadius.toPx()
    for (marker in deck.markers) {
        if (marker.equipmentId == frame.dragged?.equipmentId) continue
        val centre = layout.toScreen(deck.levelZ, marker.position)
        // Cull markers outside the viewport before drawing anything — §7.2.
        if (isOffscreen(centre, margin)) continue
        if (frame.soundings) {
            if (!marker.needsAttention) drawCircle(frame.palette.sounding, soundingRadius, centre, alpha = alpha)
        } else {
            drawMarker(marker, centre, markerSize, frame, alpha)
        }
    }
    if (!frame.soundings) return
    // Second pass, so a problem is never drawn underneath an item in good order.
    for (marker in deck.markers) {
        if (!marker.needsAttention && marker.equipmentId != frame.selectedEquipmentId) continue
        val centre = layout.toScreen(deck.levelZ, marker.position)
        if (isOffscreen(centre, margin)) continue
        val radius = DeckRenderDefaults.AlertRadius.toPx()
        if (marker.equipmentId == frame.selectedEquipmentId) {
            drawCircle(frame.palette.focusRing, radius * SELECTED_SOUNDING, centre, alpha = alpha)
        }
        drawCircle(frame.palette.surface, radius + DeckRenderDefaults.AlertCollar.toPx(), centre, alpha = alpha)
        drawCircle(marker.attentionColor(), radius, centre, alpha = alpha)
    }
}

private fun MarkerNode.attentionColor(): Color =
    if (overdue) ConditionColors.OutOfService else ConditionColors.of(condition)

/** True when a marker's centre is far enough outside the viewport not to be worth drawing. */
private fun DrawScope.isOffscreen(centre: Offset, margin: Float): Boolean {
    val horizontal = centre.x < -margin || centre.x > size.width + margin
    val vertical = centre.y < -margin || centre.y > size.height + margin
    return horizontal || vertical
}

private fun DrawScope.drawMarker(
    marker: MarkerNode,
    centre: Offset,
    markerSize: Float,
    frame: FrameContext,
    alpha: Float,
) {
    val selected = marker.equipmentId == frame.selectedEquipmentId
    if (selected) {
        val pulse = frame.pulse.value
        drawCircle(
            color = ConditionColors.of(marker.condition),
            radius = markerSize * SELECTION_RADIUS_RATIO * pulse,
            center = centre,
            alpha = alpha * (PULSE_FADE_BASE - pulse).coerceIn(0f, 1f),
            style = Stroke(width = markerSize * SELECTION_STROKE_RATIO),
        )
    }
    val bitmap = frame.markerCache.bitmap(
        symbolKey = marker.symbolKey,
        condition = marker.condition,
        outOfService = marker.outOfService,
        lod = frame.lod,
    )
    drawImage(
        image = bitmap,
        topLeft = frame.markerCache.topLeftFor(centre, frame.lod),
        alpha = alpha,
    )
    if (marker.overdue) {
        drawCircle(
            color = ConditionColors.OutOfService,
            radius = DeckRenderDefaults.OverdueDotRadius.toPx(),
            center = Offset(centre.x + markerSize / 2f, centre.y - markerSize / 2f),
            alpha = alpha,
        )
    }
    if (frame.showLabels) {
        drawTagLabel(marker.tag, centre, markerSize, frame, alpha)
    }
}

private fun DrawScope.drawTagLabel(
    tag: String,
    centre: Offset,
    markerSize: Float,
    frame: FrameContext,
    alpha: Float,
) {
    val measured = frame.labelCache.measure(frame.measurer, tag, frame.labelStyle)
    val candidates = listOf(
        Offset(centre.x - measured.size.width / 2f, centre.y + markerSize / 2f + LABEL_GAP_PX),
        Offset(centre.x - measured.size.width / 2f, centre.y - markerSize / 2f - LABEL_GAP_PX - measured.size.height),
    )
    val topLeft = candidates.firstOrNull { position ->
        val bounds = Rect(position.x - LABEL_PAD_PX, position.y,
            position.x + measured.size.width + LABEL_PAD_PX, position.y + measured.size.height)
        bounds.left >= 0f && bounds.right <= size.width && bounds.top >= 0f && bounds.bottom <= size.height &&
            frame.occupied.none { it.overlaps(bounds) }
    } ?: return
    frame.occupied += Rect(topLeft.x - LABEL_PAD_PX, topLeft.y,
        topLeft.x + measured.size.width + LABEL_PAD_PX, topLeft.y + measured.size.height)
    drawRect(
        color = frame.palette.labelShade,
        topLeft = Offset(topLeft.x - LABEL_PAD_PX, topLeft.y),
        size = Size(
            width = measured.size.width + LABEL_PAD_PX * 2f,
            height = measured.size.height.toFloat(),
        ),
        alpha = alpha,
    )
    drawText(textLayoutResult = measured, topLeft = topLeft, alpha = alpha)
}

/**
 * The low-zoom LOD of §7.2: one dot per zone, coloured by the worst condition in it, plus one dot
 * for the deck's unzoned equipment.
 */
private fun DrawScope.drawAggregatedDots(deck: DeckNode, frame: FrameContext, alpha: Float) {
    val radius = DeckRenderDefaults.ZoneDotRadius.toPx()
    for (zone in deck.zones) {
        if (zone.markerCount == 0) continue
        val centre = frame.layout.toScreen(deck.levelZ, zone.centroid)
        drawCircle(ConditionColors.of(zone.worstCondition), radius, centre, alpha = alpha)
        if (zone.overdueCount > 0) {
            drawCircle(
                color = ConditionColors.OutOfService,
                radius = DeckRenderDefaults.OverdueDotRadius.toPx(),
                center = Offset(centre.x + radius, centre.y - radius),
                alpha = alpha,
            )
        }
    }
    val unzoned = deck.unzonedMarkers
    if (unzoned.isNotEmpty()) {
        val centre = frame.layout.toScreen(deck.levelZ, PLAN_CENTRE, PLAN_CENTRE)
        drawCircle(
            color = ConditionColors.of(ConditionAggregate.worstOf(unzoned)),
            radius = radius,
            center = centre,
            alpha = alpha,
        )
    }
}

/** The picked-up marker, drawn last so it floats over everything, with its live coordinates (§7.2). */
private fun DrawScope.drawDraggedMarker(drag: MarkerDrag, model: StackRenderModel, frame: FrameContext) {
    val deck = model.deck(drag.deckId) ?: return
    val marker = deck.markers.firstOrNull { it.equipmentId == drag.equipmentId } ?: return
    val centre = frame.layout.toScreen(drag.levelZ, drag.planX, drag.planY)
    val bitmap = frame.markerCache.bitmap(
        symbolKey = marker.symbolKey,
        condition = marker.condition,
        outOfService = marker.outOfService,
        lod = MarkerLod.LARGE,
    )
    val size = frame.markerCache.sizePx(MarkerLod.LARGE)
    drawCircle(
        color = if (drag.insideOutline) frame.palette.focusRing else ConditionColors.OutOfService,
        radius = size * DRAG_HALO_RATIO,
        center = centre,
        alpha = DRAG_HALO_ALPHA,
    )
    drawImage(image = bitmap, topLeft = Offset(centre.x - size / 2f, centre.y - size / 2f))
    val readout = frame.measurer.measure(
        text = formatCoordinates(drag.planX, drag.planY),
        style = frame.labelStyle,
        maxLines = 1,
    )
    drawText(
        textLayoutResult = readout,
        topLeft = Offset(centre.x - readout.size.width / 2f, centre.y - size - readout.size.height),
    )
}

private fun formatCoordinates(x: Float, y: Float): String {
    val px = (x * COORDINATE_SCALE).toInt()
    val py = (y * COORDINATE_SCALE).toInt()
    return "$px, $py"
}

private const val MIN_POLYGON = 3
private const val GRID_DIVISIONS = 20
private const val PLAN_CENTRE = 0.5f
private const val EDGE_ALPHA = 0.55f
private const val TINT_WASH = 0.35f
private const val CONTOUR_COUNT = 3
private const val CONTOUR_STEP = 0.17f
private const val SELECTED_SOUNDING = 2f
private val CentrelineDash = 4.dp
private const val FILL_ALPHA = 0.96f
private const val ZONE_ALPHA = 0.55f
private const val GRID_ALPHA = 0.5f
private const val LABEL_SHADE_ALPHA = 0.72f
private const val LABEL_GAP_PX = 3f
private const val LABEL_PAD_PX = 2f
private const val SELECTION_RADIUS_RATIO = 0.78f
private const val SELECTION_STROKE_RATIO = 0.09f
private const val PULSE_MILLIS = 900
private const val MAX_PULSE = 1.34f

/** Fades the pulse ring out as it grows: alpha = base − scale, matching `EquipmentMarker`. */
private const val PULSE_FADE_BASE = 2.3f
private const val STATIC_PULSE = 1.2f
private const val DRAG_HALO_RATIO = 0.85f
private const val DRAG_HALO_ALPHA = 0.35f

/** The live readout shows plan percent, which is what the officer can reason about. */
private const val COORDINATE_SCALE = 100f
