package com.example.cameraxpractice.models

data class EmailVerificationRequest(
    val email: String,
    val pin: String
)