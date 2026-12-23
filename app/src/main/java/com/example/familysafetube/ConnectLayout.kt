package com.example.familysafetube

/**
 * Where the tiles of a matching board sit: two columns with room between them for the lines.
 * All numbers are in dp from the top left of the board. Pure and unit-tested.
 */
data class ConnectLayout(val side: Float, val leftX: Float, val rightX: Float, val top: Float, val gap: Float, val rows: Int) {
    fun x(column: MatchSide): Float = if (column == MatchSide.LEFT) leftX else rightX
    fun y(row: Int): Float = top + row * (side + gap)

    /** The tile under a point, as (column, row), or null. */
    fun tileAt(px: Float, py: Float): Pair<MatchSide, Int>? {
        for (column in MatchSide.values()) {
            if (px < x(column) || px > x(column) + side) continue
            for (row in 0 until rows) if (py >= y(row) && py <= y(row) + side) return column to row
        }
        return null
    }

    companion object {
        private const val GAP = 12f
        private const val MIN_MIDDLE = 72f
        private const val MIDDLE_SHARE = 0.24f
        private const val MAX_SIDE = 240f
        private const val MIN_SIDE = 48f

        fun of(width: Float, height: Float, rows: Int): ConnectLayout {
            val n = rows.coerceAtLeast(1)
            val minMiddle = maxOf(MIN_MIDDLE, width * MIDDLE_SHARE)
            val side = minOf((width - minMiddle) / 2, (height - GAP * (n - 1)) / n, MAX_SIDE).coerceAtLeast(MIN_SIDE)
            // on wide screens keep the two columns close enough for a small finger to join them
            val middle = (width - 2 * side).coerceAtMost(maxOf(minMiddle, side * 1.4f))
            val leftX = (width - 2 * side - middle) / 2
            val top = ((height - (n * side + (n - 1) * GAP)) / 2).coerceAtLeast(0f)
            return ConnectLayout(side, leftX, leftX + side + middle, top, GAP, n)
        }
    }
}
