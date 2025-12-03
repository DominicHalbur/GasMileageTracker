package com.example.gasmileagetracker.ui.vehicles

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import androidx.room.withTransaction
import com.example.gasmileagetracker.R
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.prefs.VehiclePrefs
import com.example.gasmileagetracker.ui.components.FuelTypeDropdown
import com.example.gasmileagetracker.ui.theme.GasMileageComposeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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

        db = Room.databaseBuilder(applicationContext, AppDb::class.java, "app.db")
            .fallbackToDestructiveMigration()
            .build()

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
                            lifecycleScope.launch(Dispatchers.IO) {
                                db.vehicleDao().update(updated)
                                withContext(Dispatchers.Main) {
                                    finish()
                                }
                            }
                        },
                        onDelete = { toDelete ->
                            deleteVehicleAndRelatedData(toDelete)
                        }
                    )
                }
            }
        }
    }

    /**
     * Cascade delete: vehicle + its fillups + clear current preference if needed
     */
    private fun deleteVehicleAndRelatedData(vehicle: Vehicle) {
        lifecycleScope.launch(Dispatchers.IO) {
            db.withTransaction {
                db.fillUpDao().deleteForVehicle(vehicle.id)
                db.vehicleDao().deleteById(vehicle.id)
            }

            // Clear VehiclePrefs if this was current
            val current = VehiclePrefs.currentFlow(this@EditVehicleActivity).firstOrNull()
            if (current == vehicle.id) {
                VehiclePrefs.setCurrent(this@EditVehicleActivity, null)
            }

            withContext(Dispatchers.Main) {
                finish()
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
    onSave: (Vehicle) -> Unit,
    onDelete: (Vehicle) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var make by remember { mutableStateOf(initial.make ?: "") }
    var model by remember { mutableStateOf(initial.model ?: "") }
    var year by remember { mutableStateOf(initial.year?.toString() ?: "") }
    var tankSize by remember { mutableStateOf(initial.tankSizeGallons?.toString() ?: "") }
    var fuelType by remember { mutableStateOf(initial.fuelType ?: "") }

    var photoUri by remember { mutableStateOf(initial.photoUri) }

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
    Image(
        painter = painterResource(R.drawable.chingphotography), // TODO: put your image in res/drawable
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(initial)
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
    Image(
        painter = painterResource(R.drawable.chingphotography), // TODO: put your image in res/drawable
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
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
                                        fuelType = fuelType.ifBlank { null },
                                        photoUri = photoUri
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
        Image(
            painter = painterResource(R.drawable.chingphotography), // TODO: put your image in res/drawable
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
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
                supportingText = {
                    if (yearError) Text("Enter a year between 1900 and $currentYear")
                },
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

            // 🔹 Photo capture section with runtime CAMERA permission
            VehiclePhotoSection(
                currentPhotoUri = photoUri,
                onPhotoChanged = { photoUri = it }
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

/**
 * Take a picture and store its Uri in Room via onPhotoChanged.
 * Handles runtime CAMERA permission safely.
 */
@Composable
fun VehiclePhotoSection(
    currentPhotoUri: String?,
    onPhotoChanged: (String?) -> Unit
) {
    val context = LocalContext.current
    var photoUri by remember { mutableStateOf(currentPhotoUri?.let(Uri::parse)) }

    // Launcher to actually take the picture
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            onPhotoChanged(photoUri?.toString())
        }
    }

    // Helper to set up file + Uri and launch camera
    val startCamera: () -> Unit = {
        // Make sure the file lives under /cache/images/ to match file_paths.xml
        val imagesDir = File(context.externalCacheDir, "images")
        imagesDir.mkdirs()

        val file = File(
            imagesDir,
            "vehicle_${System.currentTimeMillis()}.jpg"
        )

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        photoUri = uri
        takePictureLauncher.launch(uri)
    }

    // Launcher to request CAMERA permission at runtime
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(
                context,
                "Camera permission is required to take photos.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Vehicle Photo", style = MaterialTheme.typography.titleSmall)

        if (photoUri != null) {
            Text("(Photo selected)", style = MaterialTheme.typography.bodySmall)
        } else {
            Text("No photo yet", style = MaterialTheme.typography.bodySmall)
        }

        Button(
            onClick = {
                val hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                if (hasCameraPermission) {
                    // Already granted → open camera directly
                    startCamera()
                } else {
                    // Ask for CAMERA permission
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        ) {
            Text("Take Photo")
        }
    }
}
