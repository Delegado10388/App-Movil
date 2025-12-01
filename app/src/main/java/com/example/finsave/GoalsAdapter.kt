package com.example.finsave

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.LinearProgressIndicator

class GoalsAdapter(
    private val onAportar: ((goal: DatabaseHelper.Goal) -> Unit)? = null,
    private val onCompletar: ((goal: DatabaseHelper.Goal) -> Unit)? = null,
    private val onEditar: ((goal: DatabaseHelper.Goal) -> Unit)? = null,
    private val onEliminar: ((goal: DatabaseHelper.Goal) -> Unit)? = null,
    private val readOnly: Boolean = false // 👈 modo solo lectura
) : RecyclerView.Adapter<GoalsAdapter.GoalVH>() {

    private val items = mutableListOf<DatabaseHelper.Goal>()

    fun submit(newItems: List<DatabaseHelper.Goal>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GoalVH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_goal, parent, false)
        return GoalVH(v, onAportar, onCompletar, onEditar, onEliminar, readOnly)
    }

    override fun onBindViewHolder(holder: GoalVH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class GoalVH(
        itemView: View,
        private val onAportar: ((DatabaseHelper.Goal) -> Unit)?,
        private val onCompletar: ((DatabaseHelper.Goal) -> Unit)?,
        private val onEditar: ((DatabaseHelper.Goal) -> Unit)?,
        private val onEliminar: ((DatabaseHelper.Goal) -> Unit)?,
        private val readOnly: Boolean
    ) : RecyclerView.ViewHolder(itemView) {

        private val tvName = itemView.findViewById<TextView>(R.id.tvGoalName)
        private val tvAmount = itemView.findViewById<TextView>(R.id.tvGoalAmount)
        private val tvDesc = itemView.findViewById<TextView>(R.id.tvGoalDesc)
        private val tvCat = itemView.findViewById<TextView>(R.id.tvGoalCategory)
        private val tvDate = itemView.findViewById<TextView>(R.id.tvGoalDate)
        private val tvProgressLabel = itemView.findViewById<TextView>(R.id.tvGoalProgressLabel)
        private val progress = itemView.findViewById<LinearProgressIndicator>(R.id.progressGoal)
        private val tvCompleted = itemView.findViewById<TextView>(R.id.tvGoalCompleted)
        private val btnAportar = itemView.findViewById<MaterialButton>(R.id.btnAportar)
        private val btnCompletar = itemView.findViewById<MaterialButton>(R.id.btnCompletar)
        private val btnEditar = itemView.findViewById<MaterialButton>(R.id.btnEditar)
        private val btnEliminar = itemView.findViewById<ImageButton>(R.id.btnEliminar)

        fun bind(g: DatabaseHelper.Goal) {
            tvName.text = g.name
            tvAmount.text = "S/ %.2f".format(g.target)
            tvDesc.text = if (g.description.isNullOrBlank()) "Sin descripción" else g.description
            tvCat.text = g.category ?: "Sin categoría"
            tvDate.text = g.date

            val pct = if (g.target > 0) ((g.saved / g.target) * 100).coerceIn(0.0, 100.0) else 0.0
            tvProgressLabel.text = "%.0f%% - S/%.2f / S/%.2f".format(pct, g.saved, g.target)
            progress.max = 100
            progress.setProgress(pct.toInt(), true)

            val isCompleted = g.status.equals("COMPLETED", true)
            tvCompleted.visibility = if (isCompleted) View.VISIBLE else View.GONE
            tvCompleted.text = if (isCompleted) "Meta completada el ${g.completedDate ?: "-"}" else ""

            // 🔹 Si es solo lectura, oculta los botones
            if (readOnly) {
                btnAportar.visibility = View.GONE
                btnCompletar.visibility = View.GONE
                btnEditar.visibility = View.GONE
                btnEliminar.visibility = View.GONE
            } else {
                // 🔹 Si no, activa comportamiento normal
                btnAportar.isEnabled = !isCompleted
                btnCompletar.isEnabled = !isCompleted
                btnEditar.isEnabled = !isCompleted

                btnAportar.setOnClickListener { onAportar?.invoke(g) }
                btnCompletar.setOnClickListener { onCompletar?.invoke(g) }
                btnEditar.setOnClickListener { onEditar?.invoke(g) }
                btnEliminar.setOnClickListener { onEliminar?.invoke(g) }
            }
        }
    }
}
