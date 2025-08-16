package com.example.automatemailer.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EmailTemplateDao {

    @Query("SELECT * FROM email_templates WHERE userId = :userId ORDER BY createdAt DESC")
    fun getAllTemplatesForUser(userId: Int): Flow<List<EmailTemplate>>

    @Query("SELECT * FROM email_templates WHERE id = :id AND userId = :userId")
    suspend fun getTemplateByIdForUser(id: Int, userId: Int): EmailTemplate?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: EmailTemplate)

    @Update
    suspend fun updateTemplate(template: EmailTemplate)

    @Delete
    suspend fun deleteTemplate(template: EmailTemplate)

    @Query("DELETE FROM email_templates WHERE id = :id AND userId = :userId")
    suspend fun deleteTemplateByIdForUser(id: Int, userId: Int)

    @Query("SELECT * FROM email_templates ORDER BY createdAt DESC")
    fun getAllTemplates(): Flow<List<EmailTemplate>>

    @Query("SELECT * FROM email_templates WHERE id = :id")
    suspend fun getTemplateById(id: Int): EmailTemplate?

    @Query("DELETE FROM email_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: Int)
}