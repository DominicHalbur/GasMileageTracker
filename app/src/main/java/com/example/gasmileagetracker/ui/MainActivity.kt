// app/src/main/java/com/example/gasmileagetracker/ui/MainActivity.kt
package com.example.gasmileagetracker.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.prefs.VehiclePrefs
import com.example.gasmileagetracker.ui.fillups.AddFillUpActivity
import com.example.gasmileagetracker.ui.fillups.LogActivity
import com.example.gasmileagetracker.ui.stats.StatsActivity
import com.example.gasmileagetracker.ui.theme.GasMileageComposeTheme
import com.example.gasmileagetracker.ui.vehicles.VehicleListActivity

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var db: AppDb

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Room DB and ensure a default vehicle exists (same behavior as before)
        db = Room.databaseBuilder(this, AppDb::class.java, "app.db").build()
        lifecycleScope.launch(Dispatchers.IO) {
            val vehicles = db.vehicleDao().list()
            if (vehicles.isEmpty()) {
                val id = db.vehicleDao().insert(Vehicle(name = "My Vehicle"))
                VehiclePrefs.setCurrent(this@MainActivity, id)
            }
        }

        setContent {
            GasMileageComposeTheme {
                MainMenuScreen(
                    onVehicles = { startActivity(Intent(this, VehicleListActivity::class.java)) },
                    onAddFillUp = { startActivity(Intent(this, AddFillUpActivity::class.java)) },
                    onViewLog = { startActivity(Intent(this, LogActivity::class.java)) },
                    onStats = { startActivity(Intent(this, StatsActivity::class.java)) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainMenuScreen(
    onVehicles: () -> Unit,
    onAddFillUp: () -> Unit,
    onViewLog: () -> Unit,
    onStats: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Gas Mileage Tracker") })
        }
    ) { innerPadding ->
        MenuButtons(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            onVehicles = onVehicles,
            onAddFillUp = onAddFillUp,
            onViewLog = onViewLog,
            onStats = onStats
        )
    }
}

@Composable
private fun MenuButtons(
    modifier: Modifier = Modifier,
    onVehicles: () -> Unit,
    onAddFillUp: () -> Unit,
    onViewLog: () -> Unit,
    onStats: () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ElevatedButton(onClick = onVehicles, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)) {
            Text("Vehicles", style = MaterialTheme.typography.titleMedium)
        }
        Button(onClick = onAddFillUp, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)) {
            Text("Add Fill-Up")
        }
        Button(onClick = onViewLog, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)) {
            Text("View Log")
        }
        Button(onClick = onStats, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)) {
            Text("Stats")
        }
    }
}

@Composable
private fun VehicleStats(){

}
