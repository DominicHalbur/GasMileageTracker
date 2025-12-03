package com.example.gasmileagetracker.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vehicles",
    indices = [Index(value = ["name"], unique = true)]
)
data class Vehicle(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "make")
    val make: String? = null,

    @ColumnInfo(name = "model")
    val model: String? = null,

    @ColumnInfo(name = "year")
    val year: Int? = null,

    @ColumnInfo(name = "tank_size_gallons")
    val tankSizeGallons: Double? = null,

    @ColumnInfo(name = "fuel_type")
    val fuelType: String? = null,

    @ColumnInfo(name = "photo_uri")
    val photoUri: String? = null
)
