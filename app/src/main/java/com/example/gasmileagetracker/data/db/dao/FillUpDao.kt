package com.example.gasmileagetracker.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.gasmileagetracker.data.model.FillUp

@Dao
interface FillUpDao {

    @Insert
    suspend fun insert(fillUp: FillUp): Long

    @Query("SELECT * FROM fillups WHERE vehicle_id = :vehicleId ORDER BY odometer")
    suspend fun listForVehicle(vehicleId: Long): List<FillUp>

    @Query("SELECT * FROM fillups WHERE vehicle_id = :vehicleId ORDER BY timestamp_ms")
    suspend fun getAllByVehicle(vehicleId: Long): List<FillUp>

    @Query("SELECT MAX(odometer) FROM fillups WHERE vehicle_id = :vehicleId")
    suspend fun lastOdometer(vehicleId: Long): Double?

    @Query("DELETE FROM fillups WHERE vehicle_id = :vehicleId")
    suspend fun deleteForVehicle(vehicleId: Long)

    @Query("SELECT * FROM fillups WHERE vehicle_id = :vehicleId ORDER BY timestamp_ms DESC LIMIT 1")
    suspend fun getLastForVehicle(vehicleId: Long): FillUp?

    @Query("SELECT * FROM fillups WHERE vehicle_id = :vehicleId ORDER BY timestamp_ms DESC LIMIT :limit")
    suspend fun getRecentForVehicle(vehicleId: Long, limit: Int): List<FillUp>
}
