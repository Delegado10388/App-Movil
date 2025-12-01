package com.example.finsave

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.*
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.*
import com.facebook.*
import com.facebook.login.LoginResult
import org.json.JSONObject
import java.io.IOException
import okhttp3.*
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.GithubAuthProvider

class MainActivity : AppCompatActivity() {

    private lateinit var mAuth: FirebaseAuth
    private lateinit var googleClient: GoogleSignInClient
    private lateinit var callbackManager: CallbackManager
    private lateinit var dbHelper: DatabaseHelper

    private val RC_SIGN_IN = 100

    private val GITHUB_CLIENT_ID = "Ov23lisLDG9FTlTmNIR1"
    private val GITHUB_CLIENT_SECRET = "492db762a978f659239caa0c24fd10dffc99c786"
    private val GITHUB_REDIRECT_URI = "finsave://auth/callback"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        mAuth = FirebaseAuth.getInstance()
        callbackManager = CallbackManager.Factory.create()
        dbHelper = DatabaseHelper(this)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvRegister = findViewById<TextView>(R.id.tvRegister)
        val btnGoogle = findViewById<com.google.android.gms.common.SignInButton>(R.id.sign_in_button)
        val btnFacebook = findViewById<com.facebook.login.widget.LoginButton>(R.id.btnFacebookLogin)
        val btnGithub = findViewById<Button>(R.id.btnGithubLogin)

        // ---------------- GOOGLE ----------------
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleClient = GoogleSignIn.getClient(this, gso)

        btnGoogle.setOnClickListener {
            startActivityForResult(googleClient.signInIntent, RC_SIGN_IN)
        }

        // ---------------- FACEBOOK ----------------
        btnFacebook.setPermissions("email", "public_profile")
        btnFacebook.registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                val request = GraphRequest.newMeRequest(result.accessToken) { obj, _ ->
                    val name = obj?.optString("name")
                    val email = obj?.optString("email")
                    val photo = obj?.optJSONObject("picture")
                        ?.optJSONObject("data")
                        ?.optString("url")

                    handleFacebookToken(result.accessToken, name, email, photo)
                }

