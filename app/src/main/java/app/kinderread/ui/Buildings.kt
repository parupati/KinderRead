package app.kinderread.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.kinderread.game.Building

/**
 * A town building, drawn with simple shapes on an 88 x 72 grid (our own art, no image files).
 * Give it a size with the same 11:9 shape, e.g. 88 x 72 dp.
 */
@Composable
fun BuildingArt(building: Building, label: String, modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = label }) {
        scale(size.width / W, size.height / H, pivot = Offset.Zero) { drawBuilding(building) }
    }
}

private const val W = 88f
private const val H = 72f

private val BInk = Color(0xFF1F2A44)
private val Cream = Color(0xFFFFF4DE)
private val White = Color.White
private val Brown = Color(0xFF8B5A3C)
private val Blue = Color(0xFF2F6FDE)

private fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, c: Color, r: Float = 0f) =
    drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r, r))

private fun DrawScope.poly(c: Color, vararg xy: Float) {
    val path = Path().apply {
        moveTo(xy[0], xy[1])
        var i = 2
        while (i + 1 < xy.size) { lineTo(xy[i], xy[i + 1]); i += 2 }
        close()
    }
    drawPath(path, c)
}

private fun DrawScope.dot(cx: Float, cy: Float, r: Float, c: Color) = drawCircle(c, r, Offset(cx, cy))

private fun DrawScope.oval(cx: Float, cy: Float, rx: Float, ry: Float, c: Color) =
    drawOval(c, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))

private fun DrawScope.line(x1: Float, y1: Float, x2: Float, y2: Float, c: Color, w: Float) =
    drawLine(c, Offset(x1, y1), Offset(x2, y2), strokeWidth = w, cap = StrokeCap.Round)

private fun DrawScope.clock(cx: Float, cy: Float, r: Float) {
    dot(cx, cy, r, White)
    drawCircle(BInk, r, Offset(cx, cy), style = Stroke(1.5f))
    line(cx, cy, cx, cy - r * 0.6f, BInk, 1.5f)
    line(cx, cy, cx + r * 0.45f, cy + r * 0.15f, BInk, 1.5f)
}

