package com.example.cameraxpractice.models

import com.google.gson.annotations.SerializedName

data class User(
    val id: String?,
    val email: String,
    val firstName: String,
    val lastName: String,
    val age: Int?,
    val gender: String?,
    val dateOfBirth: String?,
    val disabilityStatus: String?,
    val location: Location,
    @SerializedName("is_email_verified")
    val isEmailVerified: Int = 0
)