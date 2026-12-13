package app.kinderread.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
}

internal fun BonusKind.icon(): String = when (this) {
    BonusKind.BALLOONS -> "🎈"
    BonusKind.COUNT -> "🔢"
    BonusKind.ADD -> "➕"
    BonusKind.CATCH -> "🧺"
}
