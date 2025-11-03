package com.example.gasmileagetracker.ui.fillups.adapter


import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.gasmileagetracker.R
import com.example.gasmileagetracker.data.model.FillUp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class FillUpAdapter : ListAdapter<FillUp, FillUpAdapter.VH>(DIFF) {
    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<FillUp>() {
            override fun areItemsTheSame(a: FillUp, b: FillUp) = a.id == b.id
            override fun areContentsTheSame(a: FillUp, b: FillUp) = a == b
        }
        private val DATE = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    }


    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvOdo: TextView = itemView.findViewById(R.id.tvOdo)
        val tvGal: TextView = itemView.findViewById(R.id.tvGal)
        val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        val cbFull: CheckBox = itemView.findViewById(R.id.cbFullRow)
    }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.row_fillup, parent, false)
        return VH(v)
    }


    override fun onBindViewHolder(h: VH, position: Int) {
        val f = getItem(position)
        h.tvOdo.text = String.format(Locale.US, "Odo: %.1f", f.odometer)
        h.tvGal.text = String.format(Locale.US, "Gal: %.3f", f.gallons)
        h.tvPrice.text = if (f.pricePerGallon > 0) String.format(Locale.US, "@ $%.3f", f.pricePerGallon) else ""
        h.tvTime.text = DATE.format(Date(f.timestampMs))
        h.cbFull.isChecked = f.isFullTank
    }
}