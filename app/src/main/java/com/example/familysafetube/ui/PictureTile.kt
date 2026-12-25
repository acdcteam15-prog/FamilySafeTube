package com.example.familysafetube.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** What one big tile shows (home screen and the game menus). */
class TileSpec(val emoji: String, val title: String, val brush: Brush, val subtitle: String? = null, val onClick: () -> Unit)

/** Big colourful tiles, [columns] per row, all in a row equally high. */
@Composable
fun TileGrid(tiles: List<TileSpec>, columns: Int, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        for (row in tiles.chunked(columns.coerceAtLeast(1))) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (tile in row) PictureTile(tile, Modifier.weight(1f).fillMaxHeight())
                // a last row that is not full keeps its tiles as wide as the others, unless it is a single one
                if (row.size > 1) repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A scrolling page of tiles: two per row on a phone, more on a tablet. */
@Composable
fun GameMenu(tiles: List<TileSpec>) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = tileColumns(maxWidth.value)
        TileGrid(tiles, columns, Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp))
    }
}

/** Tiles per row for a width in dp. */
fun tileColumns(widthDp: Float): Int = when { widthDp >= 840f -> 4; widthDp >= 560f -> 3; else -> 2 }

@Composable
private fun PictureTile(tile: TileSpec, modifier: Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // a soft "squash" under the finger
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tile"
    )
    Column(
        modifier
            .heightIn(min = 148.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(28.dp))
            .background(tile.brush)
            .clickable(interactionSource = source, indication = LocalIndication.current, role = Role.Button, onClick = tile.onClick)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(tile.emoji, fontSize = 54.sp, modifier = Modifier.clearAndSetSemantics { })      // decorative
        Text(
            tile.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        if (tile.subtitle != null) {
            Text(
                tile.subtitle, color = Color(0xE6FFFFFF), fontSize = 12.sp,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
    }
}
