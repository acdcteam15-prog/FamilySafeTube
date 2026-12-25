package com.example.familysafetube

/** The best way to lay [count] equal square tiles out in a space: as big as possible. Pure and unit-tested. */
data class GridFit(val columns: Int, val side: Float) {
    companion object {
        fun of(count: Int, width: Float, height: Float, gap: Float, maxSide: Float = 260f): GridFit {
            val n = count.coerceAtLeast(1)
            var best = GridFit(1, 0f)
            for (columns in 1..n) {
                val rows = (n + columns - 1) / columns
                val side = minOf((width - gap * (columns - 1)) / columns, (height - gap * (rows - 1)) / rows)
                // the same size with fewer empty places is nicer: only a really bigger tile wins
                if (side > best.side + 0.5f) best = GridFit(columns, side)
            }
            return best.copy(side = best.side.coerceIn(1f, maxSide))
        }
    }
}
