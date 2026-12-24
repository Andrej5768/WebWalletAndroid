package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.andrewdev.webwallet.core.designsystem.icons.CategoryIcons
import org.andrewdev.webwallet.core.designsystem.theme.PaletteColor
import org.andrewdev.webwallet.core.designsystem.theme.Spacing

private val SWATCH = 36.dp

/** The icons a category or a goal may have; tapping the chosen one again takes it off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconGrid(selected: String?, color: String?, id: Long, onPick: (String?) -> Unit) {
    val dark = isSystemInDarkTheme()
    val palette = PaletteColor.of(color, id)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        CategoryIcons.byName.forEach { (name, icon) ->
            val chosen = name == selected
            Box(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .then(
                        if (chosen) {
                            Modifier.border(
                                2.dp,
                                palette.color(dark),
                                MaterialTheme.shapes.medium,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onPick(if (chosen) null else name) },
            ) {
                IconTile(icon, tint = palette.color(dark), container = palette.container(dark))
            }
        }
    }
}

/** The colours of the palette; tapping the chosen one again returns to the colour picked by the id. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorRow(selected: String?, onPick: (String?) -> Unit) {
    val dark = isSystemInDarkTheme()
    val outline = MaterialTheme.colorScheme.onSurface
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        PaletteColor.entries.forEach { palette ->
            val chosen = palette.key == selected
            Box(
                modifier = Modifier
                    .size(SWATCH)
                    .clip(CircleShape)
                    .then(if (chosen) Modifier.border(3.dp, outline, CircleShape) else Modifier)
                    .padding(if (chosen) 4.dp else 0.dp)
                    .clip(CircleShape)
                    .background(palette.color(dark))
                    .clickable { onPick(if (chosen) null else palette.key) },
            )
        }
    }
}
