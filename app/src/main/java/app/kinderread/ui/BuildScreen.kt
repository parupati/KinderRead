package app.kinderread.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.data.CardKind
import app.kinderread.game.BuildRun
import app.kinderread.game.Tile
import app.kinderread.speech.Highlight
import app.kinderread.ui.theme.ReaderColors

private val Plank = Color(0xFF8D6E63)
private val Gap = Color(0xFFB3E5FC)

/** Fix-it mission: spell each word with letter tiles to lay a plank and repair the way. */
@Composable
fun BuildScreen(viewModel: ReaderViewModel) {
    val run by viewModel.buildRun.collectAsStateWithLifecycle()
    val cheering by viewModel.cheering.collectAsStateWithLifecycle()
    val speech by viewModel.speech.collectAsStateWithLifecycle()
    val r = run ?: return
    val round = r.current ?: return
    // Build the sentence (G-9) uses the same game with whole words as tiles.
    val sentence = round.word.kind == CardKind.SENTENCE
    val piece = if (sentence) "word" else "letter"

    MissionScaffold(viewModel::goBack, r.mission.title) {
        RepairTrack(r)
        Column(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Text(
                round.word.picture,
                fontSize = 96.sp,
                modifier = Modifier.clickable { viewModel.sayWhole(round.word) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = { viewModel.sayWhole(round.word) }) {
                    Text("🔊 Hear it", fontSize = 18.sp)
                }
                FilledTonalButton(onClick = { viewModel.soundOut(round.word) }) {
                    Text("🐢 Sound it out", fontSize = 18.sp)
                }
            }
            Slots(r, cheering, speech.highlight, sentence)
            Text(
                when {
                    cheering -> "You built it!"
                    r.showHint -> "Psst! Tap the glowing $piece ✨"
                    else -> "Tap the ${piece}s in order!"
                },
                fontSize = 20.sp,
                color = if (cheering) Good else ReaderColors.Word,
                fontWeight = if (cheering || r.showHint) FontWeight.Bold else FontWeight.Normal,
            )
            TileTray(r, cheering, sentence, viewModel::tapTile)
        }
    }
}

/** Planks across the gap: one is laid for every word built. */
@Composable
private fun RepairTrack(run: BuildRun) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFF3E0), RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("${run.mission.pupEmoji}${run.mission.vehicle}", fontSize = 30.sp, modifier = Modifier.graphicsLayer { scaleX = -1f })
        val laid = (run.progress * run.rounds.size).toInt()
        run.rounds.indices.forEach { i ->
            val down = i < laid
            val drop by animateFloatAsState(if (down) 1f else 0f, spring(Spring.DampingRatioMediumBouncy), label = "plank")
            Box(
                Modifier
                    .weight(1f)
                    .height(26.dp)
                    .background(if (down) Plank else Gap, RoundedCornerShape(6.dp))
                    .scale(0.6f + 0.4f * drop),
            )
        }
        Text("${run.mission.victim}${run.mission.goal}", fontSize = 30.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Slots(run: BuildRun, cheering: Boolean, highlight: Highlight, sentence: Boolean) {
    val round = run.current ?: return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        round.slots.forEachIndexed { i, letters ->
            val filled = i < run.filled
            val isNext = i == run.filled && !cheering
            val lit = highlight == Highlight.PartAt(i) || (cheering && highlight == Highlight.Whole)
            Box(
                Modifier
                    .then(
                        if (sentence) Modifier.widthIn(min = 64.dp).height(64.dp).padding(horizontal = 2.dp)
                        else Modifier.size(width = if (letters.length > 1) 92.dp else 68.dp, height = 84.dp),
                    )
                    .background(
                        when {
                            lit -> ReaderColors.Glow
                            filled -> ReaderColors.Card
                            else -> Color(0xFFEDE7F6)
                        },
                        RoundedCornerShape(16.dp),
                    )
                    .border(
                        width = if (isNext) 4.dp else 2.dp,
                        color = if (isNext) ReaderColors.Primary else Color(0xFFBDBDBD),
                        shape = RoundedCornerShape(16.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (filled) {
                    Text(
                        letters,
                        fontSize = if (sentence) 30.sp else 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = pieceColour(letters, sentence),
                        modifier = if (sentence) Modifier.padding(horizontal = 10.dp) else Modifier,
                    )
                } else if (sentence) {
                    // An empty slot keeps a word's width so the sentence doesn't jump as it fills.
                    Text(letters, fontSize = 30.sp, modifier = Modifier.padding(horizontal = 10.dp).alpha(0f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TileTray(run: BuildRun, cheering: Boolean, sentence: Boolean, onTap: (Tile) -> Unit) {
    val round = run.current ?: return
    val shake = remember { Animatable(0f) }
    LaunchedEffect(run.mistakes) {
        if (run.wrongTaps.isNotEmpty()) {
            for (x in listOf(-18f, 18f, -12f, 12f, -6f, 0f)) shake.animateTo(x, tween(45))
        }
    }
    val glow = bounce()
    FlowRow(
        Modifier.fillMaxWidth().graphicsLayer { translationX = shake.value },
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        round.tiles.forEach { tile ->
            val used = tile.id in run.used
            val wrong = tile.id in run.wrongTaps
            // After four wrong taps on a word, the right tile glows and bounces as a hint.
            val hinted = !cheering && tile.id == run.hintTile?.id
            Card(
                onClick = { onTap(tile) },
                enabled = !used && !cheering,
                modifier = Modifier
                    .widthIn(min = 72.dp)
                    .height(80.dp)
                    // A placed tile leaves an empty space so the others don't jump around.
                    .alpha(if (used) 0f else if (wrong) 0.35f else 1f)
                    .then(
                        if (hinted) {
                            Modifier.scale(glow * 1.08f).border(5.dp, ReaderColors.Primary, RoundedCornerShape(18.dp))
                        } else {
                            Modifier
                        },
                    ),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (hinted) ReaderColors.Glow else Color(0xFFFFE0B2),
                    disabledContainerColor = Color(0xFFFFE0B2),
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
                Box(Modifier.padding(horizontal = 14.dp).height(80.dp), contentAlignment = Alignment.Center) {
                    Text(
                        tile.letters,
                        fontSize = if (sentence) 34.sp else 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = pieceColour(tile.letters, sentence),
                    )
                }
            }
        }
    }
}

/** Letters are red vowels and blue consonants; whole words are plain ink. */
private fun pieceColour(text: String, sentence: Boolean): Color = when {
    sentence -> ReaderColors.Word
    BuildRun.isVowel(text) -> ReaderColors.Vowel
    else -> ReaderColors.Consonant
}
