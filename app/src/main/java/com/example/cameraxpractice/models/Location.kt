package com.example.cameraxpractice.models

data class Location(
    val us: USLocation? = null,
    val international: InternationalLocation? = null
)

data class USLocation(
    val zipCode: String
)

data class InternationalLocation(
    val countryName: String,
    val countryCode: String
)