package com.example.gasmileagetracker.ui.stats

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.gasmileagetracker.R
import com.example.gasmileagetracker.data.model.Vehicle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    loadInitial: suspend () -> StatsInitialData,
    loadStats: suspend (Long) -> StatsValues,
    onVehicleSelected: (Long) -> Unit,
    onBack: () -> Unit
) {
    // Load initial data
    val initial by produceState<StatsInitialData?>(initialValue = null) {
        value = loadInitial()
    }

    Box(modifier = Modifier.fillMaxSize()) {

        Image(
            painter = painterResource(R.drawable.elegant),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
        )

        // ---------- LOADING SCREEN ----------
        if (initial == null) {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("Stats") },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                    )
                }
            ) { inner ->
                Box(
                    modifier = Modifier
                        .padding(inner)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            return
        }

        // ---------- CONTENT SCREEN ----------
        val init = initial!!
        var expanded by remember { mutableStateOf(false) }
        var selectedId by remember { mutableStateOf(init.selectedVehicleId) }

        var stats by remember { mutableStateOf<StatsValues?>(null) }

        // Load stats when selected vehicle changes
        LaunchedEffect(selectedId) {
            stats = loadStats(selectedId)
        }

        Scaffold(
            containerColor = Color.Transparent, // IMPORTANT → show background
            topBar = {
                TopAppBar(
                    title = { Text("Stats") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                )
            }
        ) { inner ->
            Column(
                modifier = Modifier
                    .padding(inner)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // Vehicle Picker
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    val currentName =
                        init.vehicles.firstOrNull { it.id == selectedId }?.name.orEmpty()

                    OutlinedTextField(
                        value = currentName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Vehicle", color = Color.White) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        Modifier.background(Color.White)
                    ) {
                        init.vehicles.forEach { v: Vehicle ->
                            DropdownMenuItem(
                                text = { Text(v.name) },
                                onClick = {
                                    expanded = false
                                    selectedId = v.id
                                    onVehicleSelected(v.id)
                                }
                            )
                        }
                    }
                }

                // Stats Card
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Lifetime stats")

                        val s = stats

                        val mpgText = s?.lifetimeMpg?.let { "%.2f MPG".format(it) }
                            ?: "Need ≥ 2 full fill-ups"

                        val milesText = s?.totalMiles?.takeIf { it > 0 }?.let { "%.0f mi".format(it) }
                            ?: "—"

                        val totalCostText = s?.totalCost?.takeIf { it > 0 }?.let { "$%.2f".format(it) }
                            ?: "—"

                        val costPerMileText =
                            s?.costPerMile?.takeIf { it > 0 }?.let { "$%.3f/mi".format(it) }
                                ?: "Not enough data"

                        Text(text = "Lifetime MPG: $mpgText")
                        Text(text = "Total miles tracked: $milesText")
                        Text(text = "Total fuel cost: $totalCostText")
                        Text(text = "Cost per mile: $costPerMileText")
                    }
                }
            }
        }
    }
}
