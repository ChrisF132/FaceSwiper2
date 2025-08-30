package com.example.cameraxpractice.models

data class LoginResponse(
    val message: String,
    val user: User,
    val session: Session
)