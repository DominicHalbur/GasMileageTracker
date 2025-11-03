package com.example.gasmileagetracker.ui.vehicles

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.ui.theme.GasMileageComposeTheme

class VehicleListActivity : ComponentActivity() {
    private lateinit var db: AppDb

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = Room.databaseBuilder(this, AppDb::class.java, "app.db").build()
        val vm = ViewModelProvider(this, VehicleListViewModel.factory(db.vehicleDao()))
            .get(VehicleListViewModel::class.java)

        setContent {
            GasMileageComposeTheme {
                VehicleListScreen(
                    viewModel = vm,
                    onAddVehicle = { startActivity(Intent(this, AddVehicleActivity::class.java)) },
                    onBack = { finish() },
                    onEdit = { id ->
                        startActivity(
                            Intent(this, EditVehicleActivity::class.java)
                                .putExtra(EditVehicleActivity.EXTRA_VEHICLE_ID, id)
                        )
                    }
                )
            }
        }
    }
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun VehicleListScreen(
        viewModel: VehicleListViewModel,
        onAddVehicle: () -> Unit,
        onBack: () -> Unit,
        onEdit: (Long) -> Unit           // <- new
    ) {
        val vehicles by viewModel.vehicles.collectAsState()

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Vehicles") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = onAddVehicle) {
                            Icon(Icons.Filled.Add, contentDescription = "Add vehicle")
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = onAddVehicle) {
                    Icon(Icons.Filled.Add, contentDescription = "Add vehicle")
                }
            }
        ) { inner ->
            if (vehicles.isEmpty()) {
                Text(
                    "No vehicles yet. Tap + to add one.",
                    style = typography.bodyLarge,
                    modifier = Modifier.padding(inner).padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.padding(inner),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    items(items = vehicles, key = { it.id }) { v ->
                        ListItem(
                            headlineContent = { Text(v.name) },
                            supportingContent = {
                                val sub = listOfNotNull(v.make, v.model, v.year?.toString()).joinToString(" • ")
                                if (sub.isNotBlank()) Text(sub)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEdit(v.id) }  // <- open editor
                        )
                        Divider()
                    }
                }
            }
        }
    }

}
