package app.kinderread.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.key
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import app.kinderread.game.BalloonRun
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private val BalloonColors = listOf(
    Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFFDD835),
    Color(0xFF8E24AA), Color(0xFFFB8C00), Color(0xFFEC407A), Color(0xFF00ACC1),
)

private val BalloonWidth = 76.dp
private val BalloonHeight = 120.dp // body plus string; the body alone is well over the 64 dp target

/**
 * A fixed number of balloons float up from the bottom of the screen (REQUIREMENTS SND-4).
 * Tap one and it pops; a popped balloon never comes back. One that floats off the top without
 * a tap comes round again, so every balloon can be popped. When the last one pops, the screen
 * says "All popped!" and [onAllPopped] runs once.
 * Drawn with shapes (no image files), so there is nothing to license.
 */
@Composable
fun BalloonParty(
    count: Int,
    modifier: Modifier = Modifier,
    onPop: () -> Unit = {},
    onAllPopped: () -> Unit = {},
) {
    var run by remember(count) { mutableStateOf(BalloonRun(count.coerceAtLeast(1))) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight
        repeat(run.total) { i ->
            key(i) {
                FloatingBalloon(
                    seed = i,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    popped = run.isPopped(i),
                    onPop = {
                        val next = run.pop(i)
                        if (next != run) {
                            run = next
                            onPop()
                            if (next.allPopped) onAllPopped()
                        }
                    },
                )
            }
        }
        if (run.allPopped) AllPoppedBanner(Modifier.align(Alignment.Center))
    }
}

@Composable
private fun AllPoppedBanner(modifier: Modifier) {
    val grow = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) {
        grow.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Text(
        "🎉 All popped! 🎉",
        fontSize = 34.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF1F2A44),
        modifier = modifier
            .scale(grow.value)
            .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(28.dp))
            .padding(horizontal = 24.dp, vertical = 14.dp),
    )
}

@Composable
private fun FloatingBalloon(seed: Int, widthPx: Int, heightPx: Int, popped: Boolean, onPop: () -> Unit) {
    val random = remember { Random(seed * 7919 + 17) }
    var lap by remember { mutableIntStateOf(0) }
    var gone by remember { mutableStateOf(popped) }
    // A new colour, place and speed each time an unpopped balloon comes round again.
    val color = remember(lap) { BalloonColors.random(random) }
    val xFraction = remember(lap) { 0.04f + random.nextFloat() * 0.76f }
    val riseMs = remember(lap) { 5200 + random.nextInt(3600) }
    val y = remember { Animatable(1.05f) }
    val sway = remember { Animatable(0f) }

    LaunchedEffect(lap) {
        if (popped) return@LaunchedEffect
        y.snapTo(1.05f)
        // Stagger the first wave so balloons don't rise in a line.
        if (lap == 0) delay(seed * FIRST_WAVE_GAP_MS)
        y.animateTo(-0.3f, tween(riseMs, easing = LinearEasing))
        lap++ // floated off the top without a tap: it comes round again
    }
    LaunchedEffect(Unit) {
        while (true) {
            sway.animateTo(1f, tween(1400))
            sway.animateTo(-1f, tween(1400))
        }
    }
    LaunchedEffect(popped) {
        if (popped) {
            y.stop() // the bang stays where the balloon was
            delay(POP_SHOW_MS)
            gone = true // and it never comes back
        }
    }
    if (gone) return

    val swayPx = with(LocalDensity.current) { 10.dp.toPx() }
    Box(
        Modifier
            .offset {
                IntOffset(
                    x = (xFraction * widthPx + sway.value * swayPx).roundToInt(),
                    y = (y.value * heightPx).roundToInt(),
                )
            }
            .size(BalloonWidth, BalloonHeight)
            .semantics { contentDescription = if (popped) "Popped" else "Balloon, tap to pop" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !popped,
                onClick = onPop,
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (popped) {
            Text("💥", fontSize = 54.sp)
        } else {
            BalloonShape(color)
        }
    }
}

@Composable
private fun BalloonShape(color: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val bodyH = size.height * 0.72f
        drawOval(color, topLeft = Offset.Zero, size = Size(size.width, bodyH))
        // Shine, so it looks round.
        drawOval(
            Color.White.copy(alpha = 0.45f),
            topLeft = Offset(size.width * 0.2f, bodyH * 0.12f),
            size = Size(size.width * 0.2f, bodyH * 0.28f),
        )
        // Knot and string.
        val cx = size.width / 2
        drawCircle(color, radius = size.width * 0.07f, center = Offset(cx, bodyH + size.width * 0.04f))
        drawLine(
            Color(0xFF757575),
            start = Offset(cx, bodyH + size.width * 0.08f),
            end = Offset(cx + size.width * 0.08f, size.height),
            strokeWidth = 3f,
        )
        drawOval(Color.Black.copy(alpha = 0.12f), Offset.Zero, Size(size.width, bodyH), style = Stroke(2f))
    }
}

private const val POP_SHOW_MS = 450L

/** 20 balloons start over about 5 seconds, so the screen never fills at once. */
private const val FIRST_WAVE_GAP_MS = 260L
