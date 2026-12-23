package com.deckwatch.feature.deckview.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.deckwatch.core.designsystem.components.PrimaryButton
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.feature.deckview.R

/**
 * Compass and the primary action occupy separate measured rows, outside the plan viewport.
 *
 * @param onAdd null while no deck is chosen. Equipment has to land on a deck, so instead of hiding the
 *   whole bar — which is what used to happen, leaving a new officer with a picture and no way in — the
 *   row says what to tap.
 */
@Composable
internal fun DeckBottomControls(
    yawDeg: () -> Float,
    onTurn: (Float) -> Unit,
    onLevel: () -> Unit,
    onAdd: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(Dimens.SpacingS)) {
        DeckCompass(yawDeg = yawDeg, onTurn = onTurn, onLevel = onLevel)
        if (onAdd == null) {
            Text(
                text = stringResource(R.string.deckview_pick_deck),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.TouchTargetPrimary)
                    .wrapContentHeight()
                    .padding(horizontal = Dimens.SpacingM),
            )
        } else {
            PrimaryButton(
                onClick = onAdd,
                icon = Icons.Filled.Add,
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.SpacingS),
            ) {
                Text(stringResource(R.string.deckview_add_equipment))
            }
        }
    }
}
