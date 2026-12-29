package com.nobi.launcher.gestures

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class Pt(val x: Float, val y: Float)

/** Matches a drawn stroke against a saved one. Lower score means more alike. */
object Shapes {
    private const val N = 48
    const val MATCH = 0.13f

    val LAT_NAMES = listOf("Line", "V", "Triangle", "Star")
    private val LAT = listOf(
        "10,50;90,50", "15,20;50,80;85,20", "50,12;90,82;10,82;50,12",
        "20,88;50,10;80,88;8,36;92,36;20,88",
    )

    fun lat(opens: Int): List<Pt> = decode(LAT[opens.coerceIn(0, LAT.lastIndex)])

    fun encode(p: List<Pt>) = p.joinToString(";") { "${it.x.roundToInt()},${it.y.roundToInt()}" }

    fun decode(s: String): List<Pt> = s.split(";").mapNotNull {
        val xy = it.split(",")
        val x = xy.getOrNull(0)?.toFloatOrNull()
        val y = xy.getOrNull(1)?.toFloatOrNull()
        if (x != null && y != null) Pt(x, y) else null
    }

    private fun dist(a: Pt, b: Pt) = hypot(a.x - b.x, a.y - b.y)

    fun length(p: List<Pt>) = p.zipWithNext { a, b -> dist(a, b) }.sum()

    private fun normalise(p: List<Pt>): List<Pt> {
        val step = length(p) / (N - 1)
        val out = mutableListOf(p.first())
        var prev = p.first()
        var acc = 0f
        for (q in p.drop(1)) {
            var l = dist(prev, q)
            while (step > 0 && l > 0 && acc + l >= step && out.size < N) {
                val t = (step - acc) / l
                prev = Pt(prev.x + (q.x - prev.x) * t, prev.y + (q.y - prev.y) * t)
                out += prev
                l = dist(prev, q)
                acc = 0f
            }
            acc += l
            prev = q
        }
        while (out.size < N) out += p.last()
        val size = max(1f, max(out.maxOf { it.x } - out.minOf { it.x }, out.maxOf { it.y } - out.minOf { it.y }))
        val mx = out.sumOf { it.x.toDouble() }.toFloat() / N
        val my = out.sumOf { it.y.toDouble() }.toFloat() / N
        return out.map { Pt((it.x - mx) / size, (it.y - my) / size) }
    }

    fun score(a: List<Pt>, b: List<Pt>): Float {
        if (a.size < 2 || b.size < 2) return 9f
        val x = normalise(a)
        val y = normalise(b)
        val shifts = if (dist(y.first(), y.last()) < 0.2f) N else 1
        var best = 9f
        for (dir in listOf(y, y.reversed())) {
            for (k in 0 until shifts) {
                var s = 0f
                for (i in 0 until N) s += dist(x[i], dir[(i + k) % N])
                best = min(best, s / N)
            }
        }
        return best
    }
}
