// data/db/dao/FillUpDao.kt
package com.example.gasmileagetracker.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.gasmileagetracker.data.model.FillUp

@Dao
interface FillUpDao {
    @Insert
    suspend fun insert(fillUp: FillUp): Long

    @Query("SELECT * FROM fillups WHERE vehicle_id = :vehicleId ORDER BY id ASC")
    suspend fun listForVehicle(vehicleId: Long): List<FillUp>

    @Query("SELECT * FROM fillups WHERE vehicle_id = :vehicleId ORDER BY timestamp_ms DESC, id DESC")
    suspend fun getAllByVehicle(vehicleId: Long): List<FillUp>

    @Query("SELECT odometer FROM fillups WHERE vehicle_id = :vehicleId ORDER BY odometer DESC LIMIT 1")
    suspend fun lastOdometer(vehicleId: Long): Double?
}
