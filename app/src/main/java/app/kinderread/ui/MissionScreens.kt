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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.Screen
import app.kinderread.data.ReadingCard
import app.kinderread.game.BalloonRun
import app.kinderread.game.BonusLevel
import app.kinderread.game.ChallengeLevel
import app.kinderread.game.Pup
import app.kinderread.game.TownMap
import app.kinderread.game.Level
import app.kinderread.game.Mission
import app.kinderread.game.MissionRun
import app.kinderread.ui.theme.ReaderColors

internal val Good = Color(0xFF43A047)

@Composable
internal fun MissionScaffold(
    onHome: () -> Unit,
    title: String,
    backIcon: String = "⬅️",
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(ReaderColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = onHome,
                modifier = Modifier.semantics { contentDescription = "Back" },
            ) { Text(backIcon, fontSize = 28.sp) }
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
        }
        content()
    }
}

@Composable
fun BriefingScreen(level: ChallengeLevel, mission: Mission, onStart: () -> Unit, onHearAgain: () -> Unit, onHome: () -> Unit) {
    MissionScaffold(onHome, level.place.name, backIcon = "🗺️") {
        Column(
            Modifier.fillMaxSize().padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                BuildingArt(level.place.building, level.place.name, Modifier.size(176.dp, 144.dp))
                Text(mission.victim, fontSize = 52.sp, modifier = Modifier.offset(x = 12.dp, y = (-18).dp).scale(bounce()))
            }
            Text(
                mission.story,
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
                color = ReaderColors.Word,
                modifier = Modifier.clickable(onClick = onHearAgain).semantics { contentDescription = "Hear the story again" },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                PupFace(mission.crew, 72.dp)
                Text("${mission.vehicle}  ${mission.pup} is ready!", fontSize = 24.sp)
            }
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().height(76.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Sun, contentColor = MapInk),
            ) { Text("🐾  Go, go, go!", fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun PlayingScreen(viewModel: ReaderViewModel) {
    val run by viewModel.run.collectAsStateWithLifecycle()
    val cheering by viewModel.cheering.collectAsStateWithLifecycle()
    val r = run ?: return
    val round = r.current ?: return

    MissionScaffold(viewModel::goBack, r.mission.title) {
        RescueTrack(r, cheering)
        Text(
            "Word ${r.roundIndex + 1} of ${r.rounds.size}",
            fontSize = 16.sp,
            color = ReaderColors.Word,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
        )
        Column(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Text(
                round.word.text,
                fontSize = 72.sp,
                fontWeight = FontWeight.Bold,
                color = if (cheering) Good else ReaderColors.Word,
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
            Text("Tap the picture!", fontSize = 20.sp, color = ReaderColors.Word)
            ChoiceRow(r, cheering, viewModel::pick)
        }
    }
}

/** The rescue vehicle drives along the road towards the animal as each word is read. */
@Composable
private fun RescueTrack(run: MissionRun, cheering: Boolean) {
    // While cheering, drive ahead to where the next word will start, so the move feels like the reward.
    val target = if (cheering) (run.roundIndex + 1).toFloat() / run.rounds.size else run.progress
    val progress by animateFloatAsState(target, tween(durationMillis = 900), label = "drive")

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(84.dp)
            .background(Color(0xFFB3E5FC), RoundedCornerShape(20.dp)),
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(18.dp)
                .background(Color(0xFF9E9E9E), RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)),
        )
        Text(
            "${run.mission.victim}${run.mission.goal}",
            fontSize = 34.sp,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp),
        )
        val travel = maxWidth - 150.dp
        Text(
            "${run.mission.pupEmoji}${run.mission.vehicle}",
            fontSize = 34.sp,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = travel * progress)
                // Emoji vehicles face left; flip so they drive towards the goal.
                .graphicsLayer { scaleX = -1f },
        )
    }
}

@Composable
private fun ChoiceRow(run: MissionRun, cheering: Boolean, onPick: (ReadingCard) -> Unit) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(run.mistakes) {
        if (run.wrongPicks.isNotEmpty()) {
            for (x in listOf(-18f, 18f, -12f, 12f, -6f, 0f)) shake.animateTo(x, tween(45))
        }
    }
    Row(
        Modifier.fillMaxWidth().graphicsLayer { translationX = shake.value },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        run.current?.choices?.forEach { choice ->
            val wrong = choice.text in run.wrongPicks
            val right = cheering && run.isCorrect(choice)
            val pop by animateFloatAsState(
                if (right) 1.15f else 1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "pop",
            )
            Card(
                onClick = { onPick(choice) },
                enabled = !wrong && !cheering,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .scale(pop)
                    .alpha(if (wrong) 0.3f else 1f)
                    .then(if (right) Modifier.border(4.dp, Good, RoundedCornerShape(24.dp)) else Modifier),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = ReaderColors.Card,
                    disabledContainerColor = ReaderColors.Card,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(choice.picture, fontSize = 56.sp)
                }
            }
        }
    }
}

@Composable
fun LevelCompleteScreen(
    screen: Screen.LevelComplete,
    pup: Pup,
    onPlayAgain: () -> Unit,
    onNext: (Level) -> Unit,
    onMap: () -> Unit,
    onPop: () -> Unit,
    onAllPopped: () -> Unit,
) {
    val level = screen.level
    val party = level is BonusLevel
    val appear = remember { Animatable(0.2f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Box(Modifier.fillMaxSize()) {
        MissionScaffold(onMap, level.place.name, backIcon = "🗺️") {
            Column(
                Modifier.fillMaxSize().padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Text("Hooray!", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = MapInk)
                Text(
                    if (party) "What a party!" else "You helped the ${level.place.friend.name}!",
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                    color = ReaderColors.Word,
                )
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.scale(appear.value)) {
                    PupFace(pup, 150.dp)
                    Text(if (party) "🎉" else level.place.friend.emoji, fontSize = 72.sp)
                }
                StarRow(screen.stars, size = 52)
                val next = screen.next
                if (next != null) {
                    NextCard(next, newHood = next.hood != level.hood)
                    Button(
                        onClick = { onNext(next) },
                        modifier = Modifier.fillMaxWidth().height(80.dp).scale(bounce()),
                        colors = ButtonDefaults.buttonColors(containerColor = Sun, contentColor = MapInk),
                    ) { Text("Next stop  ➜", fontSize = 26.sp, fontWeight = FontWeight.Bold) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigOutlineButton("🔁  Play again", Modifier.weight(1f), onPlayAgain)
                    BigOutlineButton("🗺️  Map", Modifier.weight(1f), onMap)
                }
            }
        }
        // Every finished place gets 10 balloons to pop; a party gets 20. Popped ones don't come back.
        BalloonParty(count = BalloonRun.forPlace(party).total, onPop = onPop, onAllPopped = onAllPopped)
    }
}

/** A peek at where the pup goes next. */
@Composable
private fun NextCard(next: Level, newHood: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(24.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BuildingArt(next.place.building, next.place.name, Modifier.size(66.dp, 54.dp))
        Text(
            when {
                newHood -> "Next: ${TownMap.hoods[next.hood].name} is open!"
                next is BonusLevel -> "Next: party time! 🎈"
                else -> "Next: the ${next.place.friend.name} at the ${next.place.name.lowercase()} needs help! ${next.place.friend.emoji}"
            },
            fontSize = 17.sp,
            color = ReaderColors.Word,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}
