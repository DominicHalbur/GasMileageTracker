package com.example.gasmileagetracker.ui.components


import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelTypeDropdown(
    selectedFuel: String,
    onFuelSelected: (String) -> Unit
) {
    val fuelOptions = listOf(
        "Gasoline (Regular)",
        "Gasoline (Mid-Grade)",
        "Gasoline (Premium)",
        "Diesel",
        "Flex Fuel (E85)",
        "Electric",
        "Hybrid",
        "Plug-in Hybrid",
        "Compressed Natural Gas (CNG)",
        "Propane (LPG)",
        "Hydrogen"
    )

    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedFuel,
            onValueChange = {},
            readOnly = true,
            label = { Text("Fuel Type") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            fuelOptions.forEach { fuel ->
                DropdownMenuItem(
                    text = { Text(fuel) },
                    onClick = {
                        onFuelSelected(fuel)
                        expanded = false
                    }
                )
            }
        }
    }
}
