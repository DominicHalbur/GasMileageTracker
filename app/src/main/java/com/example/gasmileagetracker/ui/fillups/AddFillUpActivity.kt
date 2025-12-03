package com.example.gasmileagetracker.ui.fillups

import android.media.MediaPlayer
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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.FillUp
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.prefs.VehiclePrefs
import com.example.gasmileagetracker.R // Correct import
import com.example.gasmileagetracker.ui.theme.GasMileageComposeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddFillUpActivity : ComponentActivity() {
    private lateinit var db: AppDb
    private var mp: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Room.databaseBuilder(applicationContext, AppDb::class.java, "app.db")
            .fallbackToDestructiveMigration()
            .build()

        setContent {
            GasMileageComposeTheme {
                AddFillUpScreen(
                    // Load vehicles, ensure default exists, get selected + last odo
                    loadData = {
                        withContext(Dispatchers.IO) {
                            var list = db.vehicleDao().list()
                            if (list.isEmpty()) {
                                val newId = db.vehicleDao().insert(Vehicle(name = "My Vehicle"))
                                VehiclePrefs.setCurrent(this@AddFillUpActivity, newId)
                                list = db.vehicleDao().list()
                            }
                            val current = VehiclePrefs.currentFlow(this@AddFillUpActivity).firstOrNull()
                            val selectedId = current?.takeIf { id -> list.any { it.id == id } }
                                ?: list.first().id
                            val last = db.fillUpDao().lastOdometer(selectedId)
                            AddFillUpData(list, selectedId, last)
                        }
                    },
                    // For when user switches vehicles
                    fetchPreviousOdo = { vehicleId ->
                        withContext(Dispatchers.IO) { db.fillUpDao().lastOdometer(vehicleId) }
                    },
                    onVehicleSelected = { id ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            VehiclePrefs.setCurrent(this@AddFillUpActivity, id)
                        }
                    },
                    // Persist the fill-up
                    onSave = { vehicleId, odo, gallons, price, isFull ->
                        lifecycleScope.launch(Dispatchers.IO) {
                            db.fillUpDao().insert(
                                FillUp(
                                    vehicleId = vehicleId,
                                    odometer = odo,
                                    gallons = gallons,
                                    pricePerGallon = price ?: 0.0,
                                    isFullTank = isFull
                                )
                            )
                            withContext(Dispatchers.Main) { finish() }
                        }
                        playSound()
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun playSound() {
        if (mp == null) {
            mp = MediaPlayer.create(this, R.raw.roar)
        }
        mp?.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        mp?.release()
        mp = null
    }

}

private data class AddFillUpData(
    val vehicles: List<Vehicle>,
    val selectedVehicleId: Long,
    val previousOdometer: Double?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddFillUpScreen(
    loadData: suspend () -> AddFillUpData,
    fetchPreviousOdo: suspend (Long) -> Double?,
    onVehicleSelected: (Long) -> Unit,
    onSave: (vehicleId: Long, odometer: Double, gallons: Double, pricePerGallon: Double?, isFullTank: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val loaded by produceState<AddFillUpData?>(initialValue = null) { value = loadData() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    if (loaded == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Add Fill-Up") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator()
            }
        }
        return
    }

    var expanded by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf(loaded!!.selectedVehicleId) }
    var previousOdo by remember { mutableStateOf(loaded!!.previousOdometer) }

    // Inputs
    var odo by remember { mutableStateOf("") }
    var gallons by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var isFull by remember { mutableStateOf(true) }

    // Prefill odo with the last value if blank
    LaunchedEffect(previousOdo) {
        if (odo.isBlank() && previousOdo != null) {
            odo = previousOdo.toString()
        }
    }

    // Validation
    val odoVal = odo.toDoubleOrNull()
    val gallonsVal = gallons.toDoubleOrNull()
    val priceVal = price.toDoubleOrNull()

    val odoFormatError = odo.isNotBlank() && odoVal == null
    val gallonsError = gallons.isNotBlank() && gallonsVal == null
    val priceError = price.isNotBlank() && priceVal == null

    // Must be >= last recorded
    val odoLessThanPrev = previousOdo != null && odoVal != null && odoVal < previousOdo!!
    val canSave = (odoVal != null && gallonsVal != null && odoVal >= 0.0 && gallonsVal > 0.0 && !odoLessThanPrev)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Fill-Up") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (canSave) {
                                onSave(selectedId, odoVal!!, gallonsVal!!, priceVal, isFull)
                                scope.launch { snackbarHostState.showSnackbar("Fill-up saved") }
                            } else {
                                val msg = when {
                                    odoLessThanPrev -> "Odometer must be ≥ last recorded ($previousOdo)"
                                    odoVal == null || gallonsVal == null -> "Enter valid odometer and gallons"
                                    else -> "Fix validation errors"
                                }
                                scope.launch { snackbarHostState.showSnackbar(msg) }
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
            // Vehicle picker (Material3 Exposed Dropdown)
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                val currentName = loaded!!.vehicles.firstOrNull { it.id == selectedId }?.name.orEmpty()
                OutlinedTextField(
                    value = currentName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Vehicle") },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    loaded!!.vehicles.forEach { v ->
                        DropdownMenuItem(
                            text = { Text(v.name) },
                            onClick = {
                                expanded = false
                                selectedId = v.id
                                onVehicleSelected(v.id)

                                // fetch previous odo for the new selection
                                scope.launch {
                                    val prev = fetchPreviousOdo(selectedId)
                                    previousOdo = prev
                                    if (odo.isBlank() && prev != null) {
                                        odo = prev.toString()
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Odometer
            OutlinedTextField(
                value = odo,
                onValueChange = { s -> odo = s.filter { it.isDigit() || it == '.' } },
                label = { Text("Odometer") },
                isError = odoFormatError || odoLessThanPrev,
                supportingText = {
                    when {
                        odoLessThanPrev -> Text("Must be ≥ last recorded ($previousOdo)")
                        odoFormatError -> Text("Enter a valid number")
                        else -> previousOdo?.let { Text("Last recorded: $it") }
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Gallons
            OutlinedTextField(
                value = gallons,
                onValueChange = { s ->
                    val cleaned = s.filter { it.isDigit() || it == '.' }
                    gallons = if (cleaned.count { it == '.' } > 1)
                        cleaned.dropLastWhile { it != '.' }.dropLast(1) else cleaned
                },
                label = { Text("Gallons") },
                isError = gallonsError,
                supportingText = { if (gallonsError) Text("Enter a valid number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Price per gallon (optional)
            OutlinedTextField(
                value = price,
                onValueChange = { s ->
                    val cleaned = s.filter { it.isDigit() || it == '.' }
                    price = if (cleaned.count { it == '.' } > 1)
                        cleaned.dropLastWhile { it != '.' }.dropLast(1) else cleaned
                },
                label = { Text("Price per gallon (optional)") },
                isError = priceError,
                supportingText = { if (priceError) Text("Enter a valid number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = isFull, onCheckedChange = { isFull = it })
                Spacer(Modifier.width(8.dp))
                Text("Filled to full")
            }

            Button(
                onClick = {
                    if (canSave) {
                        onSave(selectedId, odoVal!!, gallonsVal!!, priceVal, isFull)
                        scope.launch { snackbarHostState.showSnackbar("Fill-up saved") }
                    }
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }
        }
    }
}
