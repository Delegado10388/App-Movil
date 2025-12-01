package com.example.finsave

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class CrearMetaActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var tvFecha: TextView
    private var userId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_crear_meta)

        db = DatabaseHelper(this)

        // ⭐⭐⭐ Obtener USER_ID REAL desde SharedPreferences
        val prefs = getSharedPreferences("FINSAVE_PREFS", MODE_PRIVATE)
        userId = prefs.getLong("USER_ID", -1L)

        if (userId == -1L) {
            Toast.makeText(this, "Error: usuario no identificado", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Botón de regreso
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        val etNombre = findViewById<EditText>(R.id.etNombreMeta)
        val etDesc = findViewById<EditText>(R.id.etDescMeta)
        val etMonto = findViewById<EditText>(R.id.etMontoMeta)
        val spnCat = findViewById<Spinner>(R.id.spnCategoriaMeta)
        tvFecha = findViewById(R.id.tvFechaMeta)
        val btnFecha = findViewById<ImageView>(R.id.btnFechaMeta)
        val btnCrear = findViewById<Button>(R.id.btnCrearMeta)

        // Categorías disponibles
        spnCat.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Viaje", "Emergencia", "Educación", "Otro")
        )

        // Fecha hoy por defecto
        tvFecha.text = obtenerFechaActual()
        btnFecha.setOnClickListener { mostrarDatePicker(tvFecha) }

        // Crear meta
        btnCrear.setOnClickListener {

            val nombre = etNombre.text.toString().trim()
            val desc = etDesc.text.toString().trim()
            val montoStr = etMonto.text.toString().trim()
            val categoria = spnCat.selectedItem?.toString()
            val fecha = tvFecha.text.toString()

            if (nombre.isEmpty()) {
                Toast.makeText(this, "Ingresa el nombre de la meta", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val monto = montoStr.toDoubleOrNull()
            if (monto == null || monto <= 0) {
                Toast.makeText(this, "Ingresa un monto válido (> 0)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val id = db.insertGoal(
                userId = userId,
                name = nombre,
                description = desc.ifEmpty { null },
                targetAmount = monto,
                category = categoria,
                startDate = fecha
            )

            if (id > 0) {
                Toast.makeText(this, "Meta creada correctamente", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            } else {
                Toast.makeText(this, "Error al crear meta", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun mostrarDatePicker(target: TextView) {
        val c = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                target.text = "%02d/%02d/%04d".format(dayOfMonth, month + 1, year)
            },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun obtenerFechaActual(): String {
        val c = Calendar.getInstance()
        return "%02d/%02d/%04d".format(
            c.get(Calendar.DAY_OF_MONTH),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.YEAR)
        )
    }
}