                request.parameters = Bundle().apply {
                    putString("fields", "id,name,email,picture.type(large)")
                }
                request.executeAsync()
            }

            override fun onCancel() {
                Toast.makeText(this@MainActivity, "Facebook cancelado", Toast.LENGTH_SHORT).show()
            }

            override fun onError(error: FacebookException) {
                Toast.makeText(this@MainActivity, "Facebook error: ${error.message}", Toast.LENGTH_LONG).show()
            }
        })

        // ---------------- GITHUB ----------------
        btnGithub.setOnClickListener {
            iniciarGithubLogin()
        }

        // ---------------- EMAIL / PASSWORD ----------------
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val pass = etPassword.text.toString().trim()

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = "Correo inválido"
                return@setOnClickListener
            }
            if (pass.isEmpty()) {
                etPassword.error = "Ingrese contraseña"
                return@setOnClickListener
            }

            mAuth.signInWithEmailAndPassword(email, pass)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {

                        val name = mAuth.currentUser?.displayName
                            ?: dbHelper.getUserNameByEmail(email)
                            ?: "Usuario"

                        // asegurar usuario
                        val userId = dbHelper.ensureUserExists(email, name)

                        // guardar ID
                        getSharedPreferences("FINSAVE_PREFS", MODE_PRIVATE)
                            .edit()
                            .putLong("USER_ID", userId)
                            .apply()

                        val i = Intent(this, HomeActivity::class.java)
                        i.putExtra("logged_email", email)
                        i.putExtra("user_name", name)
                        startActivity(i)
                        finish()

                    } else {
                        Toast.makeText(this, task.exception?.message, Toast.LENGTH_LONG).show()
                    }
                }
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    // ---------------- GOOGLE RESULT ----------------
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        callbackManager.onActivityResult(requestCode, resultCode, data)

        if (requestCode == RC_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val token = task.getResult(ApiException::class.java).idToken!!
                firebaseAuthWithGoogle(token)
            } catch (e: ApiException) {
                Toast.makeText(this, "Error Google: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)

        mAuth.signInWithCredential(credential)
            .addOnCompleteListener {
                if (it.isSuccessful) {

                    val user = mAuth.currentUser!!
                    val email = user.email ?: ""
                    val name = user.displayName ?: "Usuario"
                    val photo = user.photoUrl?.toString()

                    val userId = dbHelper.ensureUserExists(email, name)

                    getSharedPreferences("FINSAVE_PREFS", MODE_PRIVATE)
                        .edit()
                        .putLong("USER_ID", userId)
                        .apply()

                    val i = Intent(this, HomeActivity::class.java)
                    i.putExtra("user_name", name)
                    i.putExtra("logged_email", email)
                    i.putExtra("logged_photo_url", photo)
                    startActivity(i)
                    finish()
                }
            }
    }

    // ---------------- FACEBOOK LOGIN ----------------
    private fun handleFacebookToken(token: AccessToken, name: String?, email: String?, photoUrl: String?) {
        val credential = FacebookAuthProvider.getCredential(token.token)

        mAuth.signInWithCredential(credential).addOnCompleteListener { task ->
            if (task.isSuccessful) {

                val realEmail = email ?: "${token.userId}@facebook.com"
                val realName = name ?: "Usuario"

                val userId = dbHelper.ensureUserExists(realEmail, realName)

                getSharedPreferences("FINSAVE_PREFS", MODE_PRIVATE)
                    .edit()
                    .putLong("USER_ID", userId)
                    .apply()

                val i = Intent(this, HomeActivity::class.java)
                i.putExtra("user_name", realName)
                i.putExtra("logged_email", realEmail)
                i.putExtra("logged_photo_url", photoUrl ?: "")
                startActivity(i)
                finish()

            } else {
                Toast.makeText(this, "Facebook error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // ---------------- GITHUB OAUTH ----------------
    private fun iniciarGithubLogin() {
        val authUrl =
            "https://github.com/login/oauth/authorize" +
                    "?client_id=$GITHUB_CLIENT_ID" +
                    "&redirect_uri=$GITHUB_REDIRECT_URI" +
                    "&scope=read:user,user:email"

        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)))
    }

    override fun onResume() {
        super.onResume()
        val uri = intent?.data

        if (uri != null && uri.scheme == "finsave") {
            val code = uri.getQueryParameter("code")
            if (!code.isNullOrEmpty()) {
                intercambiarTokenGithub(code)
            }
        }
    }

    private fun intercambiarTokenGithub(code: String) {
        val url = "https://github.com/login/oauth/access_token"

        val body = FormBody.Builder()
            .add("client_id", GITHUB_CLIENT_ID)
            .add("client_secret", GITHUB_CLIENT_SECRET)
            .add("code", code)
            .add("redirect_uri", GITHUB_REDIRECT_URI)
            .build()

        val req = Request.Builder()
            .url(url)
            .post(body)
            .addHeader("Accept", "application/json")
            .build()

        OkHttpClient().newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}

            override fun onResponse(call: Call, response: Response) {
                val jsonString = response.body?.string() ?: return
                val json = JSONObject(jsonString)
                val token = json.optString("access_token")

                if (token.isNotEmpty()) {
                    obtenerPerfilGithub(token)
                }
            }
        })
    }

    private fun obtenerPerfilGithub(token: String) {
        val req = Request.Builder()
            .url("https://api.github.com/user")
            .addHeader("Authorization", "token $token")
            .build()

        OkHttpClient().newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}

            override fun onResponse(call: Call, response: Response) {
                val jsonString = response.body?.string() ?: return
                val json = JSONObject(jsonString)

                val githubName = json.optString("name", "GitHub User")
                val githubUser = json.optString("login", "githubUser")
                val githubAvatar = json.optString("avatar_url", "")

                runOnUiThread {
                    loginFirebaseConGithub(token, githubName, githubUser, githubAvatar)
                }
            }
        })
    }

    private fun loginFirebaseConGithub(token: String, githubName: String, githubUser: String, githubAvatar: String) {
        val credential = GithubAuthProvider.getCredential(token)

        mAuth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {

                    val firebaseUser = mAuth.currentUser
                    val email = firebaseUser?.email ?: "$githubUser@github.com"

                    val userId = dbHelper.ensureUserExists(email, githubName)

                    getSharedPreferences("FINSAVE_PREFS", MODE_PRIVATE)
                        .edit()
                        .putLong("USER_ID", userId)
                        .apply()

                    val i = Intent(this, HomeActivity::class.java)
                    i.putExtra("user_name", githubName)
                    i.putExtra("logged_email", email)
                    i.putExtra("logged_photo_url", githubAvatar)
                    startActivity(i)
                    finish()

                } else {
                    Toast.makeText(this, "GitHub error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }
}
