package com.example.finsave

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class RegistrarIngresoActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var tvFecha: TextView
    private var userId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registrar_ingreso)

        db = DatabaseHelper(this)

        // ⭐⭐⭐ Obtener USER_ID desde SharedPreferences (CORRECTO)
        val prefs = getSharedPreferences("FINSAVE_PREFS", MODE_PRIVATE)
        userId = prefs.getLong("USER_ID", -1L)

        if (userId == -1L) {
            Toast.makeText(this, "Error: usuario no identificado", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val etDesc = findViewById<EditText>(R.id.etDescIngreso)
        val etMonto = findViewById<EditText>(R.id.etMontoIngreso)
        val spnCat = findViewById<Spinner>(R.id.spnCategoriaIngreso)
        tvFecha = findViewById(R.id.tvFechaIngreso)
        val btnFecha = findViewById<ImageView>(R.id.btnFechaIngreso)
        val btnGuardar = findViewById<Button>(R.id.btnGuardarIngreso)
        val btnBack = findViewById<ImageButton>(R.id.btnBack)

        btnBack.setOnClickListener { finish() }

        // Categorías
        spnCat.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Salario", "Freelance", "Ventas", "Otro")
        )

        // Fecha de hoy por defecto
        tvFecha.text = hoy()
        btnFecha.setOnClickListener { pickDate(tvFecha) }

        // Guardar ingreso
        btnGuardar.setOnClickListener {
            val desc = etDesc.text.toString().trim()
            val monto = etMonto.text.toString().toDoubleOrNull()
            val cat = spnCat.selectedItem?.toString()
            val fecha = tvFecha.text.toString()

            if (desc.isEmpty() || monto == null) {
                Toast.makeText(this, "Completa descripción y monto", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val id = db.insertIncome(userId, desc, monto, cat, fecha)

            if (id > 0) {
                Toast.makeText(this, "Ingreso guardado correctamente", Toast.LENGTH_SHORT).show()
                finish()   // vuelve al Home y se refresca
            } else {
                Toast.makeText(this, "Error al guardar ingreso", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun pickDate(target: TextView) {
        val c = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, y, m, d -> target.text = "%02d/%02d/%04d".format(d, m + 1, y) },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun hoy(): String {
        val c = Calendar.getInstance()
        return "%02d/%02d/%04d".format(
            c.get(Calendar.DAY_OF_MONTH),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.YEAR)
        )
    }
}
