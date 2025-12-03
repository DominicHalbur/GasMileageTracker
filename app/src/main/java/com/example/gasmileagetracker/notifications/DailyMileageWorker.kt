package com.example.gasmileagetracker.notifications

import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.FillUp
import com.example.gasmileagetracker.data.model.Vehicle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DailyMileageWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val db = withContext(Dispatchers.IO) {
                Room.databaseBuilder(
                    applicationContext,
                    AppDb::class.java,
                    "app.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
            }

            val vehicles = withContext(Dispatchers.IO) {
                db.vehicleDao().getAll()
            }

            if (vehicles.isEmpty()) {
                return Result.success()
            }

            withContext(Dispatchers.IO) {
                for (vehicle in vehicles) {
                    val message = buildMileageMessageForVehicle(db, vehicle)
                    NotificationHelper.showVehicleMileageNotification(
                        context = applicationContext,
                        vehicleId = vehicle.id,
                        vehicleName = vehicle.name,
                        message = message
                    )
                }
            }

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    /**
     * Build the text for one vehicle's notification using its recent fill-ups.
     */
    private suspend fun buildMileageMessageForVehicle(
        db: AppDb,
        vehicle: Vehicle
    ): String {
        // Grab recent fill-ups (last 10 by time)
        val recentFillUps = db.fillUpDao()
            .getRecentForVehicle(vehicle.id, limit = 10)
            .sortedBy { it.odometer } // sort by miles so segments make sense

        if (recentFillUps.size < 2) {
            return "${vehicle.name}: Not enough data yet. Add a few full-tank fill-ups."
        }

        val segments = calculateMpgSegments(recentFillUps)

        if (segments.isEmpty()) {
            return "${vehicle.name}: Not enough full-tank data to compute MPG."
        }

        val lastSegment = segments.last()
        val recentSegments = segments.takeLast(3)
        val recentAvgMpg = recentSegments.map { it.mpg }.average()

        val lastMpgStr = "%.1f".format(lastSegment.mpg)
        val avgMpgStr = "%.1f".format(recentAvgMpg)
        val count = recentSegments.size

        return "${vehicle.name}: last fill-up $lastMpgStr MPG • " +
                "avg over last $count fills: $avgMpgStr MPG."
    }

    // A segment between two full-tank fill-ups
    private data class MpgSegment(
        val from: FillUp,
        val to: FillUp,
        val mpg: Double
    )

    /**
     * Standard full-tank MPG calculation:
     *  - Walk fill-ups by odometer
     *  - Keep track of last full-tank fill-up (often with isInitial = true)
     *  - For each later full-tank fill-up (isFullTank && !isInitial):
     *      mpg = (current.odometer - previousFull.odometer) / current.gallons
     */
    private fun calculateMpgSegments(fillUps: List<FillUp>): List<MpgSegment> {
        val sorted = fillUps.sortedBy { it.odometer }
        val segments = mutableListOf<MpgSegment>()

        var previousFull: FillUp? = null

        for (f in sorted) {
            // If it's the very first "baseline" fill, just mark it
            if (f.isFullTank && f.isInitial) {
                previousFull = f
                continue
            }

            // Only compute MPG when we hit a full tank
            if (f.isFullTank && !f.isInitial) {
                val start = previousFull
                if (start != null) {
                    val distance = f.odometer - start.odometer
                    if (distance > 0 && f.gallons > 0) {
                        val mpg = distance / f.gallons
                        segments += MpgSegment(start, f, mpg)
                    }
                }
                // This full tank becomes the new baseline for the next segment
                previousFull = f
            }
        }

        return segments
    }
}
