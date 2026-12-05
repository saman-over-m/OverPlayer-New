package com.overplayer.app

import kotlin.math.ln

/** Maps the 31-point graphic EQ curve onto the actual center frequencies exposed by Android. */
object EqualizerMapping {
    val graphicFrequenciesHz = doubleArrayOf(
        25.0,31.0,40.0,50.0,63.0,80.0,100.0,125.0,160.0,200.0,250.0,315.0,400.0,500.0,630.0,
        800.0,1000.0,1250.0,1600.0,2000.0,2500.0,3150.0,4000.0,5000.0,6300.0,8000.0,10000.0,12500.0,16000.0,20000.0,22000.0
    )

    fun mapToHardwareBands(valuesDb: List<Float>, centerFrequenciesMilliHz: List<Int>): List<Float> {
        if (centerFrequenciesMilliHz.isEmpty()) return emptyList()
        if (valuesDb.size != graphicFrequenciesHz.size) return List(centerFrequenciesMilliHz.size) { 0f }
        val points = graphicFrequenciesHz.indices.map { graphicFrequenciesHz[it] to valuesDb[it] }
        return centerFrequenciesMilliHz.map { milliHz ->
            val hz = (milliHz / 1000.0).coerceAtLeast(graphicFrequenciesHz.first())
            when {
                hz <= points.first().first -> points.first().second
                hz >= points.last().first -> points.last().second
                else -> {
                    val upper = points.indexOfFirst { it.first >= hz }.coerceAtLeast(1)
                    val (f0, v0) = points[upper - 1]
                    val (f1, v1) = points[upper]
                    val t = ((ln(hz) - ln(f0)) / (ln(f1) - ln(f0))).toFloat()
                    v0 + (v1 - v0) * t
                }
            }
        }
    }
}
