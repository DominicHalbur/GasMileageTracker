package com.example.gasmileagetracker.mpg

import com.example.gasmileagetracker.data.model.FillUp

data class MpgSegment(
    val startOdo: Double,
    val endOdo: Double,
    val gallons: Double,
    val mpg: Double,
    val cost: Double
)

object MpgCalculator {

    fun computeSegments(fillups: List<FillUp>): List<MpgSegment> {
        val fs = fillups.sortedBy { it.odometer }
        val out = mutableListOf<MpgSegment>()

        var pendingGallons = 0.0
        var pendingCost = 0.0
        var lastFullOdo: Double? = null

        for (f in fs) {
            pendingGallons += f.gallons
            pendingCost += f.gallons * f.pricePerGallon

            if (f.isFullTank) {
                if (lastFullOdo != null) {
                    val miles = f.odometer - lastFullOdo!!
                    if (miles > 0 && pendingGallons > 0) {
                        out += MpgSegment(
                            startOdo = lastFullOdo!!,
                            endOdo = f.odometer,
                            gallons = pendingGallons,
                            mpg = miles / pendingGallons,
                            cost = pendingCost
                        )
                    }
                }
                lastFullOdo = f.odometer
                pendingGallons = 0.0
                pendingCost = 0.0
            }
        }
        return out
    }

    fun lifetimeMpg(segments: List<MpgSegment>): Double? {
        if (segments.isEmpty()) return null
        val miles = segments.sumOf { it.endOdo - it.startOdo }
        val gallons = segments.sumOf { it.gallons }
        return if (gallons > 0) miles / gallons else null
    }

    fun costPerMile(segments: List<MpgSegment>): Double? {
        if (segments.isEmpty()) return null
        val miles = segments.sumOf { it.endOdo - it.startOdo }
        val cost = segments.sumOf { it.cost }
        return if (miles > 0) cost / miles else null
    }
}
