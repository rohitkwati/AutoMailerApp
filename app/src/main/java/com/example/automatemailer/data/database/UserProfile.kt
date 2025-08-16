package com.example.automatemailer.data.database


import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val userName: String,
    val userEmail: String,
    val userPassword: String,
    val pdfPath: String? = null
)

