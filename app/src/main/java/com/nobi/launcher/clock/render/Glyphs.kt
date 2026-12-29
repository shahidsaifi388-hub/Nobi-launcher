package com.nobi.launcher.clock.render

/** Digits as line strokes on a box 4 wide and 7 tall. */
object Glyphs {
    private fun strokes(s: String): List<List<Pair<Float, Float>>> = s.split("/").map { line ->
        line.trim().split(" ").map { p ->
            val (x, y) = p.split(",")
            x.toFloat() to y.toFloat()
        }
    }

    val geometric = mapOf(
        '0' to strokes("1,0 3,0 4,1 4,6 3,7 1,7 0,6 0,1 1,0"),
        '1' to strokes("0.8,1.4 2.4,0 2.4,7"),
        '2' to strokes("0,1.2 1,0 3,0 4,1 4,2.5 0,7 4,7"),
        '3' to strokes("0,0 4,0 1.8,3 3,3 4,4 4,6 3,7 1,7 0,6"),
        '4' to strokes("3,7 3,0 0,5 4,5"),
        '5' to strokes("4,0 0,0 0,3 3,3 4,4 4,6 3,7 0,7"),
        '6' to strokes("3.4,0 0,3.8 0,6 1,7 3,7 4,6 4,4.5 3,3.5 0.4,3.5"),
        '7' to strokes("0,0 4,0 1.2,7"),
        '8' to strokes("1,0 3,0 4,1 4,2.5 3,3.5 1,3.5 0,2.5 0,1 1,0/1,3.5 0,4.5 0,6 1,7 3,7 4,6 4,4.5 3,3.5"),
        '9' to strokes("3.6,3.5 1,3.5 0,2.5 0,1 1,0 3,0 4,1 4,3.2 0.6,7"),
    )

    private val segmentLines = mapOf(
        'a' to "0.5,0 3.5,0", 'b' to "4,0.5 4,3.1", 'c' to "4,3.9 4,6.5", 'd' to "0.5,7 3.5,7",
        'e' to "0,3.9 0,6.5", 'f' to "0,0.5 0,3.1", 'g' to "0.5,3.5 3.5,3.5",
    )
    private val segmentsOn = listOf("abcdef", "bc", "abged", "abgcd", "fgbc", "afgcd", "afgedc", "abc", "abcdefg", "abcfgd")

    val segment = segmentsOn.withIndex().associate { (i, on) ->
        '0' + i to on.map { strokes(segmentLines.getValue(it)).first() }
    }

    /** 3 by 5 dot pattern used by the grid style. */
    val dots = mapOf(
        '0' to "111101101101111", '1' to "010110010010111", '2' to "111001111100111",
        '3' to "111001111001111", '4' to "101101111001001", '5' to "111100111001111",
        '6' to "111100111101111", '7' to "111001001001001", '8' to "111101111101111",
        '9' to "111101111001111",
    )
}
