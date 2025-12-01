package com.example.finsave

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MovementsListActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_movements_list)

        val title = findViewById<TextView>(R.id.tvTitle)
        val backButton = findViewById<ImageButton>(R.id.btnBack)
        val rv = findViewById<RecyclerView>(R.id.rvMovements)

        // Configura botón de regresar
        backButton.setOnClickListener {
            finish() // Cierra la actividad actual
        }

        rv.layoutManager = LinearLayoutManager(this)

        val type = intent.getStringExtra("type") ?: "INCOME"

        val userId = getSharedPreferences("user", MODE_PRIVATE).getLong("user_id", -1L)
        if (userId <= 0) {
            finish(); return
        }

        val db = DatabaseHelper(this)
        val items: List<Movimiento> =
            if (type == "INCOME") {
                title.text = "Ingresos (últimos 3 meses)"
                db.getIncomesLastMonths(userId, 3)
            } else {
                title.text = "Gastos (últimos 3 meses)"
                db.getExpensesLastMonths(userId, 3)
            }

        rv.adapter = MovimientoAdapter(items)
    }
}
