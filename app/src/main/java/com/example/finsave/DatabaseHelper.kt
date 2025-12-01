package com.example.finsave

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Locale

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "UserDatabase.db"
        // Súbelo solo si cambias el esquema. Mantén 7 si ya lo creaste así.
        private const val DATABASE_VERSION = 7

        // Tabla de usuarios
        const val TABLE_USERS = "users"
        const val COLUMN_ID = "id"
        const val COLUMN_EMAIL = "email"
        const val COLUMN_PHONE = "phone"
        const val COLUMN_NAME = "name"
        const val COLUMN_PASSWORD = "password"
        const val COLUMN_PHOTO = "photo"

        // Tabla de ingresos
        const val TABLE_INCOMES = "incomes"
        const val INCOME_ID = "id"
        const val INCOME_DESC = "description"
        const val INCOME_AMOUNT = "amount"
        const val INCOME_CATEGORY = "category"
        const val INCOME_DATE = "date" // dd/MM/yyyy

        // Tabla de gastos
        const val TABLE_EXPENSES = "expenses"
        const val EXPENSE_ID = "id"
        const val EXPENSE_DESC = "description"
        const val EXPENSE_AMOUNT = "amount"
        const val EXPENSE_CATEGORY = "category"
        const val EXPENSE_DATE = "date"

        // Tabla de metas
        const val TABLE_GOALS = "goals"
        const val GOAL_ID = "id"
        const val GOAL_NAME = "name"
        const val GOAL_DESC = "description"
        const val GOAL_TARGET = "target_amount"
        const val GOAL_CATEGORY = "category"
        const val GOAL_DATE = "start_date"

        // Extras metas
        private const val COL_USER_ID = "user_id"
        private const val COL_SAVED = "saved_amount"
        private const val COL_STATUS = "status"          // ACTIVE | COMPLETED
        private const val COL_COMPLETED = "completed_date"
    }

    /** Foreign keys ON */
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createUsersTable = """
            CREATE TABLE $TABLE_USERS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_EMAIL TEXT UNIQUE,
                $COLUMN_PHONE TEXT UNIQUE,
                $COLUMN_NAME TEXT,
                $COLUMN_PASSWORD TEXT,
                $COLUMN_PHOTO BLOB
            )
        """.trimIndent()

        val createIncomesTable = """
            CREATE TABLE $TABLE_INCOMES(
                $INCOME_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_USER_ID INTEGER NOT NULL,
                $INCOME_DESC TEXT NOT NULL,
                $INCOME_AMOUNT REAL NOT NULL,
                $INCOME_CATEGORY TEXT,
                $INCOME_DATE TEXT NOT NULL,
                FOREIGN KEY($COL_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID) ON DELETE CASCADE
            )
        """.trimIndent()

        val createExpensesTable = """
            CREATE TABLE $TABLE_EXPENSES(
                $EXPENSE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_USER_ID INTEGER NOT NULL,
                $EXPENSE_DESC TEXT NOT NULL,
                $EXPENSE_AMOUNT REAL NOT NULL,
                $EXPENSE_CATEGORY TEXT,
                $EXPENSE_DATE TEXT NOT NULL,
                FOREIGN KEY($COL_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID) ON DELETE CASCADE
            )
        """.trimIndent()

        val createGoalsTable = """
            CREATE TABLE $TABLE_GOALS(
                $GOAL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_USER_ID INTEGER NOT NULL,
                $GOAL_NAME TEXT NOT NULL,
                $GOAL_DESC TEXT,
                $GOAL_TARGET REAL NOT NULL,
                $GOAL_CATEGORY TEXT,
                $GOAL_DATE TEXT NOT NULL,
                $COL_SAVED REAL NOT NULL DEFAULT 0,
                $COL_STATUS TEXT NOT NULL DEFAULT 'ACTIVE',
                $COL_COMPLETED TEXT,
                FOREIGN KEY($COL_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID) ON DELETE CASCADE
            )
        """.trimIndent()

        db.execSQL(createUsersTable)
        db.execSQL(createIncomesTable)
        db.execSQL(createExpensesTable)
        db.execSQL(createGoalsTable)

        // Índices por rendimiento
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_users_email ON $TABLE_USERS($COLUMN_EMAIL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_users_phone ON $TABLE_USERS($COLUMN_PHONE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_incomes_user ON $TABLE_INCOMES(user_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_expenses_user ON $TABLE_EXPENSES(user_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_goals_user ON $TABLE_GOALS(user_id)")
    }

    /**
     * Migraciones seguras por versión. Si vienes de db antigua y no te
     * importa conservar datos, puedes descomentar el bloque "DROP + onCreate".
     */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Ejemplo de migraciones suaves (idempotentes)
        if (oldVersion < 5) {
            try { db.execSQL("ALTER TABLE $TABLE_GOALS ADD COLUMN $COL_USER_ID INTEGER DEFAULT 0") } catch (_: Exception) {}
        }
        if (oldVersion < 6) {
            try { db.execSQL("ALTER TABLE $TABLE_GOALS ADD COLUMN $COL_SAVED REAL NOT NULL DEFAULT 0") } catch (_: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_GOALS ADD COLUMN $COL_STATUS TEXT NOT NULL DEFAULT 'ACTIVE'") } catch (_: Exception) {}
            try { db.execSQL("ALTER TABLE $TABLE_GOALS ADD COLUMN $COL_COMPLETED TEXT") } catch (_: Exception) {}
        }
        if (oldVersion < 7) {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_users_email ON $TABLE_USERS($COLUMN_EMAIL)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_users_phone ON $TABLE_USERS($COLUMN_PHONE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_incomes_user ON $TABLE_INCOMES(user_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_expenses_user ON $TABLE_EXPENSES(user_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_goals_user ON $TABLE_GOALS(user_id)")
        }


        // Si prefieres recrear todo (pierde datos), descomenta:
        /*
        db.execSQL("DROP TABLE IF EXISTS $TABLE_INCOMES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_EXPENSES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_GOALS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
        */
    }

    // -------------------- USUARIOS --------------------

    fun insertUser(phone: String?, email: String?, name: String, authMethod: String): Boolean {
        val db = writableDatabase
        val values = ContentValues()

        values.put("name", name)
        values.put("password", authMethod)

        // email siempre va en columna email
        if (!email.isNullOrEmpty()) {
            values.put("email", email.lowercase())
        }

        // phone solo si existe
        if (!phone.isNullOrEmpty()) {
            values.put("phone", phone)
        }

        return db.insert("users", null, values) != -1L
    }


    fun checkUserByEmail(email: String, password: String): Boolean {
        val e = email.trim().lowercase(Locale.getDefault())
        val p = password.trim()
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE_USERS WHERE lower($COLUMN_EMAIL)=? AND $COLUMN_PASSWORD=?",
            arrayOf(e, p)
        ).use { return it.moveToFirst() }
    }

    fun checkUserByPhone(phone: String, password: String): Boolean {
        val ph = phone.trim()
        val p = password.trim()
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE_USERS WHERE $COLUMN_PHONE=? AND $COLUMN_PASSWORD=?",
            arrayOf(ph, p)
        ).use { return it.moveToFirst() }
    }

    fun getUserIdByEmail(email: String): Long? {
        val e = email.trim().lowercase(Locale.getDefault())
        readableDatabase.rawQuery(
            "SELECT $COLUMN_ID FROM $TABLE_USERS WHERE lower($COLUMN_EMAIL)=?",
            arrayOf(e)
        ).use { return if (it.moveToFirst()) it.getLong(0) else null }
    }

    fun getUserIdByPhone(phone: String): Long? {
        val ph = phone.trim()
        readableDatabase.rawQuery(
            "SELECT $COLUMN_ID FROM $TABLE_USERS WHERE $COLUMN_PHONE=?",
            arrayOf(ph)
        ).use { return if (it.moveToFirst()) it.getLong(0) else null }
    }

    fun getUserNameByEmail(email: String): String? {
        val e = email.trim().lowercase(Locale.getDefault())
        readableDatabase.rawQuery(
            "SELECT $COLUMN_NAME FROM $TABLE_USERS WHERE lower($COLUMN_EMAIL)=?",
            arrayOf(e)
        ).use { return if (it.moveToFirst()) it.getString(0) else null }
    }

    fun getUserNameByPhone(phone: String): String? {
        val ph = phone.trim()
        readableDatabase.rawQuery(
            "SELECT $COLUMN_NAME FROM $TABLE_USERS WHERE $COLUMN_PHONE=?",
            arrayOf(ph)
        ).use { return if (it.moveToFirst()) it.getString(0) else null }
    }

    fun getUserPasswordByEmail(email: String): String? {
        val e = email.trim().lowercase(Locale.getDefault())
        readableDatabase.rawQuery(
            "SELECT $COLUMN_PASSWORD FROM $TABLE_USERS WHERE lower($COLUMN_EMAIL)=?",
            arrayOf(e)
        ).use { return if (it.moveToFirst()) it.getString(0) else null }
    }

    fun getUserPasswordByPhone(phone: String): String? {
        val ph = phone.trim()
        readableDatabase.rawQuery(
            "SELECT $COLUMN_PASSWORD FROM $TABLE_USERS WHERE $COLUMN_PHONE=?",
            arrayOf(ph)
        ).use { return if (it.moveToFirst()) it.getString(0) else null }
    }

    fun updateUserPhotoByEmail(email: String, photo: ByteArray): Boolean {
        val e = email.trim().lowercase(Locale.getDefault())
        val values = ContentValues().apply { put(COLUMN_PHOTO, photo) }
        val rows = writableDatabase.update(TABLE_USERS, values, "lower($COLUMN_EMAIL)=?", arrayOf(e))
        return rows > 0
    }

    fun updateUserPhotoByPhone(phone: String, photo: ByteArray): Boolean {
        val ph = phone.trim()
        val values = ContentValues().apply { put(COLUMN_PHOTO, photo) }
        val rows = writableDatabase.update(TABLE_USERS, values, "$COLUMN_PHONE=?", arrayOf(ph))
        return rows > 0
    }

    fun getUserPhotoByEmail(email: String): ByteArray? {
        val e = email.trim().lowercase(Locale.getDefault())
        readableDatabase.rawQuery(
            "SELECT $COLUMN_PHOTO FROM $TABLE_USERS WHERE lower($COLUMN_EMAIL)=?",
            arrayOf(e)
        ).use { return if (it.moveToFirst()) it.getBlob(0) else null }
    }

    fun getUserPhotoByPhone(phone: String): ByteArray? {
        val ph = phone.trim()
        readableDatabase.rawQuery(
            "SELECT $COLUMN_PHOTO FROM $TABLE_USERS WHERE $COLUMN_PHONE=?",
            arrayOf(ph)
        ).use { return if (it.moveToFirst()) it.getBlob(0) else null }
    }

    fun updateUserPasswordByEmail(email: String, newPassword: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("password", newPassword)
        }
        val rows = db.update("users", values, "email = ?", arrayOf(email))
        return rows > 0
    }

    fun updateUserByEmail(email: String, name: String, password: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("name", name)
            put("password", password)
        }
        val rows = db.update("users", values, "email = ?", arrayOf(email))
        return rows > 0
    }


    fun updateUserByPhone(phone: String, name: String, password: String): Boolean {
        val ph = phone.trim()
        val values = ContentValues().apply {
            put(COLUMN_NAME, name.trim())
            put(COLUMN_PASSWORD, password.trim())
        }
        val rows = writableDatabase.update(TABLE_USERS, values, "$COLUMN_PHONE=?", arrayOf(ph))
        return rows > 0
    }

    // -------------------- INSERTS (scoped por usuario) --------------------

    fun insertIncome(userId: Long, description: String, amount: Double, category: String?, date: String): Long {
        val cv = ContentValues().apply {
            put(COL_USER_ID, userId)
            put(INCOME_DESC, description)
            put(INCOME_AMOUNT, amount)
            put(INCOME_CATEGORY, category)
            put(INCOME_DATE, date)
        }
        return writableDatabase.insert(TABLE_INCOMES, null, cv)
    }

    fun insertExpense(userId: Long, description: String, amount: Double, category: String?, date: String): Long {
        val cv = ContentValues().apply {
            put(COL_USER_ID, userId)
            put(EXPENSE_DESC, description)
            put(EXPENSE_AMOUNT, amount)
            put(EXPENSE_CATEGORY, category)
            put(EXPENSE_DATE, date)
        }
        return writableDatabase.insert(TABLE_EXPENSES, null, cv)
    }

    fun insertGoal(userId: Long, name: String, description: String?, targetAmount: Double, category: String?, startDate: String): Long {
        val cv = ContentValues().apply {
            put(COL_USER_ID, userId)
            put(GOAL_NAME, name)
            put(GOAL_DESC, description)
            put(GOAL_TARGET, targetAmount)
            put(GOAL_CATEGORY, category)
            put(GOAL_DATE, startDate)
        }
        return writableDatabase.insert(TABLE_GOALS, null, cv)
    }

    // -------------------- CONSULTAS (scoped por usuario) --------------------

    fun getTotalIncomes(userId: Long): Double =
        sumOfByUser(TABLE_INCOMES, INCOME_AMOUNT, userId)

    fun getTotalExpensesThisMonth(userId: Long, monthYear: String): Double {
        readableDatabase.rawQuery(
            "SELECT SUM($EXPENSE_AMOUNT) FROM $TABLE_EXPENSES WHERE $COL_USER_ID=? AND substr($EXPENSE_DATE,4)=?",
            arrayOf(userId.toString(), monthYear)
        ).use { return if (it.moveToFirst()) it.getDouble(0) else 0.0 }
    }

    fun getTotalIncomesThisMonth(userId: Long, monthYear: String): Double {
        readableDatabase.rawQuery(
            "SELECT SUM($INCOME_AMOUNT) FROM $TABLE_INCOMES WHERE $COL_USER_ID=? AND substr($INCOME_DATE,4)=?",
            arrayOf(userId.toString(), monthYear)
        ).use { return if (it.moveToFirst()) it.getDouble(0) else 0.0 }
    }

    fun getTotalSaved(userId: Long): Double =
        getTotalIncomes(userId) - sumOfByUser(TABLE_EXPENSES, EXPENSE_AMOUNT, userId)

    fun getGoalsCount(userId: Long): Int = countOfByUser(TABLE_GOALS, userId)

    private fun sumOfByUser(table: String, col: String, userId: Long): Double {
        readableDatabase.rawQuery(
            "SELECT SUM($col) FROM $table WHERE $COL_USER_ID=?",
            arrayOf(userId.toString())
        ).use { return if (it.moveToFirst()) it.getDouble(0) else 0.0 }
    }

    fun countOfByUser(table: String, userId: Long): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $table WHERE $COL_USER_ID=?",
            arrayOf(userId.toString())
        ).use { return if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    // -------------------- Metas (modelo + operaciones) --------------------

    data class Goal(
        val id: Long,
        val name: String,
        val description: String?,
        val target: Double,
        val category: String?,
        val date: String,
        val saved: Double,
        val status: String,       // ACTIVE | COMPLETED
        val completedDate: String?
    )

    fun getGoals(userId: Long, limit: Int = 20): List<Goal> {
        val out = mutableListOf<Goal>()
        val sql = """
            SELECT $GOAL_ID, $GOAL_NAME, $GOAL_DESC, $GOAL_TARGET, $GOAL_CATEGORY, $GOAL_DATE,
                   $COL_SAVED, $COL_STATUS, $COL_COMPLETED
            FROM $TABLE_GOALS
            WHERE $COL_USER_ID = ?
            ORDER BY $GOAL_ID DESC
            LIMIT ?
        """.trimIndent()
        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), limit.toString())).use { c ->
            while (c.moveToNext()) {
                out.add(
                    Goal(
                        id = c.getLong(0),
                        name = c.getString(1),
                        description = c.getString(2),
                        target = c.getDouble(3),
                        category = c.getString(4),
                        date = c.getString(5),
                        saved = c.getDouble(6),
                        status = c.getString(7),
                        completedDate = c.getString(8)
                    )
                )
            }
        }
        return out
    }

    /** Suma un aporte y marca completada si alcanzó el objetivo. */
    fun addContributionToGoal(userId: Long, goalId: Long, amount: Double): Boolean {
        if (amount <= 0) return false
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                "UPDATE $TABLE_GOALS SET $COL_SAVED = $COL_SAVED + ? WHERE $GOAL_ID=? AND $COL_USER_ID=?",
                arrayOf(amount, goalId, userId)
            )
            // Comprobamos si alcanzó el objetivo
            readableDatabase.rawQuery(
                "SELECT $COL_SAVED, $GOAL_TARGET FROM $TABLE_GOALS WHERE $GOAL_ID=? AND $COL_USER_ID=?",
                arrayOf(goalId.toString(), userId.toString())
            ).use { c ->
                if (c.moveToFirst()) {
                    val saved = c.getDouble(0)
                    val target = c.getDouble(1)
                    if (saved >= target) {
                        setGoalCompleted(userId, goalId)
                    }
                }
            }
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun setGoalCompleted(userId: Long, goalId: Long): Boolean {
        val today = java.text.SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(java.util.Date())
        val cv = ContentValues().apply {
            put(COL_STATUS, "COMPLETED")
            put(COL_COMPLETED, today)
        }
        val rows = writableDatabase.update(
            TABLE_GOALS, cv, "$GOAL_ID=? AND $COL_USER_ID=?",
            arrayOf(goalId.toString(), userId.toString())
        )
        return rows > 0
    }

    fun undoGoalCompleted(userId: Long, goalId: Long): Boolean {
        val cv = ContentValues().apply {
            put(COL_STATUS, "ACTIVE")
            putNull(COL_COMPLETED)
        }
        val rows = writableDatabase.update(
            TABLE_GOALS, cv, "$GOAL_ID=? AND $COL_USER_ID=?",
            arrayOf(goalId.toString(), userId.toString())
        )
        return rows > 0
    }

    fun deleteGoal(userId: Long, goalId: Long): Boolean {
        val rows = writableDatabase.delete(
            TABLE_GOALS, "$GOAL_ID=? AND $COL_USER_ID=?",
            arrayOf(goalId.toString(), userId.toString())
        )
        return rows > 0
    }

    fun updateGoal(
        userId: Long,
        goalId: Long,
        name: String,
        description: String?,
        target: Double,
        category: String?,
        startDate: String
    ): Boolean {
        val cv = ContentValues().apply {
            put(GOAL_NAME, name)
            put(GOAL_DESC, description)
            put(GOAL_TARGET, target)
            put(GOAL_CATEGORY, category)
            put(GOAL_DATE, startDate)
        }
        val rows = writableDatabase.update(
            TABLE_GOALS, cv, "$GOAL_ID=? AND $COL_USER_ID=?",
            arrayOf(goalId.toString(), userId.toString())
        )
        return rows > 0
    }
    // Convierte "dd/MM/yyyy" -> "yyyyMMdd" para comparar como texto
    private fun toYmdLegacy(ddMMyyyy: String): String =
        ddMMyyyy.substring(6, 10) + ddMMyyyy.substring(3, 5) + ddMMyyyy.substring(0, 2)

    fun getIncomesLast3Months(userId: Long): List<Movimiento> {
        val out = mutableListOf<Movimiento>()

        val cal = java.util.Calendar.getInstance()              // hoy
        cal.add(java.util.Calendar.MONTH, -3)                   // -3 meses
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        val limit = toYmdLegacy(sdf.format(cal.time))           // yyyyMMdd

        val sql = """
        SELECT $INCOME_DESC, $INCOME_AMOUNT, $INCOME_CATEGORY, $INCOME_DATE
        FROM $TABLE_INCOMES
        WHERE user_id = ?
          AND (substr($INCOME_DATE,7,4) || substr($INCOME_DATE,4,2) || substr($INCOME_DATE,1,2)) >= ?
        ORDER BY $INCOME_ID DESC
    """.trimIndent()

        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), limit)).use { c ->
            while (c.moveToNext()) {
                out.add(
                    Movimiento(
                        description = c.getString(0),
                        amount = c.getDouble(1),
                        category = c.getString(2),
                        date = c.getString(3)
                    )
                )
            }
        }
        return out
    }

    fun getExpensesLast3Months(userId: Long): List<Movimiento> {
        val out = mutableListOf<Movimiento>()

        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.MONTH, -3)
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        val limit = toYmdLegacy(sdf.format(cal.time))

        val sql = """
        SELECT $EXPENSE_DESC, $EXPENSE_AMOUNT, $EXPENSE_CATEGORY, $EXPENSE_DATE
        FROM $TABLE_EXPENSES
        WHERE user_id = ?
          AND (substr($EXPENSE_DATE,7,4) || substr($EXPENSE_DATE,4,2) || substr($EXPENSE_DATE,1,2)) >= ?
        ORDER BY $EXPENSE_ID DESC
    """.trimIndent()

        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), limit)).use { c ->
            while (c.moveToNext()) {
                out.add(
                    Movimiento(
                        description = c.getString(0),
                        amount = c.getDouble(1),
                        category = c.getString(2),
                        date = c.getString(3)
                    )
                )
            }
        }
        return out
    }
    // Modelo liviano para mostrar en la lista
    data class Mov(
        val description: String,
        val amount: Double,
        val date: String,
        val category: String?
    )

    fun getIncomesLast(userId: Long, limit: Int = 3): List<Mov> {
        val out = mutableListOf<Mov>()
        val sql = "SELECT $INCOME_DESC, $INCOME_AMOUNT, $INCOME_DATE, $INCOME_CATEGORY " +
                "FROM $TABLE_INCOMES WHERE user_id = ? ORDER BY $INCOME_ID DESC LIMIT ?"
        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), limit.toString())).use { c ->
            while (c.moveToNext()) {
                out.add(
                    Mov(
                        description = c.getString(0),
                        amount = c.getDouble(1),
                        date = c.getString(2),
                        category = c.getString(3)
                    )
                )
            }
        }
        return out
    }

    fun getExpensesLast(userId: Long, limit: Int = 3): List<Mov> {
        val out = mutableListOf<Mov>()
        val sql = "SELECT $EXPENSE_DESC, $EXPENSE_AMOUNT, $EXPENSE_DATE, $EXPENSE_CATEGORY " +
                "FROM $TABLE_EXPENSES WHERE user_id = ? ORDER BY $EXPENSE_ID DESC LIMIT ?"
        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), limit.toString())).use { c ->
            while (c.moveToNext()) {
                out.add(
                    Mov(
                        description = c.getString(0),
                        amount = c.getDouble(1),
                        date = c.getString(2),
                        category = c.getString(3)
                    )
                )
            }
        }
        return out
    }
    // ---------- UTIL FECHAS (YYYYMM a partir de dd/MM/yyyy) ----------
    private fun yyyymmExpr(colDate: String): String {
        // substr(col,7,4) = año, substr(col,4,2) = mes -> "YYYYMM"
        return "substr($colDate,7,4) || substr($colDate,4,2)"
    }

    /**
     * Devuelve movimientos de INGRESOS de los últimos [months] meses (incluye el mes actual).
     */
    fun getIncomesLastMonths(userId: Long, months: Int = 3): List<Movimiento> {
        val out = mutableListOf<Movimiento>()
        val sdf = java.text.SimpleDateFormat("yyyyMM", java.util.Locale.getDefault())

        // YYYYMM del primer mes incluido en la ventana (p.ej., actual - 2 meses)
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH, -(months - 1)) }
        val minYYYYMM = sdf.format(cal.time)

        val sql = """
        SELECT $INCOME_DESC, $INCOME_AMOUNT, $INCOME_CATEGORY, $INCOME_DATE
        FROM $TABLE_INCOMES
        WHERE user_id = ?
          AND CAST(${yyyymmExpr(INCOME_DATE)} AS INTEGER) >= ?
        ORDER BY $INCOME_DATE DESC
    """.trimIndent()

        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), minYYYYMM)).use { c ->
            while (c.moveToNext()) {
                out.add(
                    Movimiento(
                        description = c.getString(0),
                        amount = c.getDouble(1),
                        category = c.getString(2),
                        date = c.getString(3)
                    )
                )
            }
        }
        return out
    }

    /**
     * Devuelve movimientos de GASTOS de los últimos [months] meses (incluye el mes actual).
     */
    fun getExpensesLastMonths(userId: Long, months: Int = 3): List<Movimiento> {
        val out = mutableListOf<Movimiento>()
        val sdf = java.text.SimpleDateFormat("yyyyMM", java.util.Locale.getDefault())

        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH, -(months - 1)) }
        val minYYYYMM = sdf.format(cal.time)

        val sql = """
        SELECT $EXPENSE_DESC, $EXPENSE_AMOUNT, $EXPENSE_CATEGORY, $EXPENSE_DATE
        FROM $TABLE_EXPENSES
        WHERE user_id = ?
          AND CAST(${yyyymmExpr(EXPENSE_DATE)} AS INTEGER) >= ?
        ORDER BY $EXPENSE_DATE DESC
    """.trimIndent()

        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), minYYYYMM)).use { c ->
            while (c.moveToNext()) {
                out.add(
                    Movimiento(
                        description = c.getString(0),
                        amount = c.getDouble(1),
                        category = c.getString(2),
                        date = c.getString(3)
                    )
                )
            }
        }
        return out
    }

    /**
     * Borra automáticamente ingresos y gastos más antiguos que la ventana de [months] meses.
     * Útil para ejecutar en HomeActivity.onResume().
     */
    fun cleanupOldMovements(userId: Long, months: Int = 3) {
        val sdf = java.text.SimpleDateFormat("yyyyMM", java.util.Locale.getDefault())
        // Primer mes incluido en la ventana (actual - (months-1))
        val calMin = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH, -(months - 1)) }
        val minYYYYMM = sdf.format(calMin.time)

        // Todo lo que sea < minYYYYMM se elimina
        val whereIncomes = "user_id = ? AND CAST(${yyyymmExpr(INCOME_DATE)} AS INTEGER) < ?"
        val whereExpenses = "user_id = ? AND CAST(${yyyymmExpr(EXPENSE_DATE)} AS INTEGER) < ?"

        writableDatabase.apply {
            delete(TABLE_INCOMES, whereIncomes, arrayOf(userId.toString(), minYYYYMM))
            delete(TABLE_EXPENSES, whereExpenses, arrayOf(userId.toString(), minYYYYMM))
        }
    }
    /** Suma de lo ahorrado en metas. Si onlyActive=true, solo metas ACTIVAS */
    fun getTotalSavedInGoals(userId: Long, onlyActive: Boolean = true): Double {
        val extra = if (onlyActive) "AND $COL_STATUS='ACTIVE'" else ""
        readableDatabase.rawQuery(
            "SELECT SUM($COL_SAVED) FROM $TABLE_GOALS WHERE $COL_USER_ID=? $extra",
            arrayOf(userId.toString())
        ).use { c -> return if (c.moveToFirst()) c.getDouble(0) else 0.0 }
    }

    /** (Opcional) número de metas activas */
    fun getActiveGoalsCount(userId: Long): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_GOALS WHERE $COL_USER_ID=? AND $COL_STATUS='ACTIVE'",
            arrayOf(userId.toString())
        ).use { c -> return if (c.moveToFirst()) c.getInt(0) else 0 }
    }
    // Asegura que el usuario exista en la base de datos local
    fun ensureUserExists(email: String, name: String): Long {
        val existingId = getUserIdByEmail(email)
        if (existingId != null) return existingId

        val values = android.content.ContentValues().apply {
            put(COLUMN_EMAIL, email.trim().lowercase(Locale.getDefault()))
            put(COLUMN_NAME, name)
            put(COLUMN_PASSWORD, "firebase") // marcador para usuarios externos
        }
        val id = writableDatabase.insert(TABLE_USERS, null, values)
        return if (id != -1L) id else getUserIdByEmail(email) ?: -1L
    }
    // --------- MODELO RESUMEN ANUAL ---------
    data class MonthlyAnnualSummary(
        val month: Int,         // 1..12
        val incomes: Double,    // suma ingresos ese mes
        val expenses: Double,   // suma gastos ese mes
        val savings: Double     // ingresos - gastos (ese mes)
    )

    /**
     * Devuelve la lista de 12 meses (1..12) con ingresos, gastos y ahorro del año dado.
     * Si un mes no tiene movimientos, quedará en 0.0 (líneas planas hasta que empieces a usar la app).
     */
    fun getAnnualSummaryByMonth(userId: Long, year: Int): List<MonthlyAnnualSummary> {
        val incomesByMonth = mutableMapOf<Int, Double>()
        val expensesByMonth = mutableMapOf<Int, Double>()
        val yearStr = year.toString()

        // Ingresos agrupados por mes
        val sqlIncomes = """
        SELECT substr($INCOME_DATE,4,2) AS mm, SUM($INCOME_AMOUNT)
        FROM $TABLE_INCOMES
        WHERE $COL_USER_ID = ? AND substr($INCOME_DATE,7,4) = ?
        GROUP BY mm
    """.trimIndent()

        readableDatabase.rawQuery(sqlIncomes, arrayOf(userId.toString(), yearStr)).use { c ->
            while (c.moveToNext()) {
                val mm = c.getString(0).toIntOrNull() ?: continue
                val sum = c.getDouble(1)
                incomesByMonth[mm] = sum
            }
        }

        // Gastos agrupados por mes
        val sqlExpenses = """
        SELECT substr($EXPENSE_DATE,4,2) AS mm, SUM($EXPENSE_AMOUNT)
        FROM $TABLE_EXPENSES
        WHERE $COL_USER_ID = ? AND substr($EXPENSE_DATE,7,4) = ?
        GROUP BY mm
    """.trimIndent()

        readableDatabase.rawQuery(sqlExpenses, arrayOf(userId.toString(), yearStr)).use { c ->
            while (c.moveToNext()) {
                val mm = c.getString(0).toIntOrNull() ?: continue
                val sum = c.getDouble(1)
                expensesByMonth[mm] = sum
            }
        }

        val result = mutableListOf<MonthlyAnnualSummary>()
        for (month in 1..12) {
            val inc = incomesByMonth[month] ?: 0.0
            val exp = expensesByMonth[month] ?: 0.0
            val sav = inc - exp
            result.add(MonthlyAnnualSummary(month, inc, exp, sav))
        }
        return result
    }

    /** Total ingresos de un año */
    fun getTotalIncomesYear(userId: Long, year: Int): Double {
        val sql = """
        SELECT SUM($INCOME_AMOUNT)
        FROM $TABLE_INCOMES
        WHERE $COL_USER_ID = ? AND substr($INCOME_DATE,7,4) = ?
    """.trimIndent()
        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), year.toString())).use { c ->
            return if (c.moveToFirst()) c.getDouble(0) else 0.0
        }
    }

    /** Total gastos de un año */
    fun getTotalExpensesYear(userId: Long, year: Int): Double {
        val sql = """
        SELECT SUM($EXPENSE_AMOUNT)
        FROM $TABLE_EXPENSES
        WHERE $COL_USER_ID = ? AND substr($EXPENSE_DATE,7,4) = ?
    """.trimIndent()
        readableDatabase.rawQuery(sql, arrayOf(userId.toString(), year.toString())).use { c ->
            return if (c.moveToFirst()) c.getDouble(0) else 0.0
        }
    }

}
