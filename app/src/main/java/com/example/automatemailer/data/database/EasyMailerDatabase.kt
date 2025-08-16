package com.example.automatemailer.data.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserProfile::class, EmailTemplate::class],
    version = 2,
    exportSchema = false
)
abstract class EasyMailerDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun emailTemplateDao(): EmailTemplateDao
}