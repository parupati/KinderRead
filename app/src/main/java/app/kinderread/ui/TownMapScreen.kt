package app.kinderread.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.BonusLevel
import app.kinderread.game.Crew
import app.kinderread.game.Level
import app.kinderread.game.Neighbourhood
import app.kinderread.game.Place
import app.kinderread.game.PupHouse
import app.kinderread.game.TownMap
import app.kinderread.ui.theme.ReaderColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor

internal val Sun = Color(0xFFFFC83D)
internal val SunDark = Color(0xFFD69A00)
internal val MapInk = Color(0xFF1F2A44)
private val Road = Color(0xFF8A92A3)
private val Leaf = Color(0xFF6FBF5A)
private val BuildingW = 84.dp
private val BuildingH = 69.dp

/** Points on the road, 0 = the start, 1..[count] = the places, as fractions of the map area. */
private fun pointFraction(i: Int, count: Int): Pair<Float, Float> {
    val x = if (i % 2 == 0) 0.33f else 0.67f
    val y = 0.93f - i * (0.83f / count)
    return x to y
}

/**
 * The town map: one neighbourhood on one screen. The pup stands at the last place finished,
 * the road behind it is gold, and the next place pulses with the friend who needs help. Go
 * drives the pup there, then the place opens.
 */
@Composable
fun TownMapScreen(hood: Int, autoGo: Boolean, viewModel: ReaderViewModel) {
    val stars by viewModel.stars.collectAsStateWithLifecycle()
    val chosen by viewModel.pup.collectAsStateWithLifecycle()
    val pup = chosen ?: Crew.all.first()
    val n = TownMap.hoods[hood]
    val levels = TownMap.levelsIn(hood)
    val count = n.places.size
    val pupSpot = TownMap.pupSpot(hood, stars)
    val next = TownMap.nextIn(hood, stars)
    val nextHood = TownMap.hoods.getOrNull(hood + 1)
    val nextHoodOpen = nextHood != null && TownMap.isHoodOpen(hood + 1, stars)

    val pos = remember(hood) { Animatable(pupSpot.toFloat()) }
    var moving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun drive(level: Level) {
        if (moving) return
        moving = true
        scope.launch {
            pos.animateTo((level.spot + 1).toFloat(), tween(TRAVEL_MS, easing = FastOutSlowInEasing))
            moving = false
            viewModel.arrive(level)
        }
    }

    fun go() {
        when {
            moving -> Unit
            next != null -> { viewModel.sayTravel(next); drive(next) }
            nextHoodOpen -> viewModel.showHood(hood + 1)
            else -> viewModel.sayMapHelp(hood)
        }
    }

    LaunchedEffect(hood, pupSpot) { if (!moving) pos.snapTo(pupSpot.toFloat()) }
    LaunchedEffect(hood, autoGo) {
        if (autoGo && next != null) {
            viewModel.sayTravel(next)
            delay(500)
            drive(next)
        } else {
            viewModel.sayMapHelp(hood)
        }
    }

    Column(Modifier.fillMaxSize().background(Color(n.ground)).safeDrawingPadding()) {
        MapTopBar(n, PupHouse.totalStars(stars), pup, viewModel)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val w = maxWidth
            val h = maxHeight
            fun at(i: Int): Pair<Dp, Dp> = pointFraction(i, count).let { (fx, fy) -> w * fx to h * fy }
            // Places on the same side are two road steps apart; buildings shrink so their names and
            // stars never overlap on a short screen or in an 8-place neighbourhood (G-13).
            val sameSideGap = h * (2 * 0.83f / count)
            val bh = (sameSideGap - 42.dp).coerceIn(40.dp, BuildingH)
            val bw = BuildingW * (bh / BuildingH)
            val colW = maxOf(bw, 76.dp)
            val travelled = pos.value

            Canvas(Modifier.fillMaxSize()) {
                fun px(i: Int): Offset = pointFraction(i, count).let { (fx, fy) -> Offset(size.width * fx, size.height * fy) }
                val points = (0..count).map { px(it) } + Offset(size.width * 0.67f, 0f)
                // Trees on the free side of each stop.
                points.dropLast(1).forEachIndexed { i, p ->
                    val tx = if (i % 2 == 0) size.width * 0.87f else size.width * 0.13f
                    drawCircle(Leaf, 15.dp.toPx(), Offset(tx, p.y))
                    drawCircle(Color(0xFF5AA948), 9.dp.toPx(), Offset(tx + 9.dp.toPx(), p.y + 9.dp.toPx()))
                }
                val road = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(road, Road, style = Stroke(30.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(
                    road, Color.White,
                    style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 11.dp.toPx()))),
                )
                // The gold trail: the road the pup has already driven.
                val whole = floor(travelled).toInt()
                val trail = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (i in 1..whole) lineTo(points[i].x, points[i].y)
                    val frac = travelled - whole
                    if (frac > 0f && whole + 1 < points.size) {
                        val a = points[whole]
                        val b = points[whole + 1]
                        lineTo(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac)
                    }
                }
                if (travelled > 0f) {
                    drawPath(trail, Sun, style = Stroke(11.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                // Stop pads: blue start, gold once done, grey before.
                points.dropLast(1).forEachIndexed { i, p ->
                    val fill = when {
                        i == 0 -> Color(0xFF2F6FDE)
                        i <= pupSpot -> Sun
                        else -> Road
                    }
                    drawCircle(Color.White, 18.dp.toPx(), p)
                    drawCircle(fill, 14.dp.toPx(), p)
                }
            }

            // The start and the places, each with its name and stars.
            (0..count).forEach { i ->
                val place: Place = if (i == 0) n.start else n.places[i - 1]
                val level = if (i == 0) null else levels[i - 1]
                val (x, y) = at(i)
                val left = i % 2 == 0
                val bx = if (left) 10.dp else w - colW - 10.dp
                val earned = level?.let { TownMap.stars(it, stars) } ?: 0
                Column(
                    Modifier
                        .offset(x = bx, y = y - bh + 4.dp)
                        .width(colW)
                        .then(
                            if (level != null) Modifier.clickable { if (viewModel.tapPlace(level)) drive(level) }
                            else Modifier,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BuildingArt(place.building, place.name, Modifier.size(bw, bh))
                    Text(
                        place.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MapInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.background(Color(0xD9FFFFFF), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp),
                    )
                    if (level != null) {
                        Text(
                            (1..3).joinToString("") { if (it <= earned) "★" else "☆" },
                            fontSize = 17.sp,
                            color = if (earned > 0) Color(0xFFF2A900) else Color.White,
                            modifier = Modifier.semantics { contentDescription = "$earned of 3 stars" },
                        )
                    }
                }
                // Mark the place to go next with its friend, pulsing.
                if (level != null && level == next && !moving) {
                    NextBubble(
                        emoji = if (level is BonusLevel) "🎈" else level.place.friend.emoji,
                        modifier = Modifier.offset(x = x - 28.dp, y = y - 28.dp),
                        label = "Go to the ${level.place.name}",
                    ) { if (viewModel.tapPlace(level)) drive(level) }
                }
            }

            // The sign to the next neighbourhood at the top of the road.
            Text(
                if (nextHood != null) "${nextHood.name} ➜" else "⭐ The end",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .offset(x = w * 0.72f, y = 6.dp)
                    .background(Color(0xFF8B5A3C), RoundedCornerShape(8.dp))
                    .then(if (nextHoodOpen) Modifier.clickable { viewModel.showHood(hood + 1) } else Modifier)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            )

            // The pup, driving along the road.
            val p = pos.value
            val i0 = floor(p).toInt().coerceIn(0, count)
            val i1 = (i0 + 1).coerceAtMost(count)
            val f = p - i0
            val (ax, ay) = at(i0)
            val (bx2, by2) = at(i1)
            val px = ax + (bx2 - ax) * f
            val py = ay + (by2 - ay) * f
            PupMarker(pup, Modifier.offset(x = px - 32.dp, y = py - 52.dp))
        }
        GoBar(
            label = when {
                next is BonusLevel -> "🎉  Go to the party!"
                next != null -> "▶  Go!"
                nextHoodOpen -> "On to ${nextHood?.name}!"
                else -> "⭐  You helped everyone!"
            },
            enabled = !moving,
            onGo = { go() },
        )
    }
}

private const val TRAVEL_MS = 1500

@Composable
private fun MapTopBar(n: Neighbourhood, total: Int, pup: app.kinderread.game.Pup, viewModel: ReaderViewModel) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .background(Color.White, CircleShape)
                .border(3.dp, Color(pup.gear), CircleShape)
                .clickable(onClick = viewModel::openPicker)
                .semantics { contentDescription = "Change pup" },
            contentAlignment = Alignment.Center,
        ) { PupFace(pup, 52.dp) }
        Box(
            Modifier
                .weight(1f)
                .height(56.dp)
                .background(Color.White, RoundedCornerShape(28.dp))
                .clickable { viewModel.sayMapHelp(n.index) },
            contentAlignment = Alignment.Center,
        ) {
            Text("🔊 ${n.name}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MapInk, maxLines = 1)
        }
        Box(
            Modifier
                .height(56.dp)
                .background(Color.White, RoundedCornerShape(28.dp))
                .padding(horizontal = 12.dp)
                .semantics { contentDescription = "$total stars" },
            contentAlignment = Alignment.Center,
        ) { Text("⭐ $total", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MapInk) }
        Box(
            Modifier
                .size(64.dp)
                .background(Color.White, CircleShape)
                .clickable(onClick = viewModel::openTownBook)
                .semantics { contentDescription = "My town book" },
            contentAlignment = Alignment.Center,
        ) { Text("📖", fontSize = 30.sp) }
    }
}