private fun DrawScope.drawBuilding(b: Building) {
    when (b) {
        Building.HQ -> {
            box(10f, 30f, 68f, 42f, Color(0xFFE85D4A), 3f)
            box(8f, 26f, 72f, 7f, Blue, 3f)
            box(30f, 8f, 28f, 24f, Color(0xFFF27D69))
            poly(Blue, 26f, 10f, 44f, 0f, 62f, 10f)
            clock(44f, 20f, 6f)
            box(34f, 48f, 20f, 24f, Color(0xFF9C3B2E), 3f)
            box(16f, 40f, 12f, 10f, Cream, 2f)
            box(60f, 40f, 12f, 10f, Cream, 2f)
        }
        Building.SIGN -> {
            box(41f, 30f, 6f, 42f, Brown)
            box(10f, 8f, 68f, 28f, Brown, 5f)
            box(14f, 12f, 60f, 20f, Color(0xFFC68B59), 3f)
            poly(White, 30f, 18f, 50f, 18f, 50f, 14f, 60f, 22f, 50f, 30f, 50f, 26f, 30f, 26f)
            oval(30f, 70f, 14f, 3f, Color(0x33000000))
        }
        Building.BAKERY -> {
            box(10f, 28f, 68f, 44f, Color(0xFFF6A6C1), 3f)
            poly(Brown, 4f, 31f, 44f, 6f, 84f, 31f)
            for (i in 0 until 8) box(10f + i * 8.5f, 40f, 8.5f, 9f, if (i % 2 == 0) Color(0xFFE2557F) else White)
            box(38f, 52f, 13f, 20f, Brown, 2f)
            box(16f, 53f, 14f, 11f, Cream, 2f)
            box(58f, 53f, 14f, 11f, Cream, 2f)
            dot(44f, 22f, 6f, White)
            dot(44f, 21f, 3.5f, Color(0xFFE2557F))
        }
        Building.BARN -> {
            box(12f, 26f, 64f, 46f, Color(0xFFD9483B))
            poly(Color(0xFF7A2E26), 6f, 29f, 44f, 4f, 82f, 29f)
            box(30f, 42f, 28f, 30f, White)
            line(30f, 42f, 58f, 72f, Color(0xFFD9483B), 3f)
            line(58f, 42f, 30f, 72f, Color(0xFFD9483B), 3f)
            dot(44f, 24f, 5f, Cream)
        }
        Building.SCHOOL -> {
            box(8f, 28f, 72f, 44f, Color(0xFFFFD45C), 2f)
            poly(Blue, 4f, 31f, 44f, 12f, 84f, 31f)
            box(38f, 4f, 12f, 12f, Color(0xFFFFD45C))
            poly(Blue, 35f, 6f, 44f, 0f, 53f, 6f)
            clock(44f, 40f, 7f)
            box(38f, 52f, 12f, 20f, Blue, 2f)
            box(14f, 48f, 14f, 12f, White, 2f)
            box(60f, 48f, 14f, 12f, White, 2f)
        }
        Building.LIBRARY -> {
            box(10f, 28f, 68f, 44f, Color(0xFF6C9BF2))
            poly(Color(0xFF3D63B8), 6f, 30f, 44f, 8f, 82f, 30f)
            listOf(16f, 28f, 54f, 66f).forEach { box(it, 34f, 6f, 34f, White) }
            box(38f, 50f, 12f, 22f, Color(0xFF3D63B8), 2f)
            box(6f, 68f, 76f, 4f, Color(0xFF3D63B8))
            box(38f, 36f, 12f, 9f, Color(0xFFFFC83D), 1f)
        }
        Building.TOYS -> {
            box(10f, 28f, 68f, 44f, Color(0xFFA77BE0), 3f)
            poly(Color(0xFF6B45B0), 4f, 31f, 44f, 6f, 84f, 31f)
            box(16f, 38f, 56f, 18f, Color(0xFFEAF6FF), 3f)
            dot(28f, 48f, 6f, Color(0xFFE85D4A))
            box(38f, 44f, 10f, 10f, Color(0xFFFFC83D))
            box(52f, 44f, 10f, 10f, Color(0xFF43A047))
            box(38f, 58f, 12f, 14f, Color(0xFF6B45B0), 2f)
        }
        Building.COTTAGE -> {
            box(60f, 10f, 8f, 16f, Brown)
            box(16f, 30f, 56f, 42f, Color(0xFFFFE0B2), 2f)
            poly(Color(0xFFD9483B), 8f, 33f, 44f, 8f, 80f, 33f)
            box(38f, 50f, 12f, 22f, Brown, 2f)
            box(22f, 40f, 12f, 10f, Color(0xFFBBDEFB), 2f)
            box(54f, 40f, 12f, 10f, Color(0xFFBBDEFB), 2f)
        }
        Building.LIGHTHOUSE -> {
            oval(44f, 69f, 30f, 4f, Color(0xFF9E9E9E))
            poly(White, 34f, 68f, 54f, 68f, 50f, 16f, 38f, 16f)
            poly(Color(0xFFE85D4A), 36.5f, 36f, 51.5f, 36f, 52.2f, 46f, 35.8f, 46f)
            poly(Color(0xFFE85D4A), 35f, 56f, 53f, 56f, 53.8f, 66f, 34.2f, 66f)
            box(36f, 6f, 16f, 10f, Color(0xFFFFC83D), 2f)
            poly(Color(0xFFE85D4A), 34f, 7f, 44f, 0f, 54f, 7f)
            box(41f, 58f, 6f, 10f, Brown, 1f)
        }
        Building.PARK -> {
            box(14f, 40f, 4f, 22f, Brown)
            dot(16f, 36f, 14f, Color(0xFF3E9B4F))
            box(70f, 40f, 4f, 22f, Brown)
            dot(72f, 34f, 14f, Color(0xFF3E9B4F))
            line(44f, 56f, 40f, 30f, BInk, 1f)
            line(44f, 56f, 51f, 24f, BInk, 1f)
            line(44f, 56f, 59f, 33f, BInk, 1f)
            oval(40f, 22f, 8f, 10f, Color(0xFFE85D4A))
            oval(51f, 14f, 8f, 10f, Color(0xFFFFC83D))
            oval(59f, 25f, 8f, 10f, Blue)
            box(28f, 58f, 32f, 5f, Brown, 2f)
            box(30f, 63f, 3f, 8f, Brown)
            box(55f, 63f, 3f, 8f, Brown)
        }
    }
}
