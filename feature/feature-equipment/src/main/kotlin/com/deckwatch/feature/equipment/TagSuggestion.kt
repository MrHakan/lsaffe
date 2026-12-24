package com.deckwatch.feature.equipment

/**
 * Tag auto-numbering — §7.5 step 3.
 *
 * A tag is the ship's own identifier for the item and is the one field the officer must fill, so the
 * app suggests one it can defend: `PREFIX-DECK-NN`, where
 * * `PREFIX` is [com.deckwatch.core.model.EquipmentType.defaultTagPrefix] from the catalogue
 *   (`FE`, `LB`, `LR`, …),
 * * `DECK` is the deck's `shortCode` (§6.2) upper-cased — omitted entirely when the item is being
 *   added off-plan, giving `PREFIX-NN`,
 * * `NN` is the next free number for that prefix on the vessel, from
 *   [com.deckwatch.core.common.repository.EquipmentRepository.nextTagNumber], zero-padded to two
 *   digits and growing beyond two naturally (`FE-UD-100`).
 *
 * The prefix handed to `nextTagNumber` **includes the trailing hyphen** (`FE-UD-`), so numbering is
 * per prefix *and* per deck: the eighth extinguisher on the Upper Deck is `FE-UD-08` even when
 * `FE-A-12` already exists.
 */
internal object TagSuggestion {

    /** A tag format resolved for one type on one deck: what comes before the number, and its width. */
    data class Pattern(val stem: String, val width: Int) {
        fun format(number: Int): String = stem + number.coerceAtLeast(1).toString().padStart(width, '0')
    }

    /**
     * The officer's own numbering format from Settings — §18 — for one prefix and deck.
     *
     * `{PREFIX}`, `{DECK}` and a closing `{N}`…`{NNNN}` are understood, with anything else kept as
     * typed. The number has to come last, because the next free one is found by reading the digits at
     * the end of the tags already aboard; a format that ends in something else falls back to the
     * standard one rather than numbering every item 01. Off-plan items drop `{DECK}` together with the
     * separator that followed it.
     */
    fun pattern(format: String, defaultTagPrefix: String, deckShortCode: String?): Pattern {
        val number = NUMBER_TOKEN.find(format)
            ?: return Pattern(prefix(defaultTagPrefix, deckShortCode), PAD_WIDTH)
        val deck = deckShortCode?.trim()?.uppercase().orEmpty()
        val withDeck = if (deck.isEmpty()) {
            format.replace(DECK_AND_SEPARATOR, "")
        } else {
            format.replace("{DECK}", deck)
        }
        val stem = withDeck
            .replace("{PREFIX}", defaultTagPrefix.trim().ifEmpty { "EQ" })
            .removeSuffix(number.value)
        return Pattern(stem, width = number.value.length - BRACES)
    }

    /** `{N}` to `{NNNN}` at the very end of a format. */
    private val NUMBER_TOKEN = Regex("""\{N{1,4}\}$""")
    private val DECK_AND_SEPARATOR = Regex("""\{DECK\}[-_/. ]?""")
    private const val BRACES = 2

    /** Minimum width of the numeric suffix. */
    private const val PAD_WIDTH = 2

    /** The tag prefix, including its trailing separator — the string to number against. */
    fun prefix(defaultTagPrefix: String, deckShortCode: String?): String {
        val base = defaultTagPrefix.trim().ifEmpty { "EQ" }
        val deck = deckShortCode?.trim()?.uppercase().orEmpty()
        return if (deck.isEmpty()) "$base-" else "$base-$deck-"
    }

    /** `FE-UD-` + 8 -> `FE-UD-08`. */
    fun format(prefix: String, number: Int): String =
        prefix + number.coerceAtLeast(1).toString().padStart(PAD_WIDTH, '0')

    /** The whole suggestion in one call. */
    fun suggest(defaultTagPrefix: String, deckShortCode: String?, nextNumber: Int): String =
        format(prefix(defaultTagPrefix, deckShortCode), nextNumber)

    /**
     * The tag [by] places after [tag], for duplicate ×N — §7.5.
     *
     * The trailing digit group is incremented and its width preserved (`FE-UD-08` + 2 ->
     * `FE-UD-10`), widening only when it must (`FE-UD-99` + 1 -> `FE-UD-100`). A tag with no
     * trailing digits gets a `-n` suffix (`LB PORT` + 1 -> `LB PORT-2`) rather than being mangled:
     * ships name equipment in ways no numbering scheme predicts.
     */
    fun increment(tag: String, by: Int): String {
        if (by <= 0) return tag
        val digits = tag.takeLastWhile { it.isDigit() }
        if (digits.isEmpty()) return "$tag-${by + 1}"
        val stem = tag.dropLast(digits.length)
        val next = (digits.toLongOrNull() ?: return "$tag-${by + 1}") + by
        return stem + next.toString().padStart(digits.length, '0')
    }
}
