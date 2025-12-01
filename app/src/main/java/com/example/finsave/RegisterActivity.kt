package com.example.finsave

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.*
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.facebook.*
import com.facebook.login.LoginResult
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.*
import java.net.HttpURLConnection
import java.net.URL

class RegisterActivity : AppCompatActivity() {

    private val GITHUB_CLIENT_ID = "Ov23lisLDG9FTlTmNIR1"
    private val GITHUB_CLIENT_SECRET = "492db762a978f659239caa0c24fd10dffc99c786"
    private val GITHUB_REDIRECT_URI = "finsave://auth/callback"

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var callbackManager: CallbackManager
    private lateinit var db: DatabaseHelper

    private lateinit var edtName: EditText
    private lateinit var edtEmail: EditText
    private lateinit var edtPass: EditText
    private lateinit var edtConfirm: EditText
    private lateinit var btnRegister: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = DatabaseHelper(this)

        // -------------------------
        // 🔹 Inicializa vistas
        // -------------------------
        edtName = findViewById(R.id.etEmail2)
        edtEmail = findViewById(R.id.etEmail)
        edtPass = findViewById(R.id.etPassword)
        edtConfirm = findViewById(R.id.etPassword2)
        btnRegister = findViewById(R.id.btnLogin)

        // -------------------------
        // 🔹 Registro con correo
        // -------------------------
        btnRegister.setOnClickListener {
            val name = edtName.text.toString().trim()
            val email = edtEmail.text.toString().trim()
            val pass = edtPass.text.toString().trim()
            val confirm = edtConfirm.text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pass != confirm) {
                Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            registrarCorreo(name, email, pass)
        }

        // -------------------------
        // 🔹 GOOGLE SIGN IN
        // -------------------------
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        findViewById<com.google.android.gms.common.SignInButton>(R.id.sign_in_button)
            .setOnClickListener { signInGoogle() }

        // -------------------------
        // 🔹 FACEBOOK LOGIN
        // -------------------------
        callbackManager = CallbackManager.Factory.create()
        val fbButton = findViewById<com.facebook.login.widget.LoginButton>(R.id.btnFacebookLogin)
        fbButton.setPermissions("email", "public_profile")

        fbButton.registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                Toast.makeText(this@RegisterActivity, "Login con Facebook exitoso", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this@RegisterActivity, HomeActivity::class.java))
                finish()
            }

            override fun onCancel() {
                Toast.makeText(this@RegisterActivity, "Login cancelado", Toast.LENGTH_SHORT).show()
            }

            override fun onError(error: FacebookException) {
                Toast.makeText(this@RegisterActivity, "Error: ${error.message}", Toast.LENGTH_LONG).show()
            }
        })

        // -------------------------
        // 🔹 GITHUB LOGIN
        // -------------------------
        val githubButton = findViewById<Button>(R.id.btnGithubLogin)
        githubButton.setOnClickListener { iniciarSesionConGitHub() }

        // -------------------------
        // 🔹 CALLBACK GitHub OAuth
        // -------------------------
        val uri = intent?.data
        if (uri != null && uri.scheme == "finsave") {
            val code = uri.getQueryParameter("code")
            if (code != null) {
                Toast.makeText(this, "GitHub Code recibido 🎉", Toast.LENGTH_SHORT).show()
                intercambiarCodePorToken(code)
            }
        }
    }

    // ================================================================
    // 🔥 1. GITHUB → ABRIR LOGIN
    // ================================================================
    private fun iniciarSesionConGitHub() {
        val url =
            "https://github.com/login/oauth/authorize?client_id=$GITHUB_CLIENT_ID&scope=read:user,user:email&redirect_uri=$GITHUB_REDIRECT_URI"

        startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
    }

    // ================================================================
    // 🔥 2. GITHUB → INTERCAMBIAR CODE POR ACCESS TOKEN
    // ================================================================
    private fun intercambiarCodePorToken(code: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tokenUrl = URL("https://github.com/login/oauth/access_token")
                val conn = tokenUrl.openConnection() as HttpURLConnection

                conn.requestMethod = "POST"
                conn.setRequestProperty("Accept", "application/json")
                conn.doOutput = true

                val params =
                    "client_id=$GITHUB_CLIENT_ID&client_secret=$GITHUB_CLIENT_SECRET&code=$code&redirect_uri=$GITHUB_REDIRECT_URI"

                conn.outputStream.write(params.toByteArray())

                val response = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(response)
                val accessToken = json.getString("access_token")

                obtenerDatosDeGitHub(accessToken)

            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@RegisterActivity, "Error GitHub Token: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // ================================================================
    // 🔥 3. OBTENER NOMBRE, EMAIL Y AVATAR DEL USUARIO GITHUB
    // ================================================================
    private fun obtenerDatosDeGitHub(accessToken: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = URL("https://api.github.com/user")
                val conn = url.openConnection() as HttpURLConnection
                conn.setRequestProperty("Authorization", "token $accessToken")

                val response = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(response)

                val name = json.optString("name", "Usuario GitHub")
                val username = json.getString("login")
                val avatar = json.optString("avatar_url", "")
                val emailGithub = obtenerEmailDeGitHub(accessToken)

                // Guardar en SQLite
                db.insertUser(emailGithub, username, name, "github_auth")

                runOnUiThread {
                    Toast.makeText(this@RegisterActivity, "Login con GitHub exitoso 🎉", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this@RegisterActivity, HomeActivity::class.java))
                    finish()
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ================================================================
    // 🔥 4. GitHub requiere otro endpoint para obtener email real
    // ================================================================
    private fun obtenerEmailDeGitHub(token: String): String {
        return try {
            val url = URL("https://api.github.com/user/emails")
            val conn = url.openConnection() as HttpURLConnection
            conn.setRequestProperty("Authorization", "token $token")

            val response = conn.inputStream.bufferedReader().readText()

            val array = JSONObject("{\"emails\":$response}").getJSONArray("emails")

            for (i in 0 until array.length()) {
                val e = array.getJSONObject(i)
                if (e.getBoolean("primary")) return e.getString("email")
            }

            ""
        } catch (e: Exception) {
            ""
        }
    }

    // ================================================================
    // 🔥 REGISTRO NORMAL + GOOGLE
    // ================================================================
    private fun registrarCorreo(name: String, email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    user?.updateProfile(profileUpdates)

                    db.insertUser(email, null, name, password)

                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun signInGoogle() {
        startActivityForResult(googleSignInClient.signInIntent, 1001)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        callbackManager.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 1001) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val account = task.getResult(ApiException::class.java)
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: ApiException) {
                Toast.makeText(this, "Error Google Sign-In: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    val name = user?.displayName ?: "Usuario"
                    val email = user?.email ?: ""

                    db.insertUser(null, email, name, "google_auth")

                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                }
            }
    }
}
