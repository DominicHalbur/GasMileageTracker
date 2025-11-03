package com.example.gasmileagetracker.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Represents a single vehicle tracked by the app.
 */
@Entity(
    tableName = "vehicles",
    indices = [Index(value = ["name"], unique = true)]
)
data class Vehicle(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val name: String,                 // e.g. "Civic", "F-150 (Work)"
    val make: String? = null,
    val model: String? = null,
    val year: Int? = null,
    val tankSizeGallons: Double? = null,   // optional (helps validation)
    val fuelType: String? = null           // e.g. "Regular", "Diesel"
)
