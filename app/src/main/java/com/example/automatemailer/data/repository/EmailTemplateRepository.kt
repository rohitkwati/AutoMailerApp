package com.example.automatemailer.data.repository

import com.example.automatemailer.data.database.EmailTemplate
import com.example.automatemailer.data.database.EmailTemplateDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmailTemplateRepository @Inject constructor(
    private val emailTemplateDao: EmailTemplateDao,
    private val userRepository: UserRepository // NEW: Inject UserRepository
) {

    // NEW: Get templates for current user only
    suspend fun getAllTemplatesForCurrentUser(): Flow<List<EmailTemplate>> {
        val currentUser = userRepository.getUserProfile()
        return if (currentUser != null) {
            emailTemplateDao.getAllTemplatesForUser(currentUser.id)
        } else {
            // Return empty flow if no user is logged in
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }

    // NEW: Get template by ID for current user only
    suspend fun getTemplateByIdForCurrentUser(id: Int): EmailTemplate? {
        val currentUser = userRepository.getUserProfile()
        return if (currentUser != null) {
            emailTemplateDao.getTemplateByIdForUser(id, currentUser.id)
        } else {
            null
        }
    }

    // NEW: Insert template with current user ID
    suspend fun insertTemplate(template: EmailTemplate) {
        val currentUser = userRepository.getUserProfile()
        if (currentUser != null) {
            val templateWithUserId = template.copy(userId = currentUser.id)
            emailTemplateDao.insertTemplate(templateWithUserId)
        } else {
            throw IllegalStateException("No user logged in")
        }
    }

    // NEW: Update template (ensure it belongs to current user)
    suspend fun updateTemplate(template: EmailTemplate) {
        val currentUser = userRepository.getUserProfile()
        if (currentUser != null) {
            val templateWithUserId = template.copy(userId = currentUser.id)
            emailTemplateDao.updateTemplate(templateWithUserId)
        } else {
            throw IllegalStateException("No user logged in")
        }
    }

    // NEW: Delete template for current user only
    suspend fun deleteTemplateById(id: Int) {
        val currentUser = userRepository.getUserProfile()
        if (currentUser != null) {
            emailTemplateDao.deleteTemplateByIdForUser(id, currentUser.id)
        } else {
            throw IllegalStateException("No user logged in")
        }
    }

    suspend fun deleteTemplate(template: EmailTemplate) {
        emailTemplateDao.deleteTemplate(template)
    }

    // OLD METHODS (for backward compatibility, but now user-aware)
    fun getAllTemplates(): Flow<List<EmailTemplate>> {
        return emailTemplateDao.getAllTemplates()
    }

    suspend fun getTemplateById(id: Int): EmailTemplate? {
        return emailTemplateDao.getTemplateById(id)
    }
}