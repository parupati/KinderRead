package app.kinderread.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.GlyphMask
import app.kinderread.game.GridPoint
import app.kinderread.game.TraceGrader
import app.kinderread.game.TraceRun
import app.kinderread.game.TraceScore
import app.kinderread.ui.theme.ReaderColors

/**
 * Where a letter sits on the tracing grid. The same numbers draw the faint guide on screen
 * (scaled up) and the mask used for grading, so the two always line up.
 */
private object LetterLayout {
    const val GRID_W = 60
    const val GRID_H = 80
    const val TEXT_SIZE = 62f
    const val BASELINE = 58f

    fun paint(color: Int, scale: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = TEXT_SIZE * scale
        textAlign = Paint.Align.CENTER
    }

    fun mask(letter: String): GlyphMask {
        val bmp = Bitmap.createBitmap(GRID_W, GRID_H, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).drawText(letter, GRID_W / 2f, BASELINE, paint(android.graphics.Color.BLACK, 1f))
        val pixels = IntArray(GRID_W * GRID_H)
        bmp.getPixels(pixels, 0, GRID_W, 0, 0, GRID_W, GRID_H)
        bmp.recycle()
        return GlyphMask(GRID_W, GRID_H, BooleanArray(pixels.size) { (pixels[it] ushr 24) > 128 })
    }
}

private val Guide = Color(0xFFE0E0E0)
private val Ink = Color(0xFF1E88E5)

/** Power-up mission: trace each letter with a finger to charge the pup's gadget. */
@Composable
fun TraceScreen(viewModel: ReaderViewModel) {
    val run by viewModel.traceRun.collectAsStateWithLifecycle()
    val cheering by viewModel.cheering.collectAsStateWithLifecycle()
    val r = run ?: return
    val letter = r.current ?: return

    // Say the letter's sound each time a new letter comes up.
    LaunchedEffect(r.index) { viewModel.sayLetter(letter) }

    MissionScaffold(viewModel::goBack, r.mission.title) {
        PowerMeter(r, cheering)
        // key(): every letter gets a fresh, empty tracing pad.
        androidx.compose.runtime.key(r.index) {
            TracePad(
                letter = letter,
                cheering = cheering,
                onPassed = viewModel::traceDone,
                onHear = { viewModel.sayLetter(letter) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The gadget's battery: one bar per letter, filling as letters are traced. */
@Composable
private fun PowerMeter(run: TraceRun, cheering: Boolean) {
    val target = if (cheering) (run.index + 1).toFloat() / run.letters.size else run.progress
    val charge by animateFloatAsState(target, tween(700), label = "charge")
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFF3E0), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("${run.mission.pupEmoji}${run.mission.vehicle}", fontSize = 30.sp)
        Box(
            Modifier
                .weight(1f)
                .height(26.dp)
                .background(Color(0xFFE0E0E0), RoundedCornerShape(13.dp)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(charge.coerceIn(0f, 1f))
                    .background(Color(0xFFFFC107), RoundedCornerShape(13.dp)),
            )
        }
        Text(
            if (charge >= 0.999f) "⚡" else run.mission.victim,
            fontSize = 30.sp,
            modifier = Modifier.graphicsLayer { if (cheering) { scaleX = 1.2f; scaleY = 1.2f } },
        )
    }
}

@Composable
private fun TracePad(
    letter: String,
    cheering: Boolean,
    onPassed: (Float) -> Unit,
    onHear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mask = remember(letter) { LetterLayout.mask(letter) }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var live by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var score by remember { mutableStateOf(TraceScore.NONE) }
    var cellPx by remember { mutableStateOf(1f) }
    val passed by rememberUpdatedState(onPassed)
    val locked by rememberUpdatedState(cheering)

    fun grade() {
        val grid = strokes.map { s -> s.map { GridPoint(it.x / cellPx, it.y / cellPx) } }
        score = TraceGrader.score(mask, grid)
        if (score.passed) passed(score.accuracy)
    }

    val what = if (letter.all(Char::isDigit)) "number" else "letter"
    Column(
        modifier.fillMaxWidth().padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text(
            when {
                cheering -> "Powered up! ⚡"
                strokes.isNotEmpty() && score.accuracy < TraceScore.MIN_ACCURACY -> "Stay on the grey $what!"
                strokes.isNotEmpty() -> "Keep going! Trace all of it."
                else -> "Trace the $what with your finger"
            },
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (cheering) Good else ReaderColors.Word,
        )
        Canvas(
            Modifier
                .weight(1f, fill = false)
                .aspectRatio(LetterLayout.GRID_W / LetterLayout.GRID_H.toFloat())
                .background(ReaderColors.Card, RoundedCornerShape(24.dp))
                .border(3.dp, if (cheering) Good else Color(0xFFBDBDBD), RoundedCornerShape(24.dp))
                .onSizeChanged { cellPx = it.width / LetterLayout.GRID_W.toFloat() }
                .pointerInput(letter) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        if (locked) return@awaitEachGesture
                        var points = listOf(down.position)
                        live = points
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            points = points + change.position
                            live = points
                            change.consume()
                        }
                        strokes += points
                        live = emptyList()
                        grade()
                    }
                },
        ) {
            val scale = size.width / LetterLayout.GRID_W
            drawIntoCanvas {
                it.nativeCanvas.drawText(
                    letter,
                    size.width / 2f,
                    LetterLayout.BASELINE * scale,
                    LetterLayout.paint(Guide.toArgb(), scale),
                )
            }
            val width = TraceGrader.ON_LETTER_REACH * 1.6f * scale
            val ink = if (cheering) Good else Ink
            (strokes + listOf(live)).forEach { s ->
                if (s.size == 1) {
                    drawCircle(ink, radius = width / 2f, center = s[0])
                } else if (s.size > 1) {
                    val path = Path().apply {
                        moveTo(s[0].x, s[0].y)
                        for (i in 1 until s.size) lineTo(s[i].x, s[i].y)
                    }
                    drawPath(path, ink, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = onHear) { Text("🔊 Hear it", fontSize = 18.sp) }
            FilledTonalButton(
                onClick = { strokes.clear(); score = TraceScore.NONE },
                enabled = !cheering && strokes.isNotEmpty(),
            ) { Text("🧽 Start over", fontSize = 18.sp) }
        }
    }
}
