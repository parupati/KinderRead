package app.kinderread.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kinderread.game.Pup

/**
 * A pup's face, drawn with simple shapes in the pup's own colours: floppy ears, a helmet in
 * their gear colour and a collar tag. Our own drawing, so no show artwork is copied.
 */
@Composable
fun PupFace(pup: Pup, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).semantics { contentDescription = pup.name },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(Modifier.fillMaxSize()) { drawPup(Color(pup.fur), Color(pup.ear), Color(pup.gear)) }
        Text(pup.tag, fontSize = (size.value * 0.16f).sp, modifier = Modifier)
    }
}

private fun DrawScope.drawPup(fur: Color, ear: Color, gear: Color) {
    val w = size.width
    val h = size.height
    val outline = Color.Black.copy(alpha = 0.18f)
    // Floppy ears, tilted out.
    listOf(-1f, 1f).forEach { side ->
        val cx = w * (0.5f + side * 0.33f)
        rotate(degrees = side * 18f, pivot = Offset(cx, h * 0.38f)) {
            drawOval(ear, topLeft = Offset(cx - w * 0.11f, h * 0.24f), size = Size(w * 0.22f, h * 0.42f))
        }
    }
    // Head.
    val head = Offset(w * 0.5f, h * 0.52f)
    val r = w * 0.33f
    drawCircle(fur, r, head)
    drawCircle(outline, r, head, style = Stroke(w * 0.012f))
    // Helmet in the pup's gear colour, with a little shine.
    drawArc(gear, 180f, 180f, useCenter = true, topLeft = Offset(head.x - r * 1.04f, head.y - r * 1.1f), size = Size(r * 2.08f, r * 1.4f))
    drawRoundRect(gear, topLeft = Offset(head.x - r * 1.08f, head.y - r * 0.44f), size = Size(r * 2.16f, r * 0.16f), cornerRadius = CornerRadius(r * 0.08f))
    drawOval(Color.White.copy(alpha = 0.4f), topLeft = Offset(head.x - r * 0.6f, head.y - r * 0.95f), size = Size(r * 0.5f, r * 0.22f))
    // Muzzle, nose, eyes and smile.
    drawOval(Color.White.copy(alpha = 0.75f), topLeft = Offset(head.x - r * 0.48f, head.y + r * 0.12f), size = Size(r * 0.96f, r * 0.66f))
    drawOval(Color(0xFF263238), topLeft = Offset(head.x - r * 0.17f, head.y + r * 0.14f), size = Size(r * 0.34f, r * 0.22f))
    listOf(-1f, 1f).forEach { side ->
        val eye = Offset(head.x + side * r * 0.4f, head.y - r * 0.08f)
        drawCircle(Color(0xFF263238), r * 0.13f, eye)
        drawCircle(Color.White, r * 0.045f, Offset(eye.x + r * 0.04f, eye.y - r * 0.05f))
    }
    drawArc(
        Color(0xFF263238), 20f, 140f, useCenter = false,
        topLeft = Offset(head.x - r * 0.22f, head.y + r * 0.22f), size = Size(r * 0.44f, r * 0.34f),
        style = Stroke(w * 0.02f),
    )
    // Collar in the gear colour; the tag emoji sits on it.
    drawRoundRect(gear, topLeft = Offset(head.x - r * 0.75f, head.y + r * 0.86f), size = Size(r * 1.5f, r * 0.24f), cornerRadius = CornerRadius(r * 0.12f))
}

/** Size used by small map markers; the pup house uses bigger faces. */
val PupFaceSmall = 56.dp
