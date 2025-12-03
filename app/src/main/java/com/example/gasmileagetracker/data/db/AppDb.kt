package com.example.gasmileagetracker.data.db


import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.gasmileagetracker.data.db.dao.FillUpDao
import com.example.gasmileagetracker.data.db.dao.VehicleDao
import com.example.gasmileagetracker.data.model.FillUp
import com.example.gasmileagetracker.data.model.Vehicle

@Database(
    entities = [Vehicle::class, FillUp::class],
    version = 3,
    exportSchema = false
)
abstract class AppDb : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun fillUpDao(): FillUpDao
}