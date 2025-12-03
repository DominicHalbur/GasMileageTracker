// ui/vehicles/VehicleListViewModel.kt
package com.example.gasmileagetracker.ui.vehicles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.gasmileagetracker.data.db.dao.VehicleDao
import com.example.gasmileagetracker.data.model.Vehicle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

public class VehicleListViewModel(private val dao: VehicleDao) : ViewModel() {
    val vehicles: StateFlow<List<Vehicle>> =
        dao.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        fun factory(dao: VehicleDao) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return VehicleListViewModel(dao) as T
            }
        }
    }
}
