package com.example.gasmileagetracker.data.db.dao

import androidx.room.*
import com.example.gasmileagetracker.data.model.Vehicle
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Insert
    suspend fun insert(v: Vehicle): Long

    @Update
    suspend fun update(v: Vehicle)

    @Delete
    suspend fun delete(v: Vehicle)

    // existing suspend list()
    @Query("SELECT * FROM vehicles ORDER BY name")
    suspend fun list(): List<Vehicle>

    // ✅ new Flow-based query for real-time updates
    @Query("SELECT * FROM vehicles ORDER BY name")
    fun observeAll(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun get(id: Long): Vehicle?
}
