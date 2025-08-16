package com.example.automatemailer.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "email_templates",
    foreignKeys = [
        ForeignKey(
            entity = UserProfile::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["userId"])]
)
data class EmailTemplate(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val templateName: String,
    val subject: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)