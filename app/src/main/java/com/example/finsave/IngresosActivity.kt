package com.example.finsave

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class IngresosActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var rv: RecyclerView
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista_movimientos)

        db = DatabaseHelper(this)

        rv = findViewById(R.id.rvMovs)
        tvEmpty = findViewById(R.id.tvEmpty)

        val userId = getSharedPreferences("user", MODE_PRIVATE).getLong("user_id", -1L)
        if (userId <= 0) {
            tvEmpty.text = "Vuelve a iniciar sesión."
            return
        }

        // últimos 3 meses
        val data = db.getIncomesLast3Months(userId)

        if (data.isEmpty()) {
            tvEmpty.text = "No hay ingresos en los últimos 3 meses."
            tvEmpty.visibility = android.view.View.VISIBLE
            rv.visibility = android.view.View.GONE
        } else {
            tvEmpty.visibility = android.view.View.GONE
            rv.visibility = android.view.View.VISIBLE
            rv.layoutManager = LinearLayoutManager(this)
            rv.adapter = MovimientoAdapter(data)
        }
    }
}
