package app.kinderread.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import app.kinderread.game.BonusKind
import app.kinderread.game.MissionKind

/** A gentle bounce for the thing to tap next. */
@Composable
internal fun bounce(): Float {
    val t = rememberInfiniteTransition(label = "bounce")
    val s by t.animateFloat(1f, 1.08f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "s")
    return s
}

/** What kind of game a level is, as a picture. */
internal fun MissionKind.icon(): String = when (this) {
    MissionKind.TRACE -> "✏️"
    MissionKind.MATCH -> "📖"
    MissionKind.BUILD -> "🔤"
    MissionKind.QUIZ -> "❓"
}

internal fun BonusKind.icon(): String = when (this) {
    BonusKind.BALLOONS -> "🎈"
    BonusKind.COUNT -> "🔢"
    BonusKind.ADD -> "➕"
    BonusKind.CATCH -> "🧺"
}

/** 1 to 3 stars, filled for the ones earned. */
@Composable
fun StarRow(stars: Int, size: Int) {
    Text(
        (1..3).joinToString("") { if (it <= stars) "⭐" else "☆" },
        fontSize = size.sp,
        color = Color(0xFFFFB300),
        modifier = Modifier.semantics { contentDescription = "$stars of 3 stars" },
    )
}
