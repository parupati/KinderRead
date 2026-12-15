package app.kinderread.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.ChoiceLook
import app.kinderread.game.Crew
import app.kinderread.game.QuizChoice
import app.kinderread.game.QuizPicture
import app.kinderread.game.QuizRound
import app.kinderread.game.QuizRun
import app.kinderread.game.ShapeKind
import app.kinderread.ui.theme.ReaderColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Blue = Color(0xFF2F6FDE)
private val Soft = Color(0xFFFDE7EF)
private val Faint = Color(0xFFE3E8F2)

/** The question game (G-3): the pup asks, a picture shows the question, the child taps an answer. */
@Composable
fun QuizScreen(viewModel: ReaderViewModel) {
    val run by viewModel.quizRun.collectAsStateWithLifecycle()
    val cheering by viewModel.cheering.collectAsStateWithLifecycle()
    val chosen by viewModel.pup.collectAsStateWithLifecycle()
    val r = run ?: return
    val round = r.current ?: return

    MissionScaffold(viewModel::goBack, r.title) {
        Column(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProgressDots(r)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PupFace(chosen ?: Crew.all.first(), 60.dp)
                Text(
                    if (round.sound != null) "${round.say} …" else round.say,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    color = MapInk,
                    modifier = Modifier
                        .weight(1f)
                        .background(Color.White, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
                RoundButton("🔊", "Say it again", Blue, viewModel::askQuiz)
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Picture(round.picture, viewModel)
            }
            if (round.show.isNotBlank()) {
                Text(
                    round.show,
                    fontSize = if (round.show.length > 10) 34.sp else 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = MapInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Answers(r, round, cheering, viewModel::pickAnswer)
        }
    }
}

@Composable
private fun ProgressDots(run: QuizRun) {
    Row(
        Modifier.fillMaxWidth().semantics { contentDescription = "Question ${run.roundIndex + 1} of ${run.rounds.size}" },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        run.rounds.indices.forEach { i ->
            Box(
                Modifier
                    .size(18.dp)
                    .background(if (i < run.roundIndex) Sun else Color.White, CircleShape)
                    .border(3.dp, if (i < run.roundIndex) Sun else if (i == run.roundIndex) Blue else Faint, CircleShape),
            )
        }
    }
}

@Composable
private fun Answers(run: QuizRun, round: QuizRound, cheering: Boolean, onPick: (Int) -> Unit) {
    // Words stack one under another so they're big; everything else sits side by side.
    val stacked = round.choices.any { (it.look as? ChoiceLook.Text)?.text?.let { t -> t.length > 5 && !t.contains(':') } == true }
    @Composable
    fun One(i: Int, choice: QuizChoice, modifier: Modifier) {
        val wrong = i in run.wrongPicks
        val right = cheering && i == round.answer
        Card(
            onClick = { onPick(i) },
            enabled = !wrong && !cheering,
            modifier = modifier.alpha(if (wrong) 0.3f else 1f).semantics { contentDescription = choice.name },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (right) Good else Color.White,
                disabledContainerColor = if (right) Good else Color.White,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                ChoiceArt(choice.look, if (right) Color.White else MapInk)
            }
        }
    }
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            round.choices.forEachIndexed { i, c -> One(i, c, Modifier.fillMaxWidth().height(76.dp)) }
        }
    } else {
        val tall = round.choices.any { it.look is ChoiceLook.Count }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            round.choices.forEachIndexed { i, c -> One(i, c, Modifier.weight(1f).height(if (tall) 150.dp else 112.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceArt(look: ChoiceLook, ink: Color) {
    when (look) {
        is ChoiceLook.Text -> Text(
            look.text,
            fontSize = if (look.text.length > 4) 30.sp else 46.sp,
            fontWeight = FontWeight.Bold,
            color = ink,
            maxLines = 1,
        )
        is ChoiceLook.Emoji -> Text(look.emoji, fontSize = if (look.emoji.codePointCount(0, look.emoji.length) > 2) 36.sp else 54.sp)
        is ChoiceLook.Paint -> Canvas(Modifier.size(76.dp)) { drawCircle(Color(look.argb)) }
        is ChoiceLook.Shape -> Canvas(Modifier.size(76.dp)) { drawShape(look.kind, Blue) }
        is ChoiceLook.Count -> FlowRow(
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
            maxItemsInEachRow = 3,
        ) { repeat(look.n) { Text(look.emoji, fontSize = 26.sp) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Picture(picture: QuizPicture, viewModel: ReaderViewModel) {
    when (picture) {
        QuizPicture.None -> Unit
        is QuizPicture.Emoji -> Text(
            picture.emoji,
            fontSize = if (picture.emoji.codePointCount(0, picture.emoji.length) > 4) 38.sp else 72.sp,
            textAlign = TextAlign.Center,
        )
        is QuizPicture.Things -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            picture.groups.forEachIndexed { g, count ->
                if (g > 0) Text("+", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Blue)
                // Sized so two groups of up to 20 things still fit across a small phone.
                val two = picture.groups.size > 1
                val big = picture.groups.sum() > 10
                val size = when {
                    two && big -> 18.sp
                    two -> 30.sp
                    big -> 26.sp
                    else -> 34.sp
                }
                FlowRow(
                    Modifier.background(Soft, RoundedCornerShape(18.dp)).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    maxItemsInEachRow = if (two && !big) 3 else 5,
                ) {
                    repeat(count) { i ->
                        // Taken-away things fade, so the ones left are easy to count.
                        val gone = picture.gone > 0 && i >= count - picture.gone
                        Text(picture.emoji, fontSize = size, modifier = Modifier.alpha(if (gone) 0.22f else 1f))
                    }
                }
            }
        }
        // Wraps the second number underneath if two big numbers don't fit across.
        is QuizPicture.Blocks -> FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TensAndOnes(picture.a)
            Text(if (picture.plus) "+" else "−", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Blue, modifier = Modifier.align(Alignment.CenterVertically))
            TensAndOnes(picture.b)
        }
        is QuizPicture.Groups -> {
            val many = picture.groups * picture.each > 30
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = if (picture.groups > 6) 3 else 5,
            ) {
                repeat(picture.groups) {
                    FlowRow(
                        Modifier.background(Soft, RoundedCornerShape(14.dp)).padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        maxItemsInEachRow = if (picture.each > 4) 5 else 2,
                    ) {
                        repeat(picture.each) {
                            if (many) Box(Modifier.size(9.dp).background(Color(0xFFE53935), CircleShape))
                            else Text(picture.emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
        }
        is QuizPicture.Clock -> ClockFace(picture.hour, picture.minute)
        is QuizPicture.Mix -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(Modifier.size(80.dp)) { drawCircle(Color(picture.a)) }
            Text("+", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MapInk)
            Canvas(Modifier.size(80.dp)) { drawCircle(Color(picture.b)) }
            Text("=", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = MapInk)
            Box(Modifier.size(80.dp).border(5.dp, Blue, CircleShape), contentAlignment = Alignment.Center) {
                Text("?", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Blue)
            }
        }
        is QuizPicture.TenFrame -> Column(
            Modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(2) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(5) { col ->
                        val filled = row * 5 + col < picture.filled
                        Box(Modifier.size(52.dp).border(2.dp, Blue, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                            if (filled) Box(Modifier.size(36.dp).background(Color(0xFFE53935), CircleShape))
                        }
                    }
                }
            }
        }
        is QuizPicture.Listen -> Box(
            Modifier
                .height(80.dp)
                .background(Blue, RoundedCornerShape(40.dp))
                .clickable { viewModel.sayWord(picture.word) }
                .padding(horizontal = 32.dp)
                .semantics { contentDescription = "Hear the word" },
            contentAlignment = Alignment.Center,
        ) { Text("🔊 Hear the word", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        is QuizPicture.Sentence -> Column(
            Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (picture.emoji.isNotBlank()) Text(picture.emoji, fontSize = 56.sp)
            Text(picture.text, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MapInk, textAlign = TextAlign.Center)
        }
    }
}

/** A number as tens sticks and ones cubes, with the number under it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TensAndOnes(n: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(n / 10) {
                Column(Modifier.border(1.dp, Blue, RoundedCornerShape(2.dp)).padding(1.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    repeat(10) { Box(Modifier.size(width = 9.dp, height = 8.dp).background(Blue)) }
                }
            }
            if (n % 10 > 0) {
                FlowRow(
                    Modifier.padding(start = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    maxItemsInEachRow = 2,
                ) { repeat(n % 10) { Box(Modifier.size(10.dp).background(Color(0xFFFF8A00), RoundedCornerShape(2.dp))) } }
            }
        }
        Text("$n", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MapInk)
    }
}

@Composable
private fun ClockFace(hour: Int, minute: Int) {
    val label = if (minute == 0) "$hour o'clock" else "half past $hour"
    Canvas(Modifier.size(220.dp).semantics { contentDescription = "A clock showing $label" }) {
        val c = center
        val r = size.minDimension / 2
        drawCircle(Color.White, r)
        drawCircle(Blue, r - 4.dp.toPx(), style = Stroke(8.dp.toPx()))
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 20.dp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            color = android.graphics.Color.rgb(31, 42, 68)
        }
        for (h in 1..12) {
            val a = (h * 30 - 90) * PI / 180
            val p = Offset(c.x + (r * 0.74f) * cos(a).toFloat(), c.y + (r * 0.74f) * sin(a).toFloat())
            drawContext.canvas.nativeCanvas.drawText("$h", p.x, p.y + 7.dp.toPx(), paint)
        }
        fun hand(turns: Double, length: Float, width: Float, colour: Color) {
            val a = turns * 2 * PI - PI / 2
            drawLine(colour, c, Offset(c.x + length * cos(a).toFloat(), c.y + length * sin(a).toFloat()), width, StrokeCap.Round)
        }
        // Short red hour hand, long blue minute hand.
        hand(((hour % 12) + minute / 60.0) / 12.0, r * 0.45f, 9.dp.toPx(), Color(0xFFD93025))
        hand(minute / 60.0, r * 0.68f, 6.dp.toPx(), Blue)
        drawCircle(MapInk, 6.dp.toPx(), c)
    }
}

/** The shapes of the shape game, drawn to fill the canvas. */
private fun DrawScope.drawShape(kind: ShapeKind, colour: Color) {
    val w = size.width
    val h = size.height
    when (kind) {
        ShapeKind.CIRCLE -> drawCircle(colour, w * 0.45f)
        ShapeKind.SQUARE -> drawRect(colour, Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.84f))
        ShapeKind.RECTANGLE -> drawRect(colour, Offset(0f, h * 0.25f), Size(w, h * 0.5f))
        ShapeKind.TRIANGLE -> drawPath(
            Path().apply { moveTo(w / 2, h * 0.05f); lineTo(w * 0.97f, h * 0.92f); lineTo(w * 0.03f, h * 0.92f); close() },
            colour,
        )
        ShapeKind.STAR -> drawPath(
            Path().apply {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) w * 0.5f else w * 0.2f
                    val a = (i * 36 - 90) * PI / 180
                    val x = w / 2 + r * cos(a).toFloat()
                    val y = h / 2 + r * sin(a).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            },
            colour,
        )
        ShapeKind.HEART -> drawPath(
            Path().apply {
                moveTo(w / 2, h * 0.9f)
                cubicTo(w * -0.1f, h * 0.45f, w * 0.25f, h * -0.05f, w / 2, h * 0.28f)
                cubicTo(w * 0.75f, h * -0.05f, w * 1.1f, h * 0.45f, w / 2, h * 0.9f)
                close()
            },
            colour,
        )
    }
}
