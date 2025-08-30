package com.example.cameraxpractice.models

data class Session(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: String
)