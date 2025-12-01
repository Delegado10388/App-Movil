package com.example.finsave

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.ChipGroup

class HistorialMetasActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var goalsAdapter: GoalsAdapter
    private var userId: Long = -1L
    private lateinit var rv: RecyclerView
    private lateinit var chipGroup: ChipGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_historial_metas)

        db = DatabaseHelper(this)
        userId = intent.getLongExtra("user_id", -1L)
        if (userId <= 0) {
            Toast.makeText(this, "Usuario no válido", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Toolbar
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarHistorialMetas)
        toolbar.setNavigationOnClickListener { finish() }

        // RecyclerView
        rv = findViewById(R.id.rvHistorialMetas)
        rv.layoutManager = LinearLayoutManager(this)

        goalsAdapter = GoalsAdapter(readOnly = true)

        rv.adapter = goalsAdapter

        // Filtros
        chipGroup = findViewById(R.id.chipGroupFiltro)
        loadGoals("ACTIVAS") // Por defecto

        chipGroup.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.chipActivas -> loadGoals("ACTIVAS")
                R.id.chipCompletadas -> loadGoals("COMPLETADAS")
                R.id.chipTodas -> loadGoals("TODAS")
            }
        }
    }

    private fun loadGoals(filter: String) {
        val allGoals = db.getGoals(userId, limit = Int.MAX_VALUE)
        val filtered = when (filter) {
            "ACTIVAS" -> allGoals.filter { it.status.equals("ACTIVE", true) }
            "COMPLETADAS" -> allGoals.filter { it.status.equals("COMPLETED", true) }
            else -> allGoals
        }
        goalsAdapter.submit(filtered)
    }

    private fun showAportarDialog(goal: DatabaseHelper.Goal) {
        // Reutiliza tu mismo código de HomeActivity si deseas
        Toast.makeText(this, "Función de aporte disponible desde Home", Toast.LENGTH_SHORT).show()
    }

    private fun completeGoal(goal: DatabaseHelper.Goal) {
        Toast.makeText(this, "Completar meta solo desde Home", Toast.LENGTH_SHORT).show()
    }

    private fun showEditarDialog(goal: DatabaseHelper.Goal) {
        Toast.makeText(this, "Editar meta solo desde Home", Toast.LENGTH_SHORT).show()
    }

    private fun confirmDeleteGoal(goal: DatabaseHelper.Goal) {
        Toast.makeText(this, "Eliminar meta solo desde Home", Toast.LENGTH_SHORT).show()
    }
}
