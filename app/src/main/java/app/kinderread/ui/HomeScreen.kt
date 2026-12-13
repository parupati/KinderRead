package app.kinderread.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.BonusLevel
import app.kinderread.game.ChallengeLevel
import app.kinderread.game.Crew
import app.kinderread.game.Level
import app.kinderread.game.LevelMap
import app.kinderread.game.PupHouse
import app.kinderread.ui.theme.ReaderColors
import kotlin.math.sin

private val RowHeight = 118.dp
private val NodeSize = 78.dp
private val MapGrass = Color(0xFFE8F5E9)
private val PathDone = Color(0xFFFFB300)
private val PathTodo = Color(0xFFBDBDBD)

/** Where along the width a level's dot sits: the path winds left and right. */
private fun xFraction(number: Int): Float = 0.5f + 0.3f * sin(number * 0.8f)

/**
 * Rescue HQ: the level map. One winding path of numbered levels that scrolls upward.
 * Done levels show their stars, the next one bounces, later ones are locked.
 */
@Composable
fun HomeScreen(viewModel: ReaderViewModel) {
    val stars by viewModel.stars.collectAsStateWithLifecycle()
    val current = LevelMap.current(stars)
    val done = LevelMap.doneCount(stars)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(0, (current?.number ?: LevelMap.TOTAL) - 2))

    Column(Modifier.fillMaxSize().background(MapGrass).safeDrawingPadding()) {
        MapHeader(done = done, totalStars = PupHouse.totalStars(stars), viewModel = viewModel)
        // reverseLayout puts level 1 at the bottom, so the path climbs up the screen.
        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = listState, reverseLayout = true) {
            items(viewModel.levels, key = { it.id }) { level ->
                LevelRow(
                    level = level,
                    stars = LevelMap.stars(level, stars),
                    unlocked = LevelMap.isUnlocked(level, stars),
                    isCurrent = level == current,
                    onClick = { viewModel.openLevel(level) },
                )
            }
            item { Text("🏁", fontSize = 48.sp, modifier = Modifier.fillMaxWidth().padding(16.dp), color = Color.Unspecified) }
        }
    }
}

@Composable
private fun MapHeader(done: Int, totalStars: Int, viewModel: ReaderViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(ReaderColors.Background, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🐾 Rescue HQ", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word, modifier = Modifier.weight(1f))
            Text(
                "🔊",
                fontSize = 30.sp,
                modifier = Modifier
                    .clickable(onClick = viewModel::sayMapHelp)
                    .semantics { contentDescription = "What do I do?" }
                    .padding(8.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⭐ $totalStars", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
            Text(
                "   Level $done of ${LevelMap.TOTAL}",
                fontSize = 18.sp,
                color = ReaderColors.Word,
                modifier = Modifier.weight(1f),
            )
        }
        LinearProgressIndicator(
            progress = { done.toFloat() / LevelMap.TOTAL },
            modifier = Modifier.fillMaxWidth().height(10.dp).padding(top = 4.dp),
            color = PathDone,
            trackColor = Color(0xFFEEEEEE),
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = viewModel::openPupHouse,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8D6E63)),
                contentPadding = PaddingValues(12.dp),
            ) { Text("🏡 Pup house", fontSize = 18.sp) }
            Button(
                onClick = viewModel::openPractice,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = ReaderColors.Secondary),
                contentPadding = PaddingValues(12.dp),
            ) { Text("📖 Practice", fontSize = 18.sp) }
        }
    }
}

/** One level: its piece of the path, its dot, its stars, and the pup that moves in there. */
@Composable
private fun LevelRow(level: Level, stars: Int, unlocked: Boolean, isCurrent: Boolean, onClick: () -> Unit) {
    val n = level.number
    BoxWithConstraints(Modifier.fillMaxWidth().height(RowHeight)) {
        val width = maxWidth
        PathPiece(n, done = stars > 0)
        val nodeX = width * xFraction(n) - NodeSize / 2
        val bounceScale = bounce()
        val scale = if (isCurrent) bounceScale else 1f
        Column(
            Modifier.offset(x = nodeX, y = (RowHeight - NodeSize) / 2 - 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LevelDot(level, stars, unlocked, isCurrent, Modifier.scale(scale), onClick)
            if (stars > 0) StarRow(stars, size = 16)
        }
        // The leader pup waits next to the level to play now.
        if (isCurrent) {
            PupFace(Crew.all.first(), PupFaceSmall, Modifier.offset(x = sideOf(nodeX, width), y = 24.dp))
        }
        // Every PUP_EVERY levels a new pup moves in: show who's waiting there.
        val pupIndex = n / LevelMap.PUP_EVERY
        if (n % LevelMap.PUP_EVERY == 0 && pupIndex < Crew.all.size && !isCurrent) {
            PupFace(
                Crew.all[pupIndex],
                PupFaceSmall,
                Modifier.offset(x = sideOf(nodeX, width), y = 24.dp).alpha(if (stars > 0) 1f else 0.45f),
            )
        }
    }
}

/** Puts a pup beside a dot, on whichever side has more room. */
private fun sideOf(nodeX: Dp, width: Dp): Dp =
    if (nodeX + NodeSize / 2 < width / 2) nodeX + NodeSize + 8.dp else nodeX - PupFaceSmall - 8.dp

@Composable
private fun PathPiece(n: Int, done: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val here = Offset(w * xFraction(n), h / 2)
        val stroke = 14.dp.toPx()
        // Up to the boundary with the next level (above, because the list is reversed).
        if (n < LevelMap.TOTAL) {
            val up = Offset(w * (xFraction(n) + xFraction(n + 1)) / 2, 0f)
            drawLine(if (done) PathDone else PathTodo, here, up, stroke, StrokeCap.Round)
        }
        // Down to the boundary with the level before (below).
        if (n > 1) {
            val down = Offset(w * (xFraction(n) + xFraction(n - 1)) / 2, h)
            drawLine(PathDone.takeIf { done } ?: PathTodo, here, down, stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun LevelDot(level: Level, stars: Int, unlocked: Boolean, isCurrent: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val done = stars > 0
    val fill = when {
        level is BonusLevel && unlocked -> Color(0xFFCE93D8)
        done -> Color(0xFFFFE082)
        isCurrent -> ReaderColors.Primary
        unlocked -> Color.White
        else -> Color(0xFFE0E0E0)
    }
    Box(
        modifier
            .size(NodeSize)
            .background(fill, CircleShape)
            .border(if (isCurrent) 5.dp else 3.dp, if (isCurrent) Color.White else Color(0x33000000), CircleShape)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = buildString {
                    append(if (level is BonusLevel) "Bonus level ${level.number}" else "Level ${level.number}")
                    append(
                        when {
                            !unlocked -> ", locked"
                            done -> ", $stars stars"
                            else -> ", play now"
                        },
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            level is BonusLevel -> Text(if (unlocked) "🎁" else "🔒", fontSize = 36.sp)
            !unlocked -> Text("🔒", fontSize = 26.sp, modifier = Modifier.alpha(0.6f))
            else -> Text(
                "${level.number}",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) Color.White else ReaderColors.Word,
            )
        }
        if (level is ChallengeLevel && unlocked) {
            Text(
                level.mission.kind.icon(),
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.BottomEnd).background(Color.White, CircleShape).padding(2.dp),
            )
        }
    }
}

@Composable
fun StarRow(stars: Int, size: Int) {
    Text(
        (1..3).joinToString("") { if (it <= stars) "⭐" else "☆" },
        fontSize = size.sp,
        color = Color(0xFFFFB300),
    )
}
