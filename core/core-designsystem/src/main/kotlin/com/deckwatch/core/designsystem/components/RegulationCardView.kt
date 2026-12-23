package com.deckwatch.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.sectionTextStyle
import com.deckwatch.core.designsystem.theme.tagTextStyle
import com.deckwatch.core.model.RegulationCard
import com.deckwatch.core.model.VerificationStatus

/**
 * The fixed-shape regulatory note card — §8.2. The WHAT / HOW OFTEN /
 * BY WHOM / EVIDENCE quadrant is mandatory on every card.
 *
 * Pure presentation: data in, events out. Shared by the Notes tab and the
 * equipment sheet's "Applicable requirements" dialog (§8.4).
 */
@Composable
fun RegulationCardView(
    card: RegulationCard,
    modifier: Modifier = Modifier,
    labels: RegulationCardLabels = RegulationCardLabels(),
    appliesToNames: List<String> = emptyList(),
    trailingHeaderContent: @Composable () -> Unit = {},
    footerContent: @Composable () -> Unit = {},
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.CardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(Dimens.Hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(Dimens.SpacingL)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CitationBadge(citation = card.citation)
                trailingHeaderContent()
            }
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = Dimens.SpacingS),
            )

            if (card.verificationStatus != VerificationStatus.VERIFIED) {
                VerificationStrip(
                    text = labels.verifyStrip,
                    modifier = Modifier.padding(top = Dimens.SpacingS),
                )
            }

            IntervalPanel(
                howOftenLabel = labels.howOften,
                howOften = card.howOften,
                byWhomLabel = labels.byWhom,
                byWhom = card.byWhom,
                modifier = Modifier.padding(top = Dimens.SpacingM),
            )
            LabelledText(label = labels.what, value = card.what)
            LabelledText(label = labels.evidence, value = card.evidence)

            if (card.detailBullets.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.SpacingM))
                card.detailBullets.forEach { bullet ->
                    Row(modifier = Modifier.padding(vertical = Dimens.SpacingXs)) {
                        Text(text = "•  ", style = MaterialTheme.typography.bodyMedium)
                        Text(text = bullet, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (card.flagNotes.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.SpacingM))
                // Collapsible: three flag notes are three paragraphs, and only one flag is the
                // vessel's. The header row is the toggle, so the section folds away on a card an
                // officer is reading for the SOLAS text rather than the flag overlay.
                var flagNotesExpanded by rememberSaveable(card.refKey) { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.TouchTargetMin)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = labels.flagNotes,
                            onClick = { flagNotesExpanded = !flagNotesExpanded },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = labels.flagNotes,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = card.flagNotes.keys.joinToString(" · "),
                        style = tagTextStyle(),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Icon(
                        imageVector = if (flagNotesExpanded) {
                            Icons.Filled.KeyboardArrowUp
                        } else {
                            Icons.Filled.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (flagNotesExpanded) {
                    card.flagNotes.forEach { (flag, note) ->
                        Row(modifier = Modifier.padding(top = Dimens.SpacingXs)) {
                            Text(
                                text = flag,
                                style = tagTextStyle(),
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                text = "  $note",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            // Outside the flag block: the capture note belongs to every card, and nested in there it
            // only ever showed on the ones that happen to carry a flag overlay.
            if (card.revisionNote.isNotEmpty()) {
                Text(
                    text = "${labels.revisionPrefix}: ${card.revisionNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Dimens.SpacingS),
                )
            }

            if (appliesToNames.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.SpacingM))
                Text(
                    text = "${labels.appliesTo}: ${appliesToNames.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            footerContent()
        }
    }
}

@Composable
private fun CitationBadge(citation: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.ChipCorner),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = citation,
            style = tagTextStyle(),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = Dimens.SpacingS, vertical = Dimens.SpacingXs),
        )
    }
}

@Composable
private fun VerificationStrip(text: String, modifier: Modifier = Modifier) {
    // Buff under dark ink. This strip is the one that tells an officer not to rely on the card, and
    // it used to be amber on pale amber — about 2:1, the least readable words on the screen.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.ChipCorner))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = Dimens.SpacingM, vertical = Dimens.SpacingS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingS),
    ) {
        Icon(
            imageVector = Icons.Filled.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

/**
 * *How often* and *by whom*, side by side and set large. They are what the card is opened for — the
 * other half of the quadrant is read once and remembered — so they are the two things legible at
 * arm's length.
 *
 * No colour coding by cadence: weekly used to be green and annual amber, which are the Good and
 * Monitor grades, so a card about a weekly check looked like a card reporting a good one.
 */
@Composable
private fun IntervalPanel(
    howOftenLabel: String,
    howOften: String,
    byWhomLabel: String,
    byWhom: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.ChipCorner))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(Dimens.SpacingM),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingL),
    ) {
        IntervalCell(label = howOftenLabel, value = howOften, modifier = Modifier.weight(1f))
        IntervalCell(label = byWhomLabel, value = byWhom, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun IntervalCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            // Large for "Weekly"; a sentence set that size is a wall.
            style = if (value.length <= SHORT_ANSWER) sectionTextStyle() else MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

private const val SHORT_ANSWER = 28

@Composable
private fun LabelledText(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(top = Dimens.SpacingM)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
