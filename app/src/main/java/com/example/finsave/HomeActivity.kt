package com.example.finsave

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.facebook.login.LoginManager
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.*

class HomeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: DatabaseHelper
    private lateinit var goalsAdapter: GoalsAdapter

    private var userId: Long = -1L
    private lateinit var email: String
    private lateinit var userName: String
    private var provider: String = "email"
    private var photoUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        auth = FirebaseAuth.getInstance()
        db = DatabaseHelper(this)

        val drawerLayout = findViewById<DrawerLayout>(R.id.drawerLayout)
        val navigationView = findViewById<NavigationView>(R.id.navigationView)
        val btnMenu = findViewById<ImageButton>(R.id.btnMenu)
        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)

        // ---------------- DATOS QUE VIENEN DEL INTENT ----------------
        val intentName = intent.getStringExtra("user_name")
        val intentEmail = intent.getStringExtra("logged_email")
        val intentPhoto = intent.getStringExtra("logged_photo_url")

        val firebaseUser = FirebaseAuth.getInstance().currentUser
        val googleAccount = GoogleSignIn.getLastSignedInAccount(this)

        provider = when {
            googleAccount != null -> "google"
            firebaseUser != null && firebaseUser.providerData.any { it.providerId.contains("facebook") } -> "facebook"
            firebaseUser != null && firebaseUser.phoneNumber != null -> "phone"
            else -> "email"
        }

        // 1️⃣ Email seguro
        email = (
                intentEmail
                    ?: googleAccount?.email
                    ?: firebaseUser?.email
                ) ?: "noemail@$provider.com"

        // 2️⃣ Nombre inicial (puede venir de intent, Google, Firebase…)
        val initialName =
            intentName
                ?: googleAccount?.displayName
                ?: firebaseUser?.displayName
                ?: "Usuario"

        // 3️⃣ Aseguramos que el usuario exista y obtenemos su id
        userId = db.getUserIdByEmail(email) ?: db.ensureUserExists(email, initialName)

        // 4️⃣ Nombre FINAL: si en BD hay algo mejor, lo usamos.
        userName = safeUserName(email, initialName)
        tvWelcome.text = "Bienvenido $userName"

        // Guardamos en prefs
        getSharedPreferences("user", MODE_PRIVATE).edit()
            .putLong("user_id", userId)
            .putString("provider", provider)
            .apply()

        // Foto
        photoUrl = intentPhoto ?: googleAccount?.photoUrl?.toString() ?: firebaseUser?.photoUrl?.toString()

        // ---------------- MENU LATERAL ----------------
        btnMenu.setOnClickListener { drawerLayout.openDrawer(GravityCompat.END) }
        navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {

                R.id.nav_profile -> {
                    val i = Intent(this, PerfilActivity::class.java)
                    i.putExtra("logged_email", email)
                    i.putExtra("user_name", userName)
                    i.putExtra("logged_photo_url", photoUrl ?: "")
                    startActivityForResult(i, 1001)
                    drawerLayout.closeDrawer(GravityCompat.END)
                    true
                }

                // ⭐ Nuevo apartado: Registro anual
                R.id.nav_registro_anual -> {
                    val intent = Intent(this, RegistroAnualActivity::class.java)
                    startActivity(intent)
                    drawerLayout.closeDrawer(GravityCompat.END)
                    true
                }

                R.id.nav_logout -> {
                    cerrarSesionTotal()
                    true
                }

                else -> false
            }
        }


        // ---------------- BOTONES PRINCIPALES ----------------
        findViewById<MaterialButton>(R.id.btnIngreso).setOnClickListener {
            val i = Intent(this, RegistrarIngresoActivity::class.java)
            i.putExtra("user_id", userId)
            startActivity(i)
        }

        findViewById<MaterialButton>(R.id.btnGasto).setOnClickListener {
            val i = Intent(this, RegistrarGastoActivity::class.java)
            i.putExtra("user_id", userId)
            startActivity(i)
        }

        findViewById<MaterialButton>(R.id.btnMeta).setOnClickListener {
            val i = Intent(this, CrearMetaActivity::class.java)
            i.putExtra("user_id", userId)
            startActivity(i)
        }

        findViewById<TextView>(R.id.tvVerTodoIngresos).setOnClickListener {
            val i = Intent(this, MovementsListActivity::class.java)
            i.putExtra("type", "INCOME")
            startActivity(i)
        }

        findViewById<TextView>(R.id.tvVerTodoGastos).setOnClickListener {
            val i = Intent(this, MovementsListActivity::class.java)
            i.putExtra("type", "EXPENSE")
            startActivity(i)
        }

        // Historial metas
        findViewById<ImageButton>(R.id.btnHistorialMetas)?.setOnClickListener {
            val i = Intent(this, HistorialMetasActivity::class.java)
            i.putExtra("user_id", userId)
            startActivity(i)
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right)
        }

        val rvMetas = findViewById<RecyclerView>(R.id.rvMetas)
        rvMetas.layoutManager = LinearLayoutManager(this)
        goalsAdapter = GoalsAdapter(
            onAportar = { showAportarDialog(it) },
            onCompletar = { completeGoal(it) },
            onEditar = { showEditarDialog(it) },
            onEliminar = { confirmDeleteGoal(it) }
        )
        rvMetas.adapter = goalsAdapter

        refreshHome()
    }

    // 🔁 Cuando volvemos al Home
    override fun onResume() {
        super.onResume()
        recargarNombreDesdeBD()
        refreshHome()
    }

    // Nombre siempre válido desde la BD
    private fun recargarNombreDesdeBD() {
        userName = safeUserName(email, userName)
        findViewById<TextView>(R.id.tvWelcome).text = "Bienvenido $userName"
    }

    // Helper: nunca devuelve "null" ni cadena vacía
    private fun safeUserName(email: String, fallback: String? = null): String {
        val fromDb = db.getUserNameByEmail(email)

        return when {
            !fromDb.isNullOrBlank() && fromDb.lowercase() != "null" -> fromDb
            !fallback.isNullOrBlank() && fallback.lowercase() != "null" -> fallback
            else -> "Usuario"
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == Activity.RESULT_OK) {
            val nuevoNombre = data?.getStringExtra("updated_name")
            if (!nuevoNombre.isNullOrEmpty()) {
                userName = nuevoNombre
                val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
                tvWelcome.text = "Bienvenido $userName"
                tvWelcome.invalidate()
            }
        }
    }

    private fun showAportarDialog(goal: DatabaseHelper.Goal) {
        if (goal.status.equals("COMPLETED", true)) {
            Toast.makeText(this, "Esta meta ya fue completada", Toast.LENGTH_SHORT).show()
            return
        }

        val input = EditText(this)
        input.inputType =
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        input.hint = "Monto a aportar (S/)"
        input.setPadding(40, 30, 40, 30)

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Aportar a meta")
            .setMessage("¿Cuánto deseas aportar a \"${goal.name}\"?")
            .setView(input)
            .setPositiveButton("Aportar") { _, _ ->
                val amount = input.text.toString().toDoubleOrNull()
                if (amount != null && amount > 0) {
                    val ok = db.addContributionToGoal(userId, goal.id, amount)
                    if (ok) {
                        Toast.makeText(this, "Aporte guardado", Toast.LENGTH_SHORT).show()
                        refreshHome()
                    } else {
                        Toast.makeText(this, "Error al guardar aporte", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "Monto inválido", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun completeGoal(goal: DatabaseHelper.Goal) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Completar meta")
            .setMessage("¿Marcar \"${goal.name}\" como completada?")
            .setPositiveButton("Sí") { _, _ ->
                if (db.setGoalCompleted(userId, goal.id)) {
                    Toast.makeText(
                        this,
                        "Meta completada 🎯 Ya no se mostrará en el Home",
                        Toast.LENGTH_SHORT
                    ).show()
                    refreshHome()
                } else {
                    Toast.makeText(this, "Error al completar meta", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun showEditarDialog(goal: DatabaseHelper.Goal) {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 30, 40, 10)

        val etNombre = EditText(this).apply { setText(goal.name) }
        val etDesc = EditText(this).apply { setText(goal.description ?: "") }
        val etMonto = EditText(this).apply { setText(goal.target.toString()) }

        layout.addView(etNombre)
        layout.addView(etDesc)
        layout.addView(etMonto)

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Editar meta")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val nombre = etNombre.text.toString().trim()
                val desc = etDesc.text.toString().trim()
                val monto = etMonto.text.toString().toDoubleOrNull()
                if (nombre.isEmpty() || monto == null || monto <= 0) {
                    Toast.makeText(this, "Datos inválidos", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val ok = db.updateGoal(userId, goal.id, nombre, desc, monto, goal.category, goal.date)
                if (ok) {
                    Toast.makeText(this, "Meta actualizada", Toast.LENGTH_SHORT).show()
                    refreshHome()
                } else {
                    Toast.makeText(this, "Error al actualizar meta", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmDeleteGoal(goal: DatabaseHelper.Goal) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Eliminar meta")
            .setMessage("¿Seguro que deseas eliminar \"${goal.name}\"?")
            .setPositiveButton("Eliminar") { _, _ ->
                if (db.deleteGoal(userId, goal.id)) {
                    Toast.makeText(this, "Meta eliminada", Toast.LENGTH_SHORT).show()
                    refreshHome()
                } else {
                    Toast.makeText(this, "Error al eliminar meta", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun cerrarSesionTotal() {
        FirebaseAuth.getInstance().signOut()
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
        val googleClient = GoogleSignIn.getClient(this, gso)
        googleClient.signOut()
        LoginManager.getInstance().logOut()

        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    // ============================
    // 🔄 REFRESCAR DATOS DEL HOME
    // ============================
    private fun refreshHome() {
        if (userId <= 0) return

        val monthFormat = SimpleDateFormat("MM/yyyy", Locale.getDefault())
        val monthYear = monthFormat.format(Date())

        val totalIncomes = db.getTotalIncomes(userId)
        val totalExpenses = db.getTotalExpensesThisMonth(userId, monthYear)
        val totalSavedGoals = db.getTotalSavedInGoals(userId, onlyActive = false)
        val activeGoals = db.getActiveGoalsCount(userId)
        val balance = totalIncomes - totalExpenses

        findViewById<TextView>(R.id.tvIngresosTotales).text = "S/ %.2f".format(totalIncomes)
        findViewById<TextView>(R.id.tvGastosMes).text = "S/ %.2f".format(totalExpenses)
        findViewById<TextView>(R.id.tvTotalAhorrado).text = "S/ %.2f".format(totalSavedGoals)
        findViewById<TextView>(R.id.tvBalanceNeto).text = "S/ %.2f".format(balance)
        findViewById<TextView>(R.id.tvMetasActivas).text = "$activeGoals en metas"
        findViewById<TextView>(R.id.badgeMetas).text = "$activeGoals metas"
        findViewById<TextView>(R.id.tvBalanceEtiqueta).text =
            if (balance >= 0) "Superávit" else "Déficit"

        val rvIngresos = findViewById<RecyclerView>(R.id.rvIngresosRecientes)
        val rvGastos = findViewById<RecyclerView>(R.id.rvGastosRecientes)
        rvIngresos.layoutManager = LinearLayoutManager(this)
        rvGastos.layoutManager = LinearLayoutManager(this)
        rvIngresos.adapter = MovAdapter(db.getIncomesLast(userId, 3))
        rvGastos.adapter = MovAdapter(db.getExpensesLast(userId, 3))

        findViewById<TextView>(R.id.tvIngresosCount).text =
            "${db.getIncomesLast(userId).size} ingresos registrados"
        findViewById<TextView>(R.id.tvGastosCount).text =
            "${db.getExpensesLast(userId).size} gastos registrados"

        val metasActivas = db.getGoals(userId, limit = Int.MAX_VALUE)
            .filter { it.status.equals("ACTIVE", true) }
            .sortedByDescending { it.id }
            .take(3)

        val cardEmpty = findViewById<MaterialCardView>(R.id.cardEmptyMetas)
        val rvMetas = findViewById<RecyclerView>(R.id.rvMetas)

        if (metasActivas.isNotEmpty()) {
            cardEmpty.visibility = View.GONE
            rvMetas.visibility = View.VISIBLE
            goalsAdapter.submit(metasActivas)
        } else {
            rvMetas.visibility = View.GONE
            cardEmpty.visibility = View.VISIBLE
        }
    }
}
