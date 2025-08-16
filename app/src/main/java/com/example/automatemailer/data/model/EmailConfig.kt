package com.example.automatemailer.data.model

data class EmailConfig(
    val senderEmail: String = "",
    val senderPassword: String = "",
    val senderName: String = "",
    val smtpHost: String = "smtp.gmail.com",
    val smtpPort: Int = 587,
    val isConfigured: Boolean = false
) {
    fun isValid(): Boolean {
        return senderEmail.isNotBlank() &&
                senderPassword.isNotBlank() &&
                smtpHost.isNotBlank() &&
                smtpPort > 0
    }
}