package com.example.gasmileagetracker.ui.stats

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.mpg.MpgCalculator
import com.example.gasmileagetracker.mpg.MpgSegment
import com.example.gasmileagetracker.prefs.VehiclePrefs
import com.example.gasmileagetracker.ui.theme.GasMileageComposeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StatsActivity : ComponentActivity() {

    private lateinit var db: AppDb

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = Room.databaseBuilder(applicationContext, AppDb::class.java, "app.db")
            .fallbackToDestructiveMigration()
            .build()

        setContent {
            GasMileageComposeTheme {
                StatsScreen(
                    loadInitial = {
                        withContext(Dispatchers.IO) {
                            var vehicles = db.vehicleDao().list()
                            if (vehicles.isEmpty()) {
                                val newId = db.vehicleDao().insert(Vehicle(name = "My Vehicle"))
                                VehiclePrefs.setCurrent(this@StatsActivity, newId)
                                vehicles = db.vehicleDao().list()
                            }

                            val currentPref = VehiclePrefs.currentFlow(this@StatsActivity).firstOrNull()
                            val selectedId = currentPref?.takeIf { id -> vehicles.any { it.id == id } }
                                ?: vehicles.first().id

                            StatsInitialData(
                                vehicles = vehicles,
                                selectedVehicleId = selectedId
                            )
                        }
                    },
                    loadStats = { vehicleId ->
                        withContext(Dispatchers.IO) {
                            val fillups = db.fillUpDao().getAllByVehicle(vehicleId)
                            val segments = MpgCalculator.computeSegments(fillups)
                            computeStats(segments)
                        }
                    },
                    onVehicleSelected = { vehicleId ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            VehiclePrefs.setCurrent(this@StatsActivity, vehicleId)
                        }
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun computeStats(segments: List<MpgSegment>): StatsValues {
        val lifetimeMpg = MpgCalculator.lifetimeMpg(segments)
        val costPerMile = MpgCalculator.costPerMile(segments)

        val totalMiles = segments.sumOf { it.endOdo - it.startOdo }
        val totalCost = segments.sumOf { it.cost }

        return StatsValues(
            lifetimeMpg = lifetimeMpg,
            costPerMile = costPerMile,
            totalMiles = totalMiles,
            totalCost = totalCost
        )
    }

}

data class StatsInitialData(
    val vehicles: List<Vehicle>,
    val selectedVehicleId: Long
)

data class StatsValues(
    val lifetimeMpg: Double?,
    val costPerMile: Double?,
    val totalMiles: Double,
    val totalCost: Double
)

