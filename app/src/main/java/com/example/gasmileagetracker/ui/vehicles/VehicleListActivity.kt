package com.example.gasmileagetracker.ui.vehicles

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.gasmileagetracker.R
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.ui.theme.GasMileageComposeTheme

class VehicleListActivity : ComponentActivity() {
    private lateinit var db: AppDb

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = Room.databaseBuilder(applicationContext, AppDb::class.java, "app.db")
            .fallbackToDestructiveMigration()
            .build()

        val vm = ViewModelProvider(this, VehicleListViewModel.factory(db.vehicleDao()))
            .get(VehicleListViewModel::class.java)

        setContent {
            GasMileageComposeTheme {

                VehicleListScreen(
                    viewModel = vm,
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleListScreen(
    viewModel: VehicleListViewModel,
    onBack: () -> Unit
) {
    val vehicles by viewModel.vehicles.collectAsState()
    val context = LocalContext.current

    // 🔹 Full-screen background container
    Box(modifier = Modifier.fillMaxSize()) {

        // 🔹 Background Image
        Image(
            painter = painterResource(R.drawable.cubes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 🔹 Semi-transparent overlay (optional, improves text readability)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
        )

        // 🔹 Foreground UI
        Scaffold(
            containerColor = Color.Transparent, // IMPORTANT → shows the background image
            topBar = {
                TopAppBar(
                    title = { Text("Vehicles") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        context.startActivity(
                            Intent(context, AddVehicleActivity::class.java)
                        )
                    }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add vehicle")
                }
            }
        ) { innerPadding ->

            if (vehicles.isEmpty()) {
                Text(
                    "No vehicles yet. Tap + to add one.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,                           // better on darkened bg
                    modifier = Modifier
                        .padding(innerPadding)
                        .padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.padding(innerPadding),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    items(vehicles, key = { it.id }) { v ->
                        VehicleRow(
                            vehicle = v,
                            onClick = {
                                context.startActivity(
                                    Intent(context, EditVehicleActivity::class.java)
                                        .putExtra(EditVehicleActivity.EXTRA_VEHICLE_ID, v.id)
                                )
                            }
                        )
                        Divider(
                            color = Color.White.copy(alpha = 0.4f), // looks nicer over bg
                            thickness = 1.dp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single vehicle row with optional photo background.
 */
@Composable
fun VehicleRow(
    vehicle: Vehicle,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    // Try to load bitmap from stored photoUri (if any)
    val bitmap = remember(vehicle.photoUri) {
        vehicle.photoUri?.let { uriString ->
            runCatching {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable(onClick = onClick)
    ) {
        // Background photo
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = vehicle.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            // Dark overlay for readability
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.35f))
            )
        }

        Column(
            modifier = Modifier
                .padding(12.dp)
                .align(Alignment.BottomStart)
        ) {
            Text(
                text = vehicle.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val sub = listOfNotNull(
                vehicle.make,
                vehicle.model,
                vehicle.year?.toString()
            ).joinToString(" • ")

            if (sub.isNotBlank()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Black
                )
            }
        }
    }
}
