package com.example.cameraxpractice

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.*
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CredentialManager

import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.launch

import com.example.cameraxpractice.models.GoogleSignInRequest
import com.example.cameraxpractice.models.Session
import com.example.cameraxpractice.models.Location
import com.example.cameraxpractice.models.USLocation
import com.example.cameraxpractice.models.LoginRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class LoginScreenActivity : AppCompatActivity() {
    var signInSuccessful = false
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        sessionManager = SessionManager(this)



        val buttonOverride = findViewById<Button>(R.id.DevOverride)
        val buttonLogIn = findViewById<Button>(R.id.Login)
        val buttonLogInGoogle = findViewById<Button>(R.id.LoginGoogle)
        val buttonCreateAccount = findViewById<Button>(R.id.createAccount)


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.navigationBars() or WindowInsets.Type.statusBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                (View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        }




        //Dev Override Button
        buttonOverride.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }

        //Login button
        buttonLogIn.setOnClickListener {
            Log.d("TestClicker", "Reached here.")
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }

        buttonCreateAccount.setOnClickListener {
            val intent = Intent(this, CreateAccountActivity::class.java)
            startActivity(intent)
        }

        //Log in with Google button
        buttonLogInGoogle.setOnClickListener {
            Log.d("testingLogin", "Button Pressed.")
            val googleIdOption: GetGoogleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)  // Allow new sign-ins
                .setServerClientId(getString(R.string.google_oauth_client_id))
                .setAutoSelectEnabled(false)
                .build()

            val credentialManager = CredentialManager.create(this)

            val request: GetCredentialRequest = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()


            lifecycleScope.launch {
                try {
                    Log.d("testingLogin", "Reached Lifecycle scope.")
                    val result = credentialManager.getCredential(
                        request = request,
                        context = this@LoginScreenActivity,
                    )
                    handleSignIn(result)

                    if(signInSuccessful == true) {
                        val intent = Intent(this@LoginScreenActivity, MainActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                } catch (e: GetCredentialException) {
                    // Handle failure
                    e.printStackTrace()
                    Log.e("testingLogin", "Exception caught", e)
                    
                    // Show helpful error message
                    runOnUiThread {
                        android.widget.Toast.makeText(
                            this@LoginScreenActivity,
                            "No Google accounts found. Please add a Google account in Settings > Accounts > Add Account > Google",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

    }

    fun handleSignIn(result: GetCredentialResponse) {
        // Handle the successfully returned credential.
        Log.d("testingLogin", "Reached handleSignIn.")
        val credential = result.credential

        when (credential) {
            is CustomCredential -> {
                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    try {
                        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                        val googleIdToken = googleIdTokenCredential.idToken
                        Log.d("token5", googleIdToken)
                        val request = GoogleSignInRequest(
                            idToken = googleIdToken,
                            email = googleIdTokenCredential.id, // Use Google email
                            firstName = googleIdTokenCredential.givenName,
                            lastName = googleIdTokenCredential.familyName,
                            age = 25, // Default age
                            gender = "Prefer not to say",
                            dateOfBirth = "1999-01-01",
                            disabilityStatus = "Prefer not to say",
                            location = Location(us = USLocation(zipCode = "12345"))
                        )
                        
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val response = ApiClient.instance.googleSignIn(request)
                                if (response.isSuccessful) {
                                    response.body()?.let { user ->
                                        Log.d("GoogleSignIn", "User created/found: ${user.email}")
                                        // Now login the user to get session tokens
                                        val loginRequest = LoginRequest(user.email)
                                        val loginResponse = ApiClient.instance.login(loginRequest)
                                        
                                        if (loginResponse.isSuccessful) {
                                            loginResponse.body()?.let { loginResult ->
                                                sessionManager.saveSession(loginResult.session)
                                                signInSuccessful = true
                                            }
                                        } else {
                                            Log.e("GoogleSignIn", "Login after Google signin failed: ${loginResponse.errorBody()?.string()}")
                                        }
                                    }
                                } else {
                                    Log.e("LoginScreenActivity", "Google Sign In Error: ${response.errorBody()?.string()}")
                                }
                            } catch (e: Exception) {
                                Log.e("LoginScreenActivity", "Exception: ${e.message}")
                            }
                        }
                    } catch (e: GoogleIdTokenParsingException) {
                        Log.e("GoogleSignInIssues", "Received an invalid google id token response", e)
                    }
                } else {
                    // Catch any unrecognized custom credential type here.
                    Log.e("GoogleSignInIssues", "Unexpected type of credential")
                }
            }

            else -> {
                // Catch any unrecognized credential type here.
                Log.e("GoogleSignInIssues", "Unexpected type of credential")
            }
        }
    }

}