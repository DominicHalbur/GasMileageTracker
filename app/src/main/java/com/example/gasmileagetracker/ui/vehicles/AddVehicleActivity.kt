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
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.FillUp
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.prefs.VehiclePrefs
import com.example.gasmileagetracker.ui.components.FuelTypeDropdown
import com.example.gasmileagetracker.ui.theme.GasMileageComposeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddVehicleActivity : ComponentActivity() {
    private lateinit var db: AppDb

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Room.databaseBuilder(applicationContext, AppDb::class.java, "app.db")
            .fallbackToDestructiveMigration()
            .build()

        setContent {
            GasMileageComposeTheme {
                AddVehicleScreen(
                    onBack = { finish() },
                    onSave = { name, make, model, year, tankSize, fuelType, initialOdo ->
                        if (name.isBlank()) return@AddVehicleScreen
                        lifecycleScope.launch(Dispatchers.IO) {
                            // 1) Insert vehicle
                            val vehicleId = db.vehicleDao().insert(
                                Vehicle(
                                    name = name.trim(),
                                    make = make.ifBlank { null },
                                    model = model.ifBlank { null },
                                    year = year.toIntOrNull(),
                                    tankSizeGallons = tankSize.toDoubleOrNull(),
                                    fuelType = fuelType.ifBlank { null }
                                )
                            )

                            // Make it current
                            VehiclePrefs.setCurrent(this@AddVehicleActivity, vehicleId)

                            // 2) If initial odometer provided, insert a "baseline" fill-up (0 gallons)
                            val initOdo = initialOdo.toDoubleOrNull()
                            if (initOdo != null) {
                                db.fillUpDao().insert(
                                    FillUp(
                                        vehicleId = vehicleId,
                                        odometer = initOdo,
                                        gallons = 0.0,
                                        pricePerGallon = 0.0,
                                        isFullTank = false,
                                        isInitial = true  //  mark this as the initial odometer reading
                                    )
                                )

                            }

                            withContext(Dispatchers.Main) {
                                finish()
                            }
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVehicleScreen(
    onBack: () -> Unit,
    onSave: (name: String, make: String, model: String, year: String, tankSize: String, fuelType: String, initialOdometer: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var tankSize by remember { mutableStateOf("") }
    var fuelType by remember { mutableStateOf("") }
    var initialOdo by remember { mutableStateOf("") }

    val currentYear = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    val nameError = name.isBlank()
    val yearInt = year.toIntOrNull()
    val yearError = !year.isBlank() && (yearInt == null || yearInt !in 1900..currentYear)
    val tankDouble = tankSize.toDoubleOrNull()
    val tankError = !tankSize.isBlank() && ((tankDouble == null) || tankDouble <= 0.0)
    val initialOdoDouble = initialOdo.toDoubleOrNull()
    val initialOdoError = !initialOdo.isBlank() && initialOdoDouble == null

    val canSave = !nameError && !yearError && !tankError && !initialOdoError

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun doSave() {
        if (!canSave) return
        onSave(name, make, model, year, tankSize, fuelType, initialOdo)
        scope.launch { snackbarHostState.showSnackbar("Vehicle saved") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Vehicle") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { if (canSave) doSave() }, enabled = canSave) {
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
                label = { Text("Vehicle Name (e.g., \"Work F-150\")") },
                isError = nameError,
                supportingText = { if (nameError) Text("Name is required") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = make,
                onValueChange = { make = it },
                label = { Text("Vehicle Make") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Vehicle Model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = year,
                onValueChange = { s -> year = s.filter(Char::isDigit).take(4) },
                label = { Text("Vehicle Year") },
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



            Divider(Modifier.padding(vertical = 4.dp))

            OutlinedTextField(
                value = initialOdo,
                onValueChange = { s -> initialOdo = s.filter { it.isDigit() || it == '.' } },
                label = { Text("Initial Odometer (optional)") },
                isError = initialOdoError,
                supportingText = { if (initialOdoError) Text("Enter a valid number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { if (canSave) doSave() },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }
        }
    }
}


//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//public fun FuelTypeDropdown(
//    selectedFuel: String,
//    onFuelSelected: (String) -> Unit
//) {
//    val fuelOptions = listOf(
//        "Gasoline (Regular)",
//        "Gasoline (Mid-Grade)",
//        "Gasoline (Premium)",
//        "Diesel",
//        "Flex Fuel (E85)",
//        "Electric",
//        "Hybrid",
//        "Plug-in Hybrid",
//        "Compressed Natural Gas (CNG)",
//        "Propane (LPG)",
//        "Hydrogen"
//    )
//
//    var expanded by remember { mutableStateOf(false) }
//
//    ExposedDropdownMenuBox(
//        expanded = expanded,
//        onExpandedChange = { expanded = !expanded }
//    ) {
//        OutlinedTextField(
//            value = selectedFuel,
//            onValueChange = {},
//            readOnly = true,
//            label = { Text("Fuel Type") },
//            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
//            modifier = Modifier
//                .menuAnchor()
//                .fillMaxWidth()
//        )
//
//        ExposedDropdownMenu(
//            expanded = expanded,
//            onDismissRequest = { expanded = false }
//        ) {
//            fuelOptions.forEach { fuel ->
//                DropdownMenuItem(
//                    text = { Text(fuel) },
//                    onClick = {
//                        onFuelSelected(fuel)
//                        expanded = false
//                    }
//                )
//            }
//        }
//    }
//}

