package com.deckwatch.feature.inspection.today

import com.deckwatch.core.model.ConditionGrade
import com.deckwatch.core.model.Deck
import com.deckwatch.core.model.Equipment
import com.deckwatch.core.model.PlanShape

/** What one mark on the profile says. Ordered: the worst mark on a deck is the one that names it. */
enum class ProfileMark { QUIET, MONITOR, DEFECTIVE, OUT_OF_SERVICE, LATE }

/** One item of equipment, placed along the ship. [along] runs 0 at the stern to 1 at the bow. */
data class ProfileTick(val along: Float, val mark: ProfileMark)

/** One deck seen from the side. [from] and [to] are its ends on the same stern-to-bow axis. */
data class ProfileDeck(
    val deckId: String,
    val name: String,
    val shortCode: String,
    val from: Float,
    val to: Float,
    val ticks: List<ProfileTick>,
) {
    /** Items on this deck that are late or graded below Acceptable. */
    val attentionCount: Int get() = ticks.count { it.mark != ProfileMark.QUIET }
}

/**
 * The ship in profile — the picture at the head of Today.
 *
 * The register already knows where everything is, but every other view of it is either a list or a
 * plan of one deck at a time. Seen from the side, the whole vessel fits on a phone in one look, and
 * the question of a watch — *where on this ship is something wrong* — has an answer with a shape.
 *
 * Nothing here is illustrative. A deck's ends come from its plan, a mark's position from the item's
 * own coordinates, and its colour from the item's grade or its overdue work.
 *
 * @param decks highest first, the order they are drawn down the page.
 * @param hullDeckIndex the uppermost deck drawn with a ship's hull; everything from it down is inside
 *   the hull and everything above is superstructure. Null when no deck has a hull outline, in which
 *   case the profile is drawn as plain decks rather than with an invented one.
 */
data class ShipProfile(
    val decks: List<ProfileDeck> = emptyList(),
    val hullDeckIndex: Int? = null,
) {
    val isEmpty: Boolean get() = decks.isEmpty()
    val itemCount: Int get() = decks.sumOf { it.ticks.size }
    val attentionCount: Int get() = decks.sumOf { it.attentionCount }

    companion object {

        /**
         * @param lateEquipmentIds equipment with overdue work, as the work list counts it. Passed in
         *   rather than derived from `nextDueDate`, so tolerance windows are honoured once, in
         *   [com.deckwatch.feature.inspection.DueBucketing].
         */
        fun of(decks: List<Deck>, equipment: List<Equipment>, lateEquipmentIds: Set<String>): ShipProfile {
            val byDeck = equipment.filter { it.deletedAt == null }.groupBy { it.deckId }
            val ordered = decks.sortedByDescending { it.levelIndex }
            val hullIndex = ordered.indexOfFirst { it.plan.shape == PlanShape.SHIP_HULL }
            return ShipProfile(
                decks = ordered.map { deck ->
                    val length = deck.plan.lengthRatio.coerceIn(MIN_LENGTH, 1f)
                    ProfileDeck(
                        deckId = deck.id,
                        name = deck.name,
                        shortCode = deck.shortCode?.takeIf { it.isNotBlank() } ?: deck.name.take(SHORT_CODE_LENGTH),
                        from = (1f - length) / 2f,
                        to = (1f + length) / 2f,
                        ticks = byDeck[deck.id].orEmpty().map { item ->
                            // Plans are drawn bow-up, so y grows aft; one drawn bow-down is mirrored.
                            val y = item.posY.coerceIn(0f, 1f)
                            ProfileTick(
                                along = if (deck.plan.bowAtTop) 1f - y else y,
                                mark = markOf(item, item.id in lateEquipmentIds),
                            )
                        }.sortedBy { it.mark },
                    )
                },
                hullDeckIndex = hullIndex.takeIf { it >= 0 },
            )
        }

        private fun markOf(item: Equipment, late: Boolean): ProfileMark = when {
            late -> ProfileMark.LATE
            item.condition == ConditionGrade.OUT_OF_SERVICE -> ProfileMark.OUT_OF_SERVICE
            item.condition == ConditionGrade.DEFECTIVE -> ProfileMark.DEFECTIVE
            item.condition == ConditionGrade.MONITOR -> ProfileMark.MONITOR
            else -> ProfileMark.QUIET
        }

        private const val MIN_LENGTH = 0.05f
        private const val SHORT_CODE_LENGTH = 2
    }
}
