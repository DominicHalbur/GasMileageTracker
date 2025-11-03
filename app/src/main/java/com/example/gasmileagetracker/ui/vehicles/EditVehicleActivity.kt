// app/src/main/java/com/example/gasmileagetracker/ui/vehicles/EditVehicleActivity.kt
package com.example.gasmileagetracker.ui.vehicles

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.ui.theme.GasMileageComposeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditVehicleActivity : ComponentActivity() {

    companion object {
        const val EXTRA_VEHICLE_ID = "vehicle_id"
    }

    private lateinit var db: AppDb

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val vehicleId = intent.getLongExtra(EXTRA_VEHICLE_ID, -1L)
        if (vehicleId <= 0L) {
            finish()
            return
        }

        db = Room.databaseBuilder(this, AppDb::class.java, "app.db").build()

        setContent {
            GasMileageComposeTheme {
                // Load the vehicle once when the screen starts
                val vehicle by produceState<Vehicle?>(initialValue = null, vehicleId) {
                    value = withContext(Dispatchers.IO) { db.vehicleDao().get(vehicleId) }
                }

                if (vehicle == null) {
                    NotFoundScreen(onBack = { finish() })
                } else {
                    EditVehicleScreen(
                        initial = vehicle!!,
                        onBack = { finish() },
                        onSave = { updated ->
                            // Do DB work off the main thread; then finish on main
                            lifecycleScope.launch(Dispatchers.IO) {
                                db.vehicleDao().update(updated)
                                withContext(Dispatchers.Main) {
                                    // If you want the Snackbar to be visible longer,
                                    // add a small delay here before finish()
                                    // delay(700)
                                    finish()
                                }
                            }
                        },
                        onDelete = { toDelete ->
                            lifecycleScope.launch(Dispatchers.IO) {
                                db.vehicleDao().delete(toDelete)
                                withContext(Dispatchers.Main) {
                                    // delay(700)
                                    finish()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotFoundScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Vehicle not found") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        Text(
            "This vehicle could not be loaded.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(inner).padding(16.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditVehicleScreen(
    initial: Vehicle,
    onBack: () -> Unit,
    onSave: (Vehicle) -> Unit,   // ✅ plain lambdas (not @Composable)
    onDelete: (Vehicle) -> Unit  // ✅ plain lambdas (not @Composable)
) {
    var name by remember { mutableStateOf(initial.name) }
    var make by remember { mutableStateOf(initial.make ?: "") }
    var model by remember { mutableStateOf(initial.model ?: "") }
    var year by remember { mutableStateOf(initial.year?.toString() ?: "") }
    var tankSize by remember { mutableStateOf(initial.tankSizeGallons?.toString() ?: "") }
    var fuelType by remember { mutableStateOf(initial.fuelType ?: "") }

    val currentYear = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    val nameError = name.isBlank()
    val yearInt = year.toIntOrNull()
    val yearError = !year.isBlank() && (yearInt == null || yearInt !in 1900..currentYear)
    val tankDouble = tankSize.toDoubleOrNull()
    val tankError = !tankSize.isBlank() && ((tankDouble == null) || tankDouble <= 0.0)
    val canSave = !nameError && !yearError && !tankError

    var showDeleteConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(initial)
                    // This may show briefly if Activity finishes quickly
                    scope.launch { snackbarHostState.showSnackbar("Vehicle deleted") }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
            title = { Text("Delete vehicle?") },
            text = { Text("This action cannot be undone.") }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Vehicle") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (canSave) {
                                onSave(
                                    initial.copy(
                                        name = name.trim(),
                                        make = make.ifBlank { null },
                                        model = model.ifBlank { null },
                                        year = year.toIntOrNull(),
                                        tankSizeGallons = tankSize.toDoubleOrNull(),
                                        fuelType = fuelType.ifBlank { null }
                                    )
                                )
                                scope.launch { snackbarHostState.showSnackbar("Changes saved") }
                            }
                        },
                        enabled = canSave
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = "Save")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Vehicle Name") },
                isError = nameError,
                supportingText = { if (nameError) Text("Name is required") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = make,
                onValueChange = { make = it },
                label = { Text("Make") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = year,
                onValueChange = { s -> year = s.filter(Char::isDigit).take(4) },
                label = { Text("Year") },
                isError = yearError,
                supportingText = { if (yearError) Text("Enter a year between 1900 and $currentYear") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = tankSize,
                onValueChange = { s ->
                    val cleaned = s.filter { it.isDigit() || it == '.' }
                    tankSize = if (cleaned.count { it == '.' } > 1)
                        cleaned.dropLastWhile { it != '.' }.dropLast(1) else cleaned
                },
                label = { Text("Tank Size (Gallons)") },
                isError = tankError,
                supportingText = { if (tankError) Text("Enter a number greater than 0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FuelTypeDropdown(
                selectedFuel = fuelType,
                onFuelSelected = { fuelType = it }
            )


            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete")
                Spacer(Modifier.width(8.dp))
                Text("Delete Vehicle")
            }
        }
    }
}

