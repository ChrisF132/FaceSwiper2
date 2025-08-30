package com.example.cameraxpractice

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity

import com.example.cameraxpractice.models.LoginRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.Toast

class LoginActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loginscreen)





        sessionManager = SessionManager(this)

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

        val emailEditText = findViewById<EditText>(R.id.TextBox)
        val loginButton = findViewById<Button>(R.id.loginButton)
        val buttonBack = findViewById<Button>(R.id.backButton)
        
        // Test API connectivity on app start
        testApiConnectivity()

        loginButton.setOnClickListener {
            val email = emailEditText.text.toString().trim()

            // Validate input
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Disable button to prevent multiple clicks
            loginButton.isEnabled = false
            loginButton.text = "Logging in..."

            val request = LoginRequest(email)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    Log.d("LoginActivity", "Starting login for: $email")
                    val response = ApiClient.instance.login(request)
                    Log.d("LoginActivity", "Login response: ${response.code()}")
                    
                    if (response.isSuccessful) {
                        response.body()?.let { loginResponse ->
                            Log.d("LoginActivity", "Login successful, saving session")
                            sessionManager.saveSession(loginResponse.session)
                            
                            withContext(Dispatchers.Main) {
                                val intent = Intent(this@LoginActivity, MainActivity::class.java)
                                startActivity(intent)
                                finish()
                            }
                        } ?: run {
                            Log.e("LoginActivity", "Login response body is null")
                            withContext(Dispatchers.Main) {
                                loginButton.isEnabled = true
                                loginButton.text = "Login"
                                Toast.makeText(this@LoginActivity, "Login failed: No session data received", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorMsg = response.errorBody()?.string() ?: "Unknown error"
                        Log.e("LoginActivity", "Login error: $errorMsg")
                        withContext(Dispatchers.Main) {
                            loginButton.isEnabled = true
                            loginButton.text = "Login"
                            Toast.makeText(this@LoginActivity, "Login failed: $errorMsg", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    Log.e("LoginActivity", "Exception: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        loginButton.isEnabled = true
                        loginButton.text = "Login"
                        Toast.makeText(this@LoginActivity, "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        buttonBack.setOnClickListener {
            val intent = Intent(this, LoginScreenActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
    
    private fun testApiConnectivity() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d("LoginActivity", "Testing API connectivity...")
                val response = ApiClient.instance.healthCheck()
                Log.d("LoginActivity", "Health check response: ${response.code()}")
                
//                withContext(Dispatchers.Main) {
//                    if (response.isSuccessful) {
//                        Toast.makeText(this@LoginActivity, "✅ Backend connected", Toast.LENGTH_SHORT).show()
//                    } else {
//                        Toast.makeText(this@LoginActivity, "⚠️ Backend connection issue: ${response.code()}", Toast.LENGTH_LONG).show()
//                    }
//                }
            } catch (e: Exception) {
                Log.e("LoginActivity", "API connectivity test failed: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@LoginActivity, "❌ Network error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}