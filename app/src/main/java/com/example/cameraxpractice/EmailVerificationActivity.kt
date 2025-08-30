package com.example.cameraxpractice

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.example.cameraxpractice.models.EmailVerificationRequest
import com.example.cameraxpractice.models.LoginRequest
import com.example.cameraxpractice.models.User
import com.example.cameraxpractice.models.Location
import com.example.cameraxpractice.models.USLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EmailVerificationActivity : AppCompatActivity() {
    
    private lateinit var sessionManager: SessionManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_email_verification)

        sessionManager = SessionManager(this)
        val email = intent.getStringExtra("email")
        val firstName = intent.getStringExtra("firstName")
        val lastName = intent.getStringExtra("lastName")
        val age = intent.getIntExtra("age", 25)
        val gender = intent.getStringExtra("gender")
        val dateOfBirth = intent.getStringExtra("dateOfBirth")
        val disabilityStatus = intent.getStringExtra("disabilityStatus")
        val pinEditText = findViewById<EditText>(R.id.pinEditText)
        val verifyButton = findViewById<Button>(R.id.verifyButton)

        verifyButton.setOnClickListener {
            val pin = pinEditText.text.toString().trim()
            
            if (pin.isEmpty()) {
                Toast.makeText(this, "Please enter the PIN", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            if (email != null) {
                // Disable button to prevent multiple clicks
                verifyButton.isEnabled = false
                verifyButton.text = "Verifying..."
                
                val request = EmailVerificationRequest(email, pin)
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // First verify the email
                        val verifyResponse = ApiClient.instance.verifyEmail(request)
                        if (verifyResponse.isSuccessful) {
                            Log.d("EmailVerificationActivity", "Email verified, now creating user")
                            
                            // Create the user after successful verification
                            val user = User(
                                id = null,
                                email = email,
                                firstName = firstName ?: "User",
                                lastName = lastName ?: "Name",
                                age = age,
                                gender = gender ?: "Prefer not to say",
                                dateOfBirth = dateOfBirth ?: "1999-01-01",
                                disabilityStatus = disabilityStatus ?: "Prefer not to say",
                                location = Location(us = USLocation(zipCode = "12345")),
                                isEmailVerified = 0
                            )
                            
                            val userResponse = ApiClient.instance.registerUser(user)
                            if (userResponse.isSuccessful) {
                                Log.d("EmailVerificationActivity", "User created successfully, logging in")
                                
                                // Then automatically log the user in
                                val loginRequest = LoginRequest(email)
                                val loginResponse = ApiClient.instance.login(loginRequest)
                                if (loginResponse.isSuccessful) {
                                    loginResponse.body()?.let { response ->
                                        sessionManager.saveSession(response.session)
                                        withContext(Dispatchers.Main) {
                                            val intent = Intent(this@EmailVerificationActivity, MainActivity::class.java)
                                            startActivity(intent)
                                            finish()
                                        }
                                    }
                                } else {
                                    val loginError = loginResponse.errorBody()?.string() ?: "Unknown error"
                                    Log.e("EmailVerificationActivity", "Login error: $loginError")
                                    withContext(Dispatchers.Main) {
                                        verifyButton.isEnabled = true
                                        verifyButton.text = "Verify"
                                        Toast.makeText(this@EmailVerificationActivity, "Login failed: $loginError", Toast.LENGTH_LONG).show()
                                    }
                                }
                            } else {
                                val userError = userResponse.errorBody()?.string() ?: "Unknown error"
                                val statusCode = userResponse.code()
                                Log.e("EmailVerificationActivity", "User creation error ($statusCode): $userError")
                                
                                val userMessage = when (statusCode) {
                                    502 -> "Server temporarily unavailable. Your email is verified, please try logging in directly."
                                    400 -> "Email already registered. Please try logging in."
                                    else -> "Failed to create account. Please try logging in with your email."
                                }
                                
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(this@EmailVerificationActivity, userMessage, Toast.LENGTH_LONG).show()
                                    // Navigate back to login since email is verified
                                    val intent = Intent(this@EmailVerificationActivity, LoginActivity::class.java)
                                    startActivity(intent)
                                    finish()
                                }
                            }
                        } else {
                            val verifyError = verifyResponse.errorBody()?.string() ?: "Unknown error"
                            Log.e("EmailVerificationActivity", "Verification error: $verifyError")
                            withContext(Dispatchers.Main) {
                                verifyButton.isEnabled = true
                                verifyButton.text = "Verify"
                                Toast.makeText(this@EmailVerificationActivity, "Invalid or expired PIN. Please try again.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("EmailVerificationActivity", "Exception: ${e.message}", e)
                        withContext(Dispatchers.Main) {
                            verifyButton.isEnabled = true
                            verifyButton.text = "Verify"
                            Toast.makeText(this@EmailVerificationActivity, "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }
}