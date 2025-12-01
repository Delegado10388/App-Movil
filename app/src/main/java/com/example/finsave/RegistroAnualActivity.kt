package com.example.finsave

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.button.MaterialButton

class RegistroAnualActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var lineChart: LineChart

    private lateinit var tvYear: TextView
    private lateinit var tvTotalIngresos: TextView
    private lateinit var tvTotalGastos: TextView
    private lateinit var tvTotalAhorro: TextView
    private lateinit var tvInfoInicio: TextView

    private var currentYear: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    private var userId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registro_anual)

        db = DatabaseHelper(this)

        // ⭐⭐⭐ OBTENER USER ID REAL
        val prefs = getSharedPreferences("FINSAVE_PREFS", MODE_PRIVATE)
        userId = prefs.getLong("USER_ID", -1L)

        if (userId == -1L) {
            Toast.makeText(this, "Error: usuario no identificado", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Views
        lineChart = findViewById(R.id.lineChartAnnual)
        tvYear = findViewById(R.id.tvYear)
        tvTotalIngresos = findViewById(R.id.tvTotalIngresosAnual)
        tvTotalGastos = findViewById(R.id.tvTotalGastosAnual)
        tvTotalAhorro = findViewById(R.id.tvTotalAhorroAnual)
        tvInfoInicio = findViewById(R.id.tvInfoInicio)

        val btnPrevYear: ImageButton = findViewById(R.id.btnPrevYear)
        val btnNextYear: ImageButton = findViewById(R.id.btnNextYear)
        val btnBackHome: ImageButton = findViewById(R.id.btnBackHome)
        val btnVolverInicio: MaterialButton = findViewById(R.id.btnVolverInicio)

        setupChartStyle()
        loadDataForYear(currentYear)

        btnPrevYear.setOnClickListener {
            currentYear--
            loadDataForYear(currentYear)
        }

        btnNextYear.setOnClickListener {
            currentYear++
            loadDataForYear(currentYear)
        }

        btnBackHome.setOnClickListener { finish() }
        btnVolverInicio.setOnClickListener { finish() }
    }

    // ⭐⭐⭐ REFRESCO AUTOMÁTICO AL VOLVER
    override fun onResume() {
        super.onResume()
        loadDataForYear(currentYear)
    }

    private fun setupChartStyle() {
        lineChart.description.isEnabled = false
        lineChart.setTouchEnabled(true)
        lineChart.setScaleEnabled(true)
        lineChart.setPinchZoom(true)
        lineChart.axisRight.isEnabled = false

        val xAxis = lineChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.granularity = 1f
        xAxis.setDrawGridLines(false)
        xAxis.textSize = 10f
        xAxis.valueFormatter = IndexAxisValueFormatter(
            arrayOf("Ene","Feb","Mar","Abr","May","Jun","Jul","Ago","Sep","Oct","Nov","Dic")
        )

        val yAxis = lineChart.axisLeft
        yAxis.textSize = 10f
        yAxis.setDrawGridLines(true)

        val legend: Legend = lineChart.legend
        legend.isEnabled = true
        legend.textSize = 11f
    }

    private fun loadDataForYear(year: Int) {
        tvYear.text = year.toString()

        val list = db.getAnnualSummaryByMonth(userId, year)

        val ingresosEntries = ArrayList<Entry>()
        val gastosEntries = ArrayList<Entry>()
        val ahorroEntries = ArrayList<Entry>()

        var firstMonthWithData = 0

        list.forEachIndexed { index, monthData ->
            val x = index.toFloat()
            val inc = monthData.incomes.toFloat()
            val exp = monthData.expenses.toFloat()
            val sav = monthData.savings.toFloat()

            ingresosEntries.add(Entry(x, inc))
            gastosEntries.add(Entry(x, exp))
            ahorroEntries.add(Entry(x, sav))

            if ((inc > 0 || exp > 0 || sav != 0f) && firstMonthWithData == 0) {
                firstMonthWithData = monthData.month
            }
        }

        // Totales
        val totalInc = list.sumOf { it.incomes }
        val totalExp = list.sumOf { it.expenses }
        val totalSav = totalInc - totalExp

        tvTotalIngresos.text = "S/ %.2f".format(totalInc)
        tvTotalGastos.text = "S/ %.2f".format(totalExp)
        tvTotalAhorro.text = "S/ %.2f".format(totalSav)

        if (firstMonthWithData == 0) {
            tvInfoInicio.text = "Aún no tienes movimientos registrados en este año."
        } else {
            val months = arrayOf(
                "Enero","Febrero","Marzo","Abril","Mayo","Junio",
                "Julio","Agosto","Septiembre","Octubre","Noviembre","Diciembre"
            )
            tvInfoInicio.text = "Mostrando datos desde ${months[firstMonthWithData - 1]} $year."
        }

        val ingresosColor = ContextCompat.getColor(this, R.color.green_700)
        val gastosColor = ContextCompat.getColor(this, R.color.red_700)
        val ahorroColor = ContextCompat.getColor(this, R.color.neutral_700)

        val setIngresos = LineDataSet(ingresosEntries, "Ingresos").apply {
            color = ingresosColor
            lineWidth = 2f
            setDrawCircles(true)
            circleRadius = 3f
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val setGastos = LineDataSet(gastosEntries, "Gastos").apply {
            color = gastosColor
            lineWidth = 2f
            setDrawCircles(true)
            circleRadius = 3f
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val setAhorro = LineDataSet(ahorroEntries, "Ahorro").apply {
            color = ahorroColor
            lineWidth = 2f
            setDrawCircles(true)
            circleRadius = 3f
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val data = LineData(setIngresos, setGastos, setAhorro)
        lineChart.data = data
        lineChart.animateXY(800, 800)
        lineChart.invalidate()
    }
}
