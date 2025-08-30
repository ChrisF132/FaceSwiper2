package com.example.cameraxpractice.models

data class GoogleSignInRequest(
    val idToken: String,
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val age: Int? = null,
    val gender: String? = null,
    val dateOfBirth: String? = null,
    val disabilityStatus: String? = null,
    val location: Location? = null
)