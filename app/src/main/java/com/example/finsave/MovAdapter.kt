package com.example.finsave

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MovAdapter(private val items: List<com.example.finsave.DatabaseHelper.Mov>) :
    RecyclerView.Adapter<MovAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvDesc: TextView = v.findViewById(R.id.tvDesc)
        val tvAmount: TextView = v.findViewById(R.id.tvAmount)
        val tvMeta: TextView = v.findViewById(R.id.tvMeta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mov, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, position: Int) {
        val it = items[position]
        h.tvDesc.text = it.description
        h.tvAmount.text = "S/ %.2f".format(it.amount)
        val cat = it.category ?: "Sin categoría"
        h.tvMeta.text = "$cat · ${it.date}"
    }

    override fun getItemCount(): Int = items.size
}
