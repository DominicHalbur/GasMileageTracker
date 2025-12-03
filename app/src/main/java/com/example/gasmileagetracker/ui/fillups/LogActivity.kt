package com.example.gasmileagetracker.ui.fillups


import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.room.Room
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.R
import com.example.gasmileagetracker.data.model.Vehicle
import com.example.gasmileagetracker.prefs.VehiclePrefs
import com.example.gasmileagetracker.ui.stats.StatsActivity
import com.example.gasmileagetracker.ui.fillups.adapter.FillUpAdapter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch


class LogActivity : AppCompatActivity() {
    private lateinit var db: AppDb
    private lateinit var list: RecyclerView
    private lateinit var spVehicle: Spinner
    private var vehicles: List<Vehicle> = emptyList()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_log)
//        db = Room.databaseBuilder(this, AppDb::class.java, "app.db").build()
        db = Room.databaseBuilder(applicationContext, AppDb::class.java, "app.db")
            .fallbackToDestructiveMigration()
            .build()


        list = findViewById(R.id.recycler)
        spVehicle = findViewById(R.id.spVehicle)


        list.layoutManager = LinearLayoutManager(this)
        val adapter = FillUpAdapter()
        list.adapter = adapter


        findViewById<View>(R.id.btnStats).setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
        }


        lifecycleScope.launch {
            vehicles = db.vehicleDao().list()
            if (vehicles.isEmpty()) {
                finish(); return@launch
            }
            spVehicle.adapter = ArrayAdapter(this@LogActivity, android.R.layout.simple_spinner_dropdown_item, vehicles.map { it.name })


            val current = VehiclePrefs.currentFlow(this@LogActivity).firstOrNull()
            val idx = vehicles.indexOfFirst { it.id == current }.takeIf { it >= 0 } ?: 0
            spVehicle.setSelection(idx)
            loadForVehicle(vehicles[idx].id, adapter)
        }


        spVehicle.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val vid = vehicles.getOrNull(position)?.id ?: return
                lifecycleScope.launch { VehiclePrefs.setCurrent(this@LogActivity, vid) }
                loadForVehicle(vid, list.adapter as FillUpAdapter)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }


    private fun loadForVehicle(vid: Long, adapter: FillUpAdapter) {
        lifecycleScope.launch {
            adapter.submitList(db.fillUpDao().listForVehicle(vid))

        }
    }
}