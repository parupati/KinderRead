package app.kinderread.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.BonusKind
import app.kinderread.game.BonusLevel
import app.kinderread.game.CatchRun
import app.kinderread.game.NumberRound
import app.kinderread.data.Phonics
import app.kinderread.game.PopRun
import app.kinderread.ui.theme.ReaderColors
import kotlin.math.roundToInt
import kotlin.random.Random

/** A gift-box level: one of the bonus games. */
@Composable
fun BonusScreen(level: BonusLevel, viewModel: ReaderViewModel) {
    MissionScaffold(viewModel::goBack, "🎁 Bonus round!") {
        when (level.kind) {
            BonusKind.BALLOONS -> PopBonus(viewModel)
            BonusKind.COUNT, BonusKind.ADD -> NumberBonus(viewModel)
            BonusKind.CATCH -> CatchBonus(viewModel)
        }
    }
}

@Composable
private fun PopBonus(viewModel: ReaderViewModel) {
    val run by viewModel.popRun.collectAsStateWithLifecycle()
    val popped = run?.popped ?: 0
    Box(Modifier.fillMaxSize()) {
        Text(
            "🎈 $popped of ${PopRun.NEEDED}",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = ReaderColors.Word,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
        )
        // Exactly enough balloons to finish; popped ones don't come back (SND-4).
        BalloonParty(count = PopRun.NEEDED, onPop = viewModel::popBonusBalloon)
    }
}

@Composable
private fun NumberBonus(viewModel: ReaderViewModel) {
    val run by viewModel.numberRun.collectAsStateWithLifecycle()
    val cheering by viewModel.cheering.collectAsStateWithLifecycle()
    val r = run ?: return
    val round = r.current ?: return
    Column(
        Modifier.fillMaxSize().padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text("${r.roundIndex + 1} of ${r.rounds.size}", fontSize = 16.sp, color = ReaderColors.Word)
        Things(round)
        FilledTonalButton(onClick = { viewModel.askNumber() }) {
            Text(if (round.adding) "🔊 ${round.a} + ${round.b} = ?" else "🔊 How many?", fontSize = 24.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            round.choices.forEach { n ->
                val wrong = n in r.wrongPicks
                val right = cheering && n == round.answer
                Card(
                    onClick = { viewModel.pickNumber(n) },
                    enabled = !wrong && !cheering,
                    modifier = Modifier.weight(1f).aspectRatio(1f).alpha(if (wrong) 0.3f else 1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (right) Good else ReaderColors.Card,
                        disabledContainerColor = if (right) Good else ReaderColors.Card,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("$n", fontSize = 52.sp, fontWeight = FontWeight.Bold, color = if (right) Color.White else ReaderColors.Word)
                    }
                }
            }
        }
    }
}

/** The things to count, in groups: for adding, two groups with a plus between them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Things(round: NumberRound) {
    @Composable
    fun Group(count: Int, tint: Color) {
        FlowRow(
            Modifier.background(tint, RoundedCornerShape(20.dp)).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            maxItemsInEachRow = 5,
        ) { repeat(count) { Text(round.emoji, fontSize = 34.sp) } }
    }
    if (round.adding) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Group(round.a, Color(0xFFFFF3E0))
            Text("+", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
            Group(round.b, Color(0xFFE3F2FD))
        }
    } else {
        Group(round.a, Color(0xFFFFF3E0))
    }
}

@Composable
private fun CatchBonus(viewModel: ReaderViewModel) {
    val run by viewModel.catchRun.collectAsStateWithLifecycle()
    val r = run ?: return
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = viewModel::hearCatchTarget) {
                Text("🔊 Catch", fontSize = 22.sp)
                Text(
                    " ${r.target}",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (Phonics.isVowel(r.target)) ReaderColors.Vowel else ReaderColors.Consonant,
                )
            }
            Text(
                "  🧺 " + "●".repeat(r.caught) + "○".repeat(CatchRun.NEEDED - r.caught),
                fontSize = 24.sp,
                color = ReaderColors.Word,
            )
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).background(Color(0xFFE3F2FD), RoundedCornerShape(24.dp)),
        ) {
            val w = constraints.maxWidth
            val h = constraints.maxHeight
            repeat(LANES) { lane -> FallingLetter(lane, w, h, r, viewModel::catchLetter) }
        }
    }
}

private const val LANES = 4

@Composable
private fun FallingLetter(lane: Int, widthPx: Int, heightPx: Int, run: CatchRun, onTap: (String) -> Unit) {
    val random = remember { Random(lane * 31 + 7) }
    var drop by remember { mutableIntStateOf(0) }
    var tapped by remember { mutableStateOf(false) }
    val letter = remember(drop) { run.nextLetter(random) }
    val fallMs = remember(drop) { 4200 + random.nextInt(2400) }
    val y = remember { Animatable(-0.2f) }
    val sizePx = with(LocalDensity.current) { 76.dp.toPx() }
    LaunchedEffect(drop) {
        tapped = false
        y.snapTo(-0.2f)
        if (drop == 0) kotlinx.coroutines.delay(lane * 900L)
        y.animateTo(1.05f, tween(fallMs, easing = LinearEasing))
        drop++
    }
    LaunchedEffect(tapped) {
        if (tapped) {
            y.stop()
            kotlinx.coroutines.delay(350)
            drop++
        }
    }
    val laneWidth = widthPx / LANES
    val right = letter == run.target
    Box(
        Modifier
            .offset {
                IntOffset(
                    x = (lane * laneWidth + (laneWidth - sizePx) / 2).roundToInt(),
                    y = (y.value * (heightPx - sizePx)).roundToInt(),
                )
            }
            .size(76.dp)
            .background(
                when {
                    tapped && right -> Good
                    tapped -> Color(0xFFBDBDBD)
                    else -> Color.White
                },
                CircleShape,
            )
            .semantics { contentDescription = "Letter $letter" }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !tapped) {
                tapped = true
                onTap(letter)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (tapped && right) "✔" else letter,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                tapped && right -> Color.White
                Phonics.isVowel(letter) -> ReaderColors.Vowel
                else -> ReaderColors.Consonant
            },
        )
    }
}
