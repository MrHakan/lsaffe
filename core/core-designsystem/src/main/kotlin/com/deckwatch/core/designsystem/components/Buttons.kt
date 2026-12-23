package com.deckwatch.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.designsystem.theme.accentColors
import com.deckwatch.core.designsystem.theme.isBridgeTheme

private val ButtonShape = RoundedCornerShape(Dimens.ButtonCorner)
private val ButtonIconSize = 20.dp

/**
 * The one primary action of a screen — DESIGN_OVERHAUL rule 1. Magenta, 56dp, square-shouldered.
 *
 * The height is the component's own, so a call site cannot forget the glove-sized target.
 */
@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = Dimens.TouchTargetPrimary),
        enabled = enabled,
        shape = ButtonShape,
        border = accentBorder(enabled),
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColors().container,
            contentColor = accentColors().content,
            // Material's disabled ink is 38 % of onSurface, which disappears outdoors. A form that
            // cannot be saved yet still has to say what the button would do.
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        ButtonIcon(icon)
        content()
    }
}

/** Every other button: an outline in ink, never magenta, so it does not compete with the primary. */
@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = Dimens.TouchTargetPrimary),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = scheme.surface,
            contentColor = scheme.onSurface,
            disabledContentColor = scheme.onSurfaceVariant,
        ),
        border = BorderStroke(Dimens.Hairline, if (enabled) scheme.outline else scheme.outlineVariant),
        contentPadding = contentPadding,
    ) {
        ButtonIcon(icon)
        content()
    }
}

/** The primary action of a list screen, floating where the thumb is. */
@Composable
fun PrimaryFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        text = { Text(text, style = MaterialTheme.typography.labelLarge) },
        modifier = modifier.heightIn(min = Dimens.TouchTargetPrimary),
        shape = RoundedCornerShape(Dimens.CardCorner),
        containerColor = accentColors().container,
        contentColor = accentColors().content,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = FabElevation),
    )
}

/** On Bridge the fill is too dark to find on its own, so the edge carries the shape. */
@Composable
private fun accentBorder(enabled: Boolean): BorderStroke? =
    if (enabled && isBridgeTheme()) BorderStroke(Dimens.Hairline, MaterialTheme.colorScheme.outline) else null

@Composable
private fun ButtonIcon(icon: ImageVector?) {
    if (icon == null) return
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier
            .padding(end = Dimens.SpacingS)
            .size(ButtonIconSize),
    )
}

private val FabElevation = 3.dp
