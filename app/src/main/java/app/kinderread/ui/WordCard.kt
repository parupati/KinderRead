package app.kinderread.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kinderread.data.CardKind
import app.kinderread.data.Part
import app.kinderread.data.ReadingCard
import app.kinderread.speech.Highlight
import app.kinderread.ui.theme.ReaderColors

@Composable
fun WordCard(
    card: ReadingCard,
    highlight: Highlight,
    onPartTap: (Int) -> Unit,
    onPartFollow: (Int) -> Unit,
    onSayWhole: () -> Unit,
    onSoundOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = ReaderColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Text(
                text = card.picture,
                fontSize = 110.sp,
                modifier = Modifier.clickable(onClick = onSayWhole),
            )
            if (card.kind == CardKind.SENTENCE) {
                SwipeSentence(card, highlight, onPartTap, onPartFollow)
            } else {
                PartsRow(card, highlight, onPartTap)
            }
            ActionButtons(card.kind, onSayWhole, onSoundOut)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartsRow(card: ReadingCard, highlight: Highlight, onPartTap: (Int) -> Unit) {
    val fontSize = when (card.kind) {
        CardKind.SENTENCE -> 44.sp
        else -> if (card.text.length > 4) 72.sp else 88.sp
    }
    val wholeLit = highlight == Highlight.Whole
    FlowRow(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (wholeLit) ReaderColors.Glow else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(
            if (card.kind == CardKind.SENTENCE) 14.dp else 2.dp,
            Alignment.CenterHorizontally,
        ),
        verticalArrangement = Arrangement.Center,
    ) {
        card.parts.forEachIndexed { index, part ->
            PartTile(
                part = part,
                kind = card.kind,
                lit = highlight == Highlight.PartAt(index),
                fontSize = fontSize,
                onTap = { onPartTap(index) },
            )
        }
    }
}

/**
 * A sentence the child reads by sliding a finger along it: each word lights up and is
 * spoken as the finger reaches it. Touching a single word still says just that word.
 * The row keeps the whole gesture, so sliding over the words never flips the card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwipeSentence(
    card: ReadingCard,
    highlight: Highlight,
    onFirstWord: (Int) -> Unit,
    onNextWord: (Int) -> Unit,
) {
    val tiles = remember(card) { arrayOfNulls<LayoutCoordinates>(card.parts.size) }
    val row = remember(card) { arrayOfNulls<LayoutCoordinates>(1) }
    var fingerWord by remember(card) { mutableStateOf<Int?>(null) }
    val sayFirst by rememberUpdatedState(onFirstWord)
    val sayNext by rememberUpdatedState(onNextWord)
    // Words are 14dp apart; half of that around each word means the gap between two
    // words never drops the highlight, and a slightly high or low finger still counts.
    val reach = with(LocalDensity.current) { 7.dp.toPx() to 24.dp.toPx() }
    val wholeLit = highlight == Highlight.Whole

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FlowRow(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(if (wholeLit) ReaderColors.Glow else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                // Both of these sit at the same place in the chain, so finger positions
                // and word bounds are measured in the same coordinates.
                .onGloballyPositioned { row[0] = it }
                .pointerInput(card) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        var current: Int? = null
                        fun follow(position: Offset) {
                            val hit = wordAt(row[0], tiles, position, reach) ?: return
                            if (hit == current) return
                            if (current == null) sayFirst(hit) else sayNext(hit)
                            current = hit
                            fingerWord = hit
                        }
                        follow(down.position)
                        while (true) {
                            val change = awaitPointerEvent().changes
                                .firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                            follow(change.position)
                        }
                        fingerWord = null
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.Center,
        ) {
            card.parts.forEachIndexed { index, part ->
                val lit = fingerWord?.let { it == index } ?: (highlight == Highlight.PartAt(index))
                WordTile(
                    part = part,
                    lit = lit,
                    modifier = Modifier.onGloballyPositioned { tiles[index] = it },
                )
            }
        }
        Text(
            text = "👉  Slide your finger under the words",
            fontSize = 16.sp,
            color = ReaderColors.Word.copy(alpha = 0.55f),
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/** The word under [position], or null if the finger is not on (or right next to) any word. */
private fun wordAt(
    row: LayoutCoordinates?,
    tiles: Array<LayoutCoordinates?>,
    position: Offset,
    reach: Pair<Float, Float>,
): Int? {
    if (row == null || !row.isAttached) return null
    val (sideways, upDown) = reach
    var best: Int? = null
    var bestDistance = Float.MAX_VALUE
    tiles.forEachIndexed { index, tile ->
        if (tile == null || !tile.isAttached) return@forEachIndexed
        val box = row.localBoundingBoxOf(tile, clipBounds = false)
        val near = Rect(box.left - sideways, box.top - upDown, box.right + sideways, box.bottom + upDown)
        if (!near.contains(position)) return@forEachIndexed
        val distance = (box.center - position).getDistanceSquared()
        if (distance < bestDistance) {
            best = index
            bestDistance = distance
        }
    }
    return best
}

@Composable
private fun WordTile(part: Part, lit: Boolean, modifier: Modifier) {
    val bg by animateColorAsState(if (lit) ReaderColors.Glow else Color.Transparent, label = "wordBg")
    val scale by animateFloatAsState(if (lit) 1.18f else 1f, label = "wordScale")
    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = part.display, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
    }
}

@Composable
private fun PartTile(part: Part, kind: CardKind, lit: Boolean, fontSize: TextUnit, onTap: () -> Unit) {
    val bg by animateColorAsState(if (lit) ReaderColors.Glow else Color.Transparent, label = "partBg")
    val scale by animateFloatAsState(if (lit) 1.18f else 1f, label = "partScale")
    val color = when {
        kind == CardKind.SENTENCE -> ReaderColors.Word
        part.isVowel -> ReaderColors.Vowel
        else -> ReaderColors.Consonant
    }
    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onTap)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = part.display, fontSize = fontSize, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ActionButtons(kind: CardKind, onSayWhole: () -> Unit, onSoundOut: () -> Unit) {
    val sayLabel = if (kind == CardKind.SENTENCE) "🔊  Read it" else "🔊  Say it"
    val slowLabel = when (kind) {
        CardKind.PHONICS -> "🐢  Sound it out"
        CardKind.SIGHT_WORD -> "🔤  Spell it"
        CardKind.SENTENCE -> "🐢  Word by word"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigButton(sayLabel, ReaderColors.Primary, onSayWhole, Modifier.weight(1f))
            BigButton(slowLabel, ReaderColors.Secondary, onSoundOut, Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun BigButton(label: String, color: Color, onClick: () -> Unit, modifier: Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.height(64.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}
