package com.example.gasmileagetracker.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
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

    @Query("SELECT * FROM vehicles ORDER BY name")
    suspend fun list(): List<Vehicle>

    @Query("SELECT * FROM vehicles ORDER BY name")
    fun observeAll(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun get(id: Long): Vehicle?

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM vehicles")
    suspend fun getAll(): List<Vehicle>
}
