package com.example.finsave

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.firestore.ktx.toObjects
import kotlinx.coroutines.tasks.await


class FirebaseDatabaseHelper {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    // --- Estructura de colecciones:
    // users/{uid}/incomes
    // users/{uid}/expenses
    // users/{uid}/goals

    suspend fun registerUser(name: String, email: String, password: String): Boolean {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: return false

            val user = hashMapOf(
                "name" to name,
                "email" to email,
                "photoUrl" to "https://cdn-icons-png.flaticon.com/512/3106/3106921.png",
                "createdAt" to System.currentTimeMillis()
            )

            firestore.collection("users").document(uid).set(user).await()
            true
        } catch (e: Exception) {
            Log.e("FirebaseDB", "Error al registrar usuario", e)
            false
        }
    }

    suspend fun loginUser(email: String, password: String): Boolean {
        return try {
            auth.signInWithEmailAndPassword(email, password).await()
            true
        } catch (e: Exception) {
            Log.e("FirebaseDB", "Error de login", e)
            false
        }
    }

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    suspend fun getUserName(): String? {
        val uid = auth.currentUser?.uid ?: return null
        val doc = firestore.collection("users").document(uid).get().await()
        return doc.getString("name")
    }

    suspend fun updateUserName(newName: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            firestore.collection("users").document(uid).update("name", newName).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun updateUserPhoto(newUrl: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            firestore.collection("users").document(uid).update("photoUrl", newUrl).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    // --- Movimientos (Ingresos / Gastos)

    suspend fun insertIncome(description: String, amount: Double, category: String?, date: String) {
        val uid = auth.currentUser?.uid ?: return
        val data = hashMapOf(
            "description" to description,
            "amount" to amount,
            "category" to category,
            "date" to date
        )
        firestore.collection("users").document(uid)
            .collection("incomes").add(data).await()
    }

    suspend fun insertExpense(description: String, amount: Double, category: String?, date: String) {
        val uid = auth.currentUser?.uid ?: return
        val data = hashMapOf(
            "description" to description,
            "amount" to amount,
            "category" to category,
            "date" to date
        )
        firestore.collection("users").document(uid)
            .collection("expenses").add(data).await()
    }

    // --- Metas

    data class Goal(
        val name: String = "",
        val description: String? = null,
        val target: Double = 0.0,
        val category: String? = null,
        val startDate: String = "",
        val saved: Double = 0.0,
        val status: String = "ACTIVE"
    )

    suspend fun insertGoal(goal: Goal) {
        val uid = auth.currentUser?.uid ?: return
        firestore.collection("users").document(uid)
            .collection("goals").add(goal).await()
    }

    suspend fun getGoals(): List<Goal> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        val snapshot = firestore.collection("users").document(uid)
            .collection("goals").get().await()
        return snapshot.toObjects()
    }

    suspend fun addContributionToGoal(goalId: String, amount: Double) {
        val uid = auth.currentUser?.uid ?: return
        val docRef = firestore.collection("users").document(uid)
            .collection("goals").document(goalId)

        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            val saved = snapshot.getDouble("saved") ?: 0.0
            val target = snapshot.getDouble("target") ?: 0.0
            val newSaved = saved + amount
            val newStatus = if (newSaved >= target) "COMPLETED" else "ACTIVE"

            transaction.update(docRef, mapOf("saved" to newSaved, "status" to newStatus))
        }.await()
    }
}
