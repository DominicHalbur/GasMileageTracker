package com.example.gasmileagetracker.mpg

import com.example.gasmileagetracker.data.model.FillUp


data class MpgSegment(val startOdo: Double, val endOdo: Double, val gallons: Double, val mpg: Double)


object MpgCalculator {
    fun computeSegments(fillups: List<FillUp>): List<MpgSegment> {
        val fs = fillups.sortedBy { it.odometer }
        val out = mutableListOf<MpgSegment>()
        var pendingGallons = 0.0
        var lastFullOdo: Double? = null


        for (f in fs) {
            pendingGallons += f.gallons
            if (f.isFullTank) {
                if (lastFullOdo != null) {
                    val miles = f.odometer - lastFullOdo!!
                    if (miles > 0 && pendingGallons > 0) {
                        out += MpgSegment(lastFullOdo!!, f.odometer, pendingGallons, miles / pendingGallons)
                    }
                }
                lastFullOdo = f.odometer
                pendingGallons = 0.0
            }
        }
        return out
    }


    fun lifetimeMpg(segments: List<MpgSegment>): Double? =
        segments.takeIf { it.isNotEmpty() }?.let {
            val miles = it.sumOf { s -> s.endOdo - s.startOdo }
            val gallons = it.sumOf { s -> s.gallons }
            if (gallons > 0) miles / gallons else null
        }
}