package app.kinderread.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.Screen
import app.kinderread.game.Mission
import app.kinderread.game.MissionKind
import app.kinderread.game.Story
import app.kinderread.game.StoryProgress
import app.kinderread.ui.theme.ReaderColors

/** What kind of game a chapter is, in pictures and two words. */
internal fun MissionKind.label(): String = when (this) {
    MissionKind.TRACE -> "✏️ Trace letters"
    MissionKind.MATCH -> "📖 Read words"
    MissionKind.BUILD -> "🔤 Build words"
}

/** A gentle bounce for the thing to tap next. */
@Composable
internal fun bounce(): Float {
    val t = rememberInfiniteTransition(label = "bounce")
    val s by t.animateFloat(1f, 1.06f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "s")
    return s
}

/** One story: its chapters as a path, with the next one to play bouncing. */
@Composable
fun StoryScreen(story: Story, viewModel: ReaderViewModel) {
    val stars by viewModel.stars.collectAsStateWithLifecycle()
    val progress = StoryProgress(story, stars)
    val next = progress.nextChapter
    val scale = bounce()

    MissionScaffold(viewModel::goBack, "${story.emoji} ${story.title}", backIcon = "🏠") {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "🔊 ${story.intro}",
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                color = ReaderColors.Word,
                modifier = Modifier.clickable { viewModel.hearStoryIntro(story) }.padding(8.dp),
            )
            story.chapters.forEachIndexed { i, mission ->
                ChapterCard(
                    number = i + 1,
                    mission = mission,
                    stars = stars[mission.id] ?: 0,
                    unlocked = progress.isUnlocked(mission),
                    isNext = mission == next,
                    scale = if (mission == next) scale else 1f,
                    onClick = { viewModel.openChapter(story, mission) },
                )
                if (i < story.chapters.lastIndex) Text("⬇️", fontSize = 22.sp)
            }
            val play = next ?: story.chapters.first()
            Button(
                onClick = { viewModel.openChapter(story, play) },
                modifier = Modifier.fillMaxWidth().scale(if (next != null) scale else 1f),
                colors = ButtonDefaults.buttonColors(containerColor = ReaderColors.Primary),
                contentPadding = PaddingValues(20.dp),
            ) {
                Text(
                    if (next != null) "▶️  Play chapter ${story.chapters.indexOf(next) + 1}" else "🔁  Play the story again",
                    fontSize = 24.sp,
                )
            }
        }
    }
}

@Composable
private fun ChapterCard(
    number: Int,
    mission: Mission,
    stars: Int,
    unlocked: Boolean,
    isNext: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .alpha(if (unlocked) 1f else 0.5f)
            .then(if (isNext) Modifier.border(4.dp, ReaderColors.Primary, RoundedCornerShape(24.dp)) else Modifier)
            .semantics {
                stateDescription = when {
                    !unlocked -> "Locked"
                    stars > 0 -> "Done"
                    else -> "Play next"
                }
            },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ReaderColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).background(if (stars > 0) Good else ReaderColors.Glow, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (stars > 0) "✔" else "$number", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(mission.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
                Text(mission.kind.label(), fontSize = 16.sp, color = ReaderColors.Word)
                StarRow(stars, size = 20)
            }
            Text(if (unlocked) "${mission.pupEmoji}${mission.victim}" else "🔒", fontSize = 34.sp)
        }
    }
}

/** The last chapter is done: balloons to pop, the story's happy ending, and what's next. */
@Composable
fun StoryCompleteScreen(screen: Screen.StoryComplete, viewModel: ReaderViewModel) {
    val story = screen.story
    var pops by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().background(Color(0xFFE1F5FE)).safeDrawingPadding()) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎉 Story complete! 🎉", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Good)
                Text(story.chapters.joinToString(" ") { it.badge }, fontSize = 44.sp)
                StarRow(screen.stars, size = 40)
                Text(
                    "🔊 ${story.ending}",
                    fontSize = 19.sp,
                    textAlign = TextAlign.Center,
                    color = ReaderColors.Word,
                    modifier = Modifier.clickable { viewModel.sayLine(story.ending) }.padding(8.dp),
                )
            }
            Text(
                if (pops == 0) "Tap the balloons!" else "🎈 $pops popped!",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = ReaderColors.Word,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = viewModel::goHome,
                    colors = ButtonDefaults.buttonColors(containerColor = ReaderColors.Secondary),
                    contentPadding = PaddingValues(16.dp),
                ) { Text("🗺️ Stories", fontSize = 20.sp) }
                screen.nextStory?.let { nextStory ->
                    Button(
                        onClick = { viewModel.openStory(nextStory) },
                        colors = ButtonDefaults.buttonColors(containerColor = ReaderColors.Primary),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.scale(bounce()),
                    ) { Text("${nextStory.emoji} Next story ➡️", fontSize = 20.sp) }
                }
            }
        }
        // Balloons float over everything but the buttons stay tappable between them.
        BalloonParty(count = 9) {
            pops++
            viewModel.popBalloon()
        }
    }
}

/** A few balloons behind the "Chapter done!" screen: a smaller party for each chapter. */
@Composable
fun ChapterBalloons(onPop: () -> Unit) {
    BalloonParty(count = 4, onPop = onPop)
}

/** One story on Rescue HQ: tap to open it. Locked stories show a lock and say why. */
@Composable
internal fun StoryCard(story: Story, stars: Map<String, Int>, unlocked: Boolean, isNext: Boolean, onClick: () -> Unit) {
    val progress = StoryProgress(story, stars)
    val bounceScale = bounce()
    val scale = if (isNext) bounceScale else 1f
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .alpha(if (unlocked) 1f else 0.5f)
            .then(if (isNext) Modifier.border(4.dp, ReaderColors.Primary, RoundedCornerShape(28.dp)) else Modifier)
            .semantics {
                stateDescription = when {
                    !unlocked -> "Locked"
                    progress.complete -> "Complete"
                    else -> "${progress.doneCount} of ${story.chapters.size} chapters done"
                }
            },
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = if (progress.complete) Color(0xFFE8F5E9) else ReaderColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (unlocked) story.emoji else "🔒", fontSize = 48.sp)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(story.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    story.chapters.forEach { m ->
                        val done = progress.isDone(m)
                        Box(
                            Modifier
                                .size(34.dp)
                                .background(if (done) Color(0xFFFFE082) else Color(0xFFEEEEEE), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Text(if (done) m.badge else "•", fontSize = 18.sp) }
                        Box(Modifier.width(6.dp).height(2.dp))
                    }
                }
            }
            Text(if (progress.complete) "🎈" else story.chapters.first().pupEmoji, fontSize = 36.sp)
        }
    }
}
