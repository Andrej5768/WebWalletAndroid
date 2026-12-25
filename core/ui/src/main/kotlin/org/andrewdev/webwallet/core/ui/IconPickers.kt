package org.andrewdev.webwallet.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.andrewdev.webwallet.core.designsystem.icons.CategoryIcons
import org.andrewdev.webwallet.core.designsystem.theme.PaletteColor
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme

/** What is drawn of a colour; the touch target around it is [TARGET]. */
private val SWATCH = 36.dp
private val TARGET = 48.dp

/**
 * The icons a category or a goal may have; tapping the chosen one again takes it off. Each is a radio button named
 * by its glyph, so the choice is announced and not only framed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconGrid(selected: String?, color: String?, id: Long, onPick: (String?) -> Unit) {
    val dark = WwTheme.isDark
    val palette = PaletteColor.of(color, id)
    FlowRow(modifier = Modifier.selectableGroup()) {
        CategoryIcons.byName.forEach { (name, icon) ->
            val chosen = name == selected
            val description = name.replace('-', ' ').replace('_', ' ')
            Box(
                modifier = Modifier
                    .size(TARGET)
                    .clip(MaterialTheme.shapes.medium)
                    .selectable(selected = chosen, role = Role.RadioButton) { onPick(if (chosen) null else name) }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                IconTile(
                    icon,
                    tint = palette.color(dark),
                    container = palette.container(dark),
                    modifier = if (chosen) {
                        Modifier.border(2.dp, palette.color(dark), MaterialTheme.shapes.medium)
                    } else {
                        Modifier
                    },
                )
            }
        }
    }
}

/** The colours of the palette; tapping the chosen one again returns to the colour picked by the id. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorRow(selected: String?, onPick: (String?) -> Unit) {
    val dark = WwTheme.isDark
    val outline = MaterialTheme.colorScheme.onSurface
    FlowRow(modifier = Modifier.selectableGroup()) {
        PaletteColor.entries.forEach { palette ->
            val chosen = palette.key == selected
            val description = stringResource(palette.label)
            Box(
                modifier = Modifier
                    .size(TARGET)
                    .clip(CircleShape)
                    .selectable(selected = chosen, role = Role.RadioButton) {
                        onPick(if (chosen) null else palette.key)
                    }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(SWATCH)
                        .then(if (chosen) Modifier.border(3.dp, outline, CircleShape) else Modifier)
                        .padding(if (chosen) 4.dp else 0.dp)
                        .clip(CircleShape)
                        .background(palette.color(dark)),
                )
            }
        }
    }
}

/** The name of a palette colour for a screen reader. */
@get:StringRes
val PaletteColor.label: Int
    get() = when (this) {
        PaletteColor.BLUE -> R.string.core_ui_color_blue
        PaletteColor.GREEN -> R.string.core_ui_color_green
        PaletteColor.ORANGE -> R.string.core_ui_color_orange
        PaletteColor.VIOLET -> R.string.core_ui_color_violet
        PaletteColor.TEAL -> R.string.core_ui_color_teal
        PaletteColor.PINK -> R.string.core_ui_color_pink
        PaletteColor.AMBER -> R.string.core_ui_color_amber
        PaletteColor.SLATE -> R.string.core_ui_color_slate
        PaletteColor.RED -> R.string.core_ui_color_red
        PaletteColor.INDIGO -> R.string.core_ui_color_indigo
        PaletteColor.CYAN -> R.string.core_ui_color_cyan
        PaletteColor.LIME -> R.string.core_ui_color_lime
    }
