package com.example.gasmileagetracker.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.gasmileagetracker.R
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.notifications.DailyMileageScheduler
import com.example.gasmileagetracker.notifications.NotificationHelper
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
    val context = this  // Activity context OUTSIDE compose
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = Room.databaseBuilder(applicationContext, AppDb::class.java, "app.db")
            .fallbackToDestructiveMigration()
            .build()
        NotificationHelper.createChannels(this)

        DailyMileageScheduler.scheduleDailyMileage(this, hourOfDay = 20)

        lifecycleScope.launch(Dispatchers.IO) {
            val vehicles = db.vehicleDao().list()
            if (vehicles.isEmpty()) {
                val id = db.vehicleDao().insert(Vehicle(name = "My Vehicle"))
                VehiclePrefs.setCurrent(this@MainActivity, id)
            }
        }

        setContent {
            GasMileageComposeTheme {
                // 🔹 Full-screen background image
                Box(modifier = Modifier.fillMaxSize()) {

                    Image(
                        painter = painterResource(R.drawable.chingphotography), // TODO: put your image in res/drawable
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // 🔹 Foreground UI on top of the background
                    RequestNotificationPermissionOnce()



                    MainMenuScreen(
                        onVehicles = { startActivity(Intent(context, VehicleListActivity::class.java)) },
                        onAddFillUp = { startActivity(Intent(context, AddFillUpActivity::class.java)) },
                        onViewLog = { startActivity(Intent(context, LogActivity::class.java)) },
                        onStats = { startActivity(Intent(context, StatsActivity::class.java)) }

                    )
                }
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
    Image(
        painter = painterResource(R.drawable.chingphotography),
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ElevatedButton(
            onClick = onVehicles,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("Vehicles", style = MaterialTheme.typography.titleMedium)
        }
        Button(
            onClick = onAddFillUp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("Add Fill-Up")
        }
        Button(
            onClick = onViewLog,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("View Log")
        }
        Button(
            onClick = onStats,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text("Stats")
        }
    }
}

@Composable
private fun VehicleStats() {
    // TODO: implement later
}

@Composable
fun RequestNotificationPermissionOnce() {
    val context = LocalContext.current

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permission = Manifest.permission.POST_NOTIFICATIONS

        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (!granted) {
                Toast.makeText(
                    context,
                    "Notifications disabled — mileage summaries will not appear.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        LaunchedEffect(Unit) {
            if (ContextCompat.checkSelfPermission(context, permission)
                != PackageManager.PERMISSION_GRANTED
            ) {
                launcher.launch(permission)
            }
        }
    }
}
