// data/model/FillUp.kt
package com.example.gasmileagetracker.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fillups",
    indices = [Index("vehicle_id")] // ✅ matches column name below
)
data class FillUp(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,

    @ColumnInfo(name = "vehicle_id")     // ✅ snake_case column
    val vehicleId: Long,

    @ColumnInfo(name = "odometer") val odometer: Double,
    @ColumnInfo(name = "gallons") val gallons: Double,
    @ColumnInfo(name = "price_per_gallon") val pricePerGallon: Double = 0.0,
    @ColumnInfo(name = "is_full_tank") val isFullTank: Boolean = true,
    @ColumnInfo(name = "is_initial") val isInitial: Boolean = false,
    @ColumnInfo(name = "timestamp_ms") val timestampMs: Long = System.currentTimeMillis()
)
