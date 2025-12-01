package com.example.finsave

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.squareup.picasso.Picasso
import java.io.ByteArrayOutputStream

class PerfilActivity : AppCompatActivity() {

    private val PICK_IMAGE = 1
    private var selectedImageUri: Uri? = null

    private lateinit var imgProfile: ImageView
    private lateinit var etNombrePerfil: TextInputEditText
    private lateinit var etContactoPerfil: TextInputEditText
    private lateinit var etPasswordPerfil: TextInputEditText
    private lateinit var btnGuardarPerfil: Button
    private lateinit var btnCambiarFoto: Button
    private lateinit var btnRegresarPerfil: Button

    private var loggedEmail: String? = null
    private var loggedPhone: String? = null

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var firebaseAuth: FirebaseAuth

    private var currentName: String = ""
    private var currentPassword: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil)

        imgProfile = findViewById(R.id.imgProfile)
        etNombrePerfil = findViewById(R.id.etNombrePerfil)
        etContactoPerfil = findViewById(R.id.etContactoPerfil)
        etPasswordPerfil = findViewById(R.id.etPasswordPerfil)
        btnGuardarPerfil = findViewById(R.id.btnGuardarPerfil)
        btnCambiarFoto = findViewById(R.id.btnCambiarFoto)
        btnRegresarPerfil = findViewById(R.id.btnRegresarPerfil)

        dbHelper = DatabaseHelper(this)
        firebaseAuth = FirebaseAuth.getInstance()

        loggedEmail = intent.getStringExtra("logged_email")
        loggedPhone = intent.getStringExtra("logged_phone")

        etPasswordPerfil.setText("")
        etPasswordPerfil.hint = "*****"
        etContactoPerfil.isEnabled = false
        etContactoPerfil.isFocusable = false

        cargarDatosUsuario()

        btnCambiarFoto.setOnClickListener {
            val pick = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(pick, PICK_IMAGE)
        }

        btnGuardarPerfil.setOnClickListener { guardarCambios() }
        btnRegresarPerfil.setOnClickListener { finish() }
    }

    // ====================================================
    // 🔥 Cargar Datos (GitHub / Firebase / SQLite)
    // ====================================================
    private fun cargarDatosUsuario() {
        val user = firebaseAuth.currentUser

        if (user != null) {
            // ===============================
            // 🔥 DETECTAR LOGIN CON GITHUB
            // ===============================
            val githubProvider = user.providerData.firstOrNull { it.providerId == "github.com" }

            if (githubProvider != null) {
                val githubName = githubProvider.displayName ?: "Usuario GitHub"
                val githubEmail = githubProvider.email ?: "Sin correo"
                val githubUsername = githubProvider.uid.replace("github:", "")
                val githubAvatar = githubProvider.photoUrl?.toString()

                // Mostrar datos
                etNombrePerfil.setText("$githubName (@$githubUsername)")
                etContactoPerfil.setText(githubEmail)

                if (!githubAvatar.isNullOrEmpty()) {
                    Picasso.get().load(githubAvatar).into(imgProfile)
                }

                // No se puede cambiar contraseña ni foto si viene de GitHub
                etPasswordPerfil.isEnabled = false
                btnCambiarFoto.isEnabled = false

                return
            }
        }

        // Usuario normal: Email, Google, Facebook, o SQLite
        cargarDatosUsuarioNormal()
    }

    // ====================================================
    // 🔵 Cargar datos para login normal
    // ====================================================
    private fun cargarDatosUsuarioNormal() {
        val currentUser = firebaseAuth.currentUser

        if (currentUser != null && currentUser.email != null) {
            val email = currentUser.email!!
            val nombreFirebase = currentUser.displayName
            val nombreLocal = dbHelper.getUserNameByEmail(email)

            currentName = nombreLocal ?: nombreFirebase ?: "Usuario"

            etNombrePerfil.setText(currentName)
            etContactoPerfil.setText(email)

            currentPassword = dbHelper.getUserPasswordByEmail(email) ?: ""

            val photoUrl = currentUser.photoUrl
            if (photoUrl != null) {
                Picasso.get().load(photoUrl).into(imgProfile)
            } else {
                val imgBytes = dbHelper.getUserPhotoByEmail(email)
                if (imgBytes != null && imgBytes.isNotEmpty()) {
                    val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                    imgProfile.setImageBitmap(bmp)
                } else imgProfile.setImageResource(R.drawable.ic_profile_default)
            }

        } else if (!loggedEmail.isNullOrEmpty()) {
            etContactoPerfil.setText(loggedEmail)
            currentName = dbHelper.getUserNameByEmail(loggedEmail!!) ?: "Usuario"
            currentPassword = dbHelper.getUserPasswordByEmail(loggedEmail!!) ?: ""
            etNombrePerfil.setText(currentName)

            val imgBytes = dbHelper.getUserPhotoByEmail(loggedEmail!!)
            if (imgBytes != null && imgBytes.isNotEmpty()) {
                val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                imgProfile.setImageBitmap(bmp)
            } else imgProfile.setImageResource(R.drawable.ic_profile_default)

        } else if (!loggedPhone.isNullOrEmpty()) {
            etContactoPerfil.setText(loggedPhone)
            currentName = dbHelper.getUserNameByPhone(loggedPhone!!) ?: "Usuario"
            currentPassword = dbHelper.getUserPasswordByPhone(loggedPhone!!) ?: ""
            etNombrePerfil.setText(currentName)

            val imgBytes = dbHelper.getUserPhotoByPhone(loggedPhone!!)
            if (imgBytes != null && imgBytes.isNotEmpty()) {
                val bmp = BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                imgProfile.setImageBitmap(bmp)
            } else imgProfile.setImageResource(R.drawable.ic_profile_default)
        }
    }

    // ====================================================
    // 🔧 Guardar Cambios (solo usuarios NO GitHub)
    // ====================================================
    private fun guardarCambios() {
        val newName = etNombrePerfil.text.toString().trim()
        val newPasswordTyped = etPasswordPerfil.text.toString().trim()

        if (newName.isEmpty()) {
            Toast.makeText(this, "Ingresa un nombre válido", Toast.LENGTH_SHORT).show()
            return
        }

        val currentUser = firebaseAuth.currentUser
        var success = false

        if (currentUser != null && currentUser.email != null) {
            val email = currentUser.email!!

            // Actualizar nombre en Firebase
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(newName)
                .build()
            currentUser.updateProfile(profileUpdates)

            if (newPasswordTyped.isNotEmpty()) {
                if (currentPassword.isNotEmpty()) {
                    val credential = EmailAuthProvider.getCredential(email, currentPassword)
                    currentUser.reauthenticate(credential)
                        .addOnCompleteListener { reauth ->
                            if (reauth.isSuccessful) {
                                currentUser.updatePassword(newPasswordTyped)
                                    .addOnCompleteListener { updatePwd ->
                                        if (updatePwd.isSuccessful) {
                                            dbHelper.updateUserByEmail(email, newName, newPasswordTyped)
                                            currentPassword = newPasswordTyped
                                            finishWithResult(newName)
                                        } else {
                                            Toast.makeText(this, "Error al actualizar contraseña", Toast.LENGTH_LONG).show()
                                        }
                                    }
                            }
                        }
                    return
                }
            } else {
                dbHelper.updateUserByEmail(email, newName, currentPassword)
                success = true
            }

        } else if (!loggedEmail.isNullOrEmpty()) {
            val finalPassword = if (newPasswordTyped.isEmpty()) currentPassword else newPasswordTyped
            success = dbHelper.updateUserByEmail(loggedEmail!!, newName, finalPassword)
            if (success && newPasswordTyped.isNotEmpty()) currentPassword = newPasswordTyped

        } else if (!loggedPhone.isNullOrEmpty()) {
            val finalPassword = if (newPasswordTyped.isEmpty()) currentPassword else newPasswordTyped
            success = dbHelper.updateUserByPhone(loggedPhone!!, newName, finalPassword)
            if (success && newPasswordTyped.isNotEmpty()) currentPassword = newPasswordTyped
        }

        // Guardar foto si cambió
        selectedImageUri?.let { uri ->
            val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            val bytes = stream.toByteArray()

            when {
                !loggedEmail.isNullOrEmpty() -> dbHelper.updateUserPhotoByEmail(loggedEmail!!, bytes)
                !loggedPhone.isNullOrEmpty() -> dbHelper.updateUserPhotoByPhone(loggedPhone!!, bytes)
                currentUser != null && currentUser.email != null -> dbHelper.updateUserPhotoByEmail(currentUser.email!!, bytes)
            }
        }

        if (success) finishWithResult(newName)
        else Toast.makeText(this, "No se pudo actualizar", Toast.LENGTH_SHORT).show()
    }

    private fun finishWithResult(newName: String) {
        currentName = newName
        etPasswordPerfil.setText("")
        etPasswordPerfil.hint = "*****"

        val resultIntent = Intent()
        resultIntent.putExtra("updated_name", newName)
        setResult(Activity.RESULT_OK, resultIntent)

        Toast.makeText(this, "Datos actualizados correctamente", Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            selectedImageUri = data.data
            imgProfile.setImageURI(selectedImageUri)
        }
    }
}
