package app.kinderread.game

/** A power-up mission being played: trace each letter in turn. Immutable. */
data class TraceRun(
    val mission: Mission,
    val index: Int = 0,
    /** How neatly each finished letter was traced, 0..1. */
    val accuracies: List<Float> = emptyList(),
) {
    val letters: List<String> get() = mission.letters
    val finished: Boolean get() = index >= letters.size
    val current: String? get() = letters.getOrNull(index)
    val progress: Float get() = index.toFloat() / letters.size

    /** Neat tracing earns more stars. Every finished mission earns at least one. */
    val stars: Int get() {
        val avg = if (accuracies.isEmpty()) 0f else accuracies.average().toFloat()
        return when {
            avg >= 0.92f -> 3
            avg >= 0.85f -> 2
            else -> 1
        }
    }

    fun complete(accuracy: Float): TraceRun =
        if (finished) this else copy(index = index + 1, accuracies = accuracies + accuracy)
}

/**
 * A letter drawn on a small grid: true where the letter's ink is.
 * The grid is much coarser than the screen, which keeps grading fast and forgiving.
 */
class GlyphMask(val width: Int, val height: Int, val ink: BooleanArray) {
    init { require(ink.size == width * height) }
    operator fun get(x: Int, y: Int) = x in 0 until width && y in 0 until height && ink[y * width + x]
    val inkCount: Int get() = ink.count { it }
}

/** A point of the child's finger, in grid cells. */
data class GridPoint(val x: Float, val y: Float)

data class TraceScore(val coverage: Float, val accuracy: Float) {
    val passed: Boolean get() = coverage >= MIN_COVERAGE && accuracy >= MIN_ACCURACY

    companion object {
        const val MIN_COVERAGE = 0.7f
        const val MIN_ACCURACY = 0.8f
        val NONE = TraceScore(0f, 1f)
    }
}

/**
 * Grades a tracing: how much of the letter the finger went over ([TraceScore.coverage]),
 * and how much of the finger's path stayed on the letter ([TraceScore.accuracy]).
 * Scribbling over the whole box covers the letter but scores low accuracy, so it doesn't pass.
 */
object TraceGrader {

    /** How far (in cells) from the finger the letter counts as covered: about half a finger. */
    const val FINGER_REACH = 4f
    /** How far (in cells) off the letter a point may be and still count as on it. */
    const val ON_LETTER_REACH = 3f

    fun score(mask: GlyphMask, strokes: List<List<GridPoint>>): TraceScore {
        val samples = strokes.flatMap { resample(it) }
        if (samples.isEmpty() || mask.inkCount == 0) return TraceScore.NONE

        val touched = BooleanArray(mask.width * mask.height)
        samples.forEach { p -> stamp(touched, mask.width, mask.height, p, FINGER_REACH) }
        var covered = 0
        for (i in mask.ink.indices) if (mask.ink[i] && touched[i]) covered++

        val near = dilate(mask, ON_LETTER_REACH)
        val onLetter = samples.count { p ->
            val x = p.x.toInt()
            val y = p.y.toInt()
            x in 0 until mask.width && y in 0 until mask.height && near[y * mask.width + x]
        }
        return TraceScore(covered.toFloat() / mask.inkCount, onLetter.toFloat() / samples.size)
    }

    /** Fills in points every half cell, so a fast swipe doesn't leave gaps. A tap is one point. */
    internal fun resample(stroke: List<GridPoint>): List<GridPoint> {
        if (stroke.size <= 1) return stroke
        val out = mutableListOf(stroke.first())
        for (i in 1 until stroke.size) {
            val a = stroke[i - 1]
            val b = stroke[i]
            val dist = kotlin.math.hypot(b.x - a.x, b.y - a.y)
            val steps = kotlin.math.max(1, (dist / 0.5f).toInt())
            for (s in 1..steps) {
                val t = s.toFloat() / steps
                out += GridPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            }
        }
        return out
    }

    private fun stamp(grid: BooleanArray, w: Int, h: Int, p: GridPoint, r: Float) {
        val r2 = r * r
        for (y in (p.y - r).toInt()..(p.y + r).toInt()) {
            if (y !in 0 until h) continue
            for (x in (p.x - r).toInt()..(p.x + r).toInt()) {
                if (x !in 0 until w) continue
                val dx = x + 0.5f - p.x
                val dy = y + 0.5f - p.y
                if (dx * dx + dy * dy <= r2) grid[y * w + x] = true
            }
        }
    }

    private fun dilate(mask: GlyphMask, r: Float): BooleanArray {
        val out = BooleanArray(mask.width * mask.height)
        for (y in 0 until mask.height) for (x in 0 until mask.width) {
            if (mask[x, y]) stamp(out, mask.width, mask.height, GridPoint(x + 0.5f, y + 0.5f), r)
        }
        return out
    }
}