@Composable
private fun NextBubble(emoji: String, modifier: Modifier, label: String, onTap: () -> Unit) {
    val t = rememberInfiniteTransition(label = "next")
    val s by t.animateFloat(1f, 1.15f, infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "pulse")
    Box(
        modifier
            .size(56.dp)
            .scale(s)
            .background(Color.White, CircleShape)
            .border(3.dp, Color(0xFFE85D4A), CircleShape)
            .clickable(onClick = onTap)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = 28.sp) }
}

@Composable
private fun PupMarker(pup: app.kinderread.game.Pup, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "bob")
    val bob by t.animateFloat(0f, -5f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "y")
    Box(modifier.size(64.dp).offset(y = bob.dp)) {
        Box(
            Modifier
                .size(64.dp)
                .background(Color.White, CircleShape)
                .border(4.dp, Color(pup.gear), CircleShape),
            contentAlignment = Alignment.Center,
        ) { PupFace(pup, 52.dp) }
        Text(pup.vehicle, fontSize = 22.sp, modifier = Modifier.align(Alignment.BottomEnd).offset(x = 12.dp, y = 4.dp))
    }
}

@Composable
private fun GoBar(label: String, enabled: Boolean, onGo: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Button(
            onClick = onGo,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().height(76.dp).scale(if (enabled) bounce() else 1f),
            shape = RoundedCornerShape(38.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Sun,
                contentColor = MapInk,
                disabledContainerColor = Sun.copy(alpha = 0.6f),
                disabledContentColor = MapInk,
            ),
        ) { Text(label, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
    }
}
