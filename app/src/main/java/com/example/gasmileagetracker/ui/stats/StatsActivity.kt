package com.example.gasmileagetracker.ui.stats


import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.example.gasmileagetracker.R
import com.example.gasmileagetracker.data.db.AppDb
import com.example.gasmileagetracker.mpg.MpgCalculator
import com.example.gasmileagetracker.prefs.VehiclePrefs
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch


class StatsActivity : AppCompatActivity() {
    private lateinit var db: AppDb


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats)
        db = Room.databaseBuilder(this, AppDb::class.java, "app.db").build()


        val tv = findViewById<TextView>(R.id.tvLifetimeMpg)


        lifecycleScope.launch {
            val current = VehiclePrefs.currentFlow(this@StatsActivity).firstOrNull()
            val vid = current ?: db.vehicleDao().list().firstOrNull()?.id ?: return@launch
            val f = db.fillUpDao().getAllByVehicle(vid)
            val segments = MpgCalculator.computeSegments(f)
            val lifetime = MpgCalculator.lifetimeMpg(segments)
            tv.text = lifetime?.let { String.format("%.2f MPG", it) } ?: "Need ≥ 2 full fill-ups"
        }
    }
}