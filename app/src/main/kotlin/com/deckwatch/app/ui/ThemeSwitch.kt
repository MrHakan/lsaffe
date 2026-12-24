package com.deckwatch.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.deckwatch.app.R
import com.deckwatch.core.designsystem.theme.Dimens
import com.deckwatch.core.model.ThemeMode

/**
 * Day, Night or Bridge, one tap from the page the app opens on — §14.
 *
 * It was only ever in Settings, four taps down, and the moment it is needed is the moment an officer
 * steps onto a dark bridge holding a white phone.
 */
@Composable
fun ThemeSwitch(mode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(Dimens.TouchTargetMin)) {
            Icon(imageVector = mode.icon, contentDescription = stringResource(R.string.theme_switch))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ThemeMode.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.labelRes)) },
                    leadingIcon = { Icon(option.icon, contentDescription = null) },
                    trailingIcon = {
                        if (option == mode) {
                            Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.theme_current))
                        }
                    },
                    onClick = {
                        open = false
                        onChange(option)
                    },
                    modifier = Modifier.heightIn(min = Dimens.TouchTargetPrimary),
                )
            }
        }
    }
}

private val ThemeMode.icon: ImageVector
    get() = when (this) {
        ThemeMode.DAY -> Icons.Filled.LightMode
        ThemeMode.NIGHT -> Icons.Filled.DarkMode
        ThemeMode.BRIDGE -> Icons.Filled.RemoveRedEye
    }

@get:StringRes
private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.DAY -> R.string.theme_day
        ThemeMode.NIGHT -> R.string.theme_night
        ThemeMode.BRIDGE -> R.string.theme_bridge
    }
