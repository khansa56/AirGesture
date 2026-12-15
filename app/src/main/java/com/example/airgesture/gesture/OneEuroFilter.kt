package com.example.airgesture.gesture

import kotlin.math.PI
import kotlin.math.abs

class OneEuroFilter(
    var minCutoff: Double = 1.5,
    var beta: Double = 8.0,
    private val dCutoff: Double = 1.0,
) {
    private var xPrev: Double? = null
    private var dxPrev = 0.0
    private var tPrev = 0L

    private fun alpha(cutoff: Double, dt: Double): Double {
        val tau = 1.0 / (2 * PI * cutoff)
        return 1.0 / (1.0 + tau / dt)
    }

    fun filter(x: Double, tMs: Long): Double {
        val prev = xPrev
        if (prev == null) {
            xPrev = x
            tPrev = tMs
            return x
        }
        val dt = (tMs - tPrev).coerceAtLeast(1) / 1000.0
        tPrev = tMs
        val dx = (x - prev) / dt
        val aD = alpha(dCutoff, dt)
        dxPrev = aD * dx + (1 - aD) * dxPrev
        val cutoff = minCutoff + beta * abs(dxPrev)
        val a = alpha(cutoff, dt)
        val result = a * x + (1 - a) * prev
        xPrev = result
        return result
    }

    fun reset() {
        xPrev = null
        dxPrev = 0.0
    }
}