package com.example.cameraxpractice

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

import android.util.Log
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.AdapterView

import com.example.cameraxpractice.models.User
import com.example.cameraxpractice.models.SendVerificationEmailRequest
import com.example.cameraxpractice.models.Location
import com.example.cameraxpractice.models.USLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.widget.EditText
import android.widget.Toast
import kotlinx.coroutines.withContext

class CreateAccountActivity : AppCompatActivity() {

    private var selectedGender: String? = null
    private var selectedDisability: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_createaccount)


        val buttonDate = findViewById<Button>(R.id.textTesting)
        val buttonBack = findViewById<Button>(R.id.loginButton)
        val genderSpinner = findViewById<Spinner>(R.id.genderSpinner)
        val disabilitySpinner = findViewById<Spinner>(R.id.disabilitySpinner)
        val continueButton = findViewById<Button>(R.id.Login)
        val firstNameEditText = findViewById<EditText>(R.id.FirstNameBox)
        val lastNameEditText = findViewById<EditText>(R.id.LastNameBox)
        val emailEditText = findViewById<EditText>(R.id.EmailBox)

        buttonDate.setOnClickListener {
            showDatePickerDialog(buttonDate)
        }

        buttonBack.setOnClickListener {
            val intent = Intent(this, LoginScreenActivity::class.java)
            startActivity(intent)
            finish()
        }

        continueButton.setOnClickListener {
            val firstName = firstNameEditText.text.toString()
            val lastName = lastNameEditText.text.toString()
            val email = emailEditText.text.toString()

            val user = User(
                id = null, // The backend will generate the ID
                email = email,
                firstName = firstName,
                lastName = lastName,
                age = 25, // Default age
                gender = selectedGender ?: "Prefer not to say",
                dateOfBirth = "1999-01-01", // Default date
                disabilityStatus = selectedDisability ?: "Prefer not to say",
                location = Location(us = USLocation(zipCode = "12345")),
                isEmailVerified = 0
            )

            // Validate input
            if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Disable button to prevent multiple clicks
            continueButton.isEnabled = false
            continueButton.text = "Creating Account..."

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    Log.d("CreateAccountActivity", "Starting verification email for: $email")
                    
                    // First, send verification email
                    val emailRequest = SendVerificationEmailRequest(email)
                    val emailResponse = ApiClient.instance.sendVerificationEmail(emailRequest)
                    Log.d("CreateAccountActivity", "Email verification response: ${emailResponse.code()}")
                    
                    if (emailResponse.isSuccessful) {
                        Log.d("CreateAccountActivity", "Verification email sent successfully")
                        
                        // Navigate to email verification screen with user data
                        withContext(Dispatchers.Main) {
                            val intent = Intent(this@CreateAccountActivity, EmailVerificationActivity::class.java)
                            intent.putExtra("email", email)
                            intent.putExtra("firstName", firstName)
                            intent.putExtra("lastName", lastName) 
                            intent.putExtra("age", 25)
                            intent.putExtra("gender", selectedGender ?: "Prefer not to say")
                            intent.putExtra("dateOfBirth", "1999-01-01")
                            intent.putExtra("disabilityStatus", selectedDisability ?: "Prefer not to say")
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        val errorMsg = emailResponse.errorBody()?.string() ?: "Unknown error"
                        val statusCode = emailResponse.code()
                        Log.e("CreateAccountActivity", "Error sending verification email (${statusCode}): $errorMsg")
                        
                        val userMessage = when (statusCode) {
                            502 -> "Server temporarily unavailable. Please try again in a few minutes."
                            500 -> "Server error. Please try again later."
                            400 -> "Invalid email or email already registered."
                            else -> "Failed to send verification email: ${errorMsg.take(100)}"
                        }
                        
                        withContext(Dispatchers.Main) {
                            continueButton.isEnabled = true
                            continueButton.text = "Continue to Email Verification"
                            Toast.makeText(this@CreateAccountActivity, userMessage, Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    Log.e("CreateAccountActivity", "Exception: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        continueButton.isEnabled = true
                        continueButton.text = "Continue to Email Verification"
                        Toast.makeText(this@CreateAccountActivity, "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        // Gender Spinner
        ArrayAdapter.createFromResource(
            this,
            R.array.gender_array,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            genderSpinner.adapter = adapter
        }

        genderSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                selectedGender = parent.getItemAtPosition(position).toString()
                Log.d("CreateAccountActivity", "Selected gender: $selectedGender")
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                // Another interface callback
            }
        }

        // Disability Spinner
        ArrayAdapter.createFromResource(
            this,
            R.array.disability_array,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            disabilitySpinner.adapter = adapter
        }

        disabilitySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                selectedDisability = parent.getItemAtPosition(position).toString()
                Log.d("CreateAccountActivity", "Selected disability: $selectedDisability")
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                // Another interface callback
            }
        }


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


    }
    private fun showDatePickerDialog(button: Button) {
        val calendar = Calendar.getInstance()
        val year = 2000
        val month = 0
        val day = 1

        val datePickerDialog = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                val formatted = "${selectedMonth + 1}/$selectedDay/$selectedYear"
                button.text = formatted
            },
            year, month, day
        )

        // Force spinner mode (iOS-like wheels)
        try {
            datePickerDialog.datePicker.calendarViewShown = false
        } catch (e: Exception) {
            e.printStackTrace()
        }

        datePickerDialog.show()
    }

}