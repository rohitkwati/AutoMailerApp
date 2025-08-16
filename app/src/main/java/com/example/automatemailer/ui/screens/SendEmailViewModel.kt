// SendEmailViewModel.kt - Updated with PDF attachment support
package com.example.automatemailer.ui.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automatemailer.data.database.EmailTemplate
import com.example.automatemailer.data.model.EmailConfig
import com.example.automatemailer.data.repository.EmailTemplateRepository
import com.example.automatemailer.data.repository.UserRepository
import com.example.automatemailer.utils.EmailSender
import com.example.automatemailer.utils.SendingMethod
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.regex.Pattern
import javax.inject.Inject

data class SendEmailUiState(
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val templateName: String = "",
    val originalSubject: String = "",
    val originalBody: String = "",
    val recipientEmail: String = "",
    val recipientName: String = "",
    val senderName: String = "",
    val customVariables: List<String> = emptyList(),
    val customValues: Map<String, String> = emptyMap(),
    val showPreview: Boolean = false,
    val previewSubject: String = "",
    val previewBody: String = "",
    val recipientEmailError: String? = null,
    val message: String? = null,
    val isError: Boolean = false,
    val navigateBack: Boolean = false,
    // Hybrid approach fields
    val sendingMethod: SendingMethod = SendingMethod.INTENT,
    val emailConfig: EmailConfig = EmailConfig(),
    val showEmailConfig: Boolean = false,
    val configError: String? = null,
    // PDF attachment fields
    val userPdfPath: String? = null,
    val hasPdfAttachment: Boolean = false
)

@HiltViewModel
class SendEmailViewModel @Inject constructor(
    private val repository: EmailTemplateRepository,
    private val userRepository: UserRepository // NEW: Inject UserRepository for PDF access
) : ViewModel() {

    private val _uiState = MutableStateFlow(SendEmailUiState())
    val uiState: StateFlow<SendEmailUiState> = _uiState.asStateFlow()

    private var currentTemplate: EmailTemplate? = null

    init {
        loadUserPdfInfo()
    }

    private fun loadUserPdfInfo() {
        viewModelScope.launch {
            try {
                val userProfile = userRepository.getUserProfile()
                userProfile?.let { profile ->
                    _uiState.value = _uiState.value.copy(
                        userPdfPath = profile.pdfPath,
                        hasPdfAttachment = !profile.pdfPath.isNullOrBlank()
                    )
                }
            } catch (e: Exception) {
                // Handle error silently - PDF is optional
            }
        }
    }

    fun loadTemplate(templateId: Int) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                val template = repository.getTemplateById(templateId)
                template?.let {
                    currentTemplate = it
                    val customVars = extractCustomVariables(it.subject + " " + it.body)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        templateName = it.templateName,
                        originalSubject = it.subject,
                        originalBody = it.body,
                        customVariables = customVars,
                        previewSubject = it.subject,
                        previewBody = it.body
                    )
                } ?: run {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        message = "Template not found",
                        isError = true
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    message = "Error loading template: ${e.message}",
                    isError = true
                )
            }
        }
    }

    private fun extractCustomVariables(text: String): List<String> {
        val pattern = Pattern.compile("\\{([^}]+)\\}")
        val matcher = pattern.matcher(text)
        val variables = mutableSetOf<String>()

        while (matcher.find()) {
            val variable = "{${matcher.group(1)}}"
            // Skip standard variables
            if (variable !in listOf("{recipient_name}", "{sender_name}", "{current_date}", "{current_time}")) {
                variables.add(variable)
            }
        }

        return variables.toList()
    }

    fun updateSendingMethod(method: SendingMethod) {
        _uiState.value = _uiState.value.copy(
            sendingMethod = method,
            showEmailConfig = method == SendingMethod.DIRECT && !_uiState.value.emailConfig.isValid()
        )
    }

    fun updateEmailConfig(
        senderEmail: String? = null,
        senderPassword: String? = null,
        senderName: String? = null
    ) {
        val currentConfig = _uiState.value.emailConfig
        val newConfig = currentConfig.copy(
            senderEmail = senderEmail ?: currentConfig.senderEmail,
            senderPassword = senderPassword ?: currentConfig.senderPassword,
            senderName = senderName ?: currentConfig.senderName
        )

        // Auto-detect SMTP settings
        val (smtpHost, smtpPort) = if (senderEmail != null) {
            EmailSender.getSmtpSettings(senderEmail)
        } else {
            Pair(currentConfig.smtpHost, currentConfig.smtpPort)
        }

        val finalConfig = newConfig.copy(
            smtpHost = smtpHost,
            smtpPort = smtpPort,
            isConfigured = newConfig.isValid()
        )

        _uiState.value = _uiState.value.copy(
            emailConfig = finalConfig,
            configError = null
        )
    }

    fun toggleEmailConfig() {
        _uiState.value = _uiState.value.copy(
            showEmailConfig = !_uiState.value.showEmailConfig
        )
    }

    fun updateRecipientEmail(email: String) {
        _uiState.value = _uiState.value.copy(
            recipientEmail = email,
            recipientEmailError = null
        )
        updatePreview()
    }

    fun updateRecipientName(name: String) {
        _uiState.value = _uiState.value.copy(recipientName = name)
        updatePreview()
    }

    fun updateSenderName(name: String) {
        _uiState.value = _uiState.value.copy(senderName = name)
        updatePreview()
    }

    fun updateCustomValue(variable: String, value: String) {
        val currentValues = _uiState.value.customValues.toMutableMap()
        currentValues[variable] = value
        _uiState.value = _uiState.value.copy(customValues = currentValues)
        updatePreview()
    }

    fun togglePreview() {
        _uiState.value = _uiState.value.copy(showPreview = !_uiState.value.showPreview)
        updatePreview()
    }

    private fun updatePreview() {
        val currentState = _uiState.value
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val currentDate = dateFormat.format(Date())
        val currentTime = timeFormat.format(Date())

        var previewSubject = currentState.originalSubject
        var previewBody = currentState.originalBody

        // Replace standard variables
        previewSubject = previewSubject.replace("{recipient_name}", currentState.recipientName.ifBlank { "[Recipient Name]" })
        previewSubject = previewSubject.replace("{sender_name}", currentState.senderName.ifBlank { "[Your Name]" })
        previewSubject = previewSubject.replace("{current_date}", currentDate)
        previewSubject = previewSubject.replace("{current_time}", currentTime)

        previewBody = previewBody.replace("{recipient_name}", currentState.recipientName.ifBlank { "[Recipient Name]" })
        previewBody = previewBody.replace("{sender_name}", currentState.senderName.ifBlank { "[Your Name]" })
        previewBody = previewBody.replace("{current_date}", currentDate)
        previewBody = previewBody.replace("{current_time}", currentTime)

        // Replace custom variables
        currentState.customValues.forEach { (variable, value) ->
            previewSubject = previewSubject.replace(variable, value.ifBlank { "[$variable]" })
            previewBody = previewBody.replace(variable, value.ifBlank { "[$variable]" })
        }

        _uiState.value = currentState.copy(
            previewSubject = previewSubject,
            previewBody = previewBody
        )
    }

    fun sendEmail(context: Context) {
        val currentState = _uiState.value

        // Validate email
        if (!EmailSender.isValidEmail(currentState.recipientEmail)) {
            _uiState.value = currentState.copy(
                recipientEmailError = "Please enter a valid email address"
            )
            return
        }

        // Check if direct sending is configured properly
        if (currentState.sendingMethod == SendingMethod.DIRECT && !currentState.emailConfig.isValid()) {
            _uiState.value = currentState.copy(
                configError = "Please configure your email settings for direct sending",
                showEmailConfig = true
            )
            return
        }

        viewModelScope.launch {
            try {
                _uiState.value = currentState.copy(isSending = true)

                // Get PDF URI if available
                val pdfUri = currentState.userPdfPath?.let { path ->
                    if (path.isNotBlank()) Uri.parse(path) else null
                }

                when (currentState.sendingMethod) {
                    SendingMethod.INTENT -> {
                        EmailSender.sendEmailViaIntent(
                            context = context,
                            recipientEmail = currentState.recipientEmail,
                            subject = currentState.previewSubject,
                            body = currentState.previewBody,
                            pdfUri = pdfUri, // NEW: Pass PDF URI
                            onSuccess = {
                                _uiState.value = _uiState.value.copy(
                                    isSending = false,
                                    message = buildSuccessMessage(currentState.recipientEmail, pdfUri != null),
                                    isError = false
                                )

                                // Auto navigate back after 2 seconds
                                viewModelScope.launch {
                                    kotlinx.coroutines.delay(2000)
                                    _uiState.value = _uiState.value.copy(navigateBack = true)
                                }
                            },
                            onError = { error ->
                                _uiState.value = _uiState.value.copy(
                                    isSending = false,
                                    message = error,
                                    isError = true
                                )
                            }
                        )
                    }

                    SendingMethod.DIRECT -> {
                        EmailSender.sendEmailDirectly(
                            context = context, // NEW: Pass context for file handling
                            recipientEmail = currentState.recipientEmail,
                            subject = currentState.previewSubject,
                            body = currentState.previewBody,
                            senderEmail = currentState.emailConfig.senderEmail,
                            senderPassword = currentState.emailConfig.senderPassword,
                            senderName = currentState.emailConfig.senderName,
                            smtpHost = currentState.emailConfig.smtpHost,
                            smtpPort = currentState.emailConfig.smtpPort,
                            pdfUri = pdfUri, // NEW: Pass PDF URI
                            onSuccess = {
                                _uiState.value = _uiState.value.copy(
                                    isSending = false,
                                    message = buildSuccessMessage(currentState.recipientEmail, pdfUri != null),
                                    isError = false
                                )

                                // Auto navigate back after 3 seconds
                                viewModelScope.launch {
                                    kotlinx.coroutines.delay(3000)
                                    _uiState.value = _uiState.value.copy(navigateBack = true)
                                }
                            },
                            onError = { error ->
                                _uiState.value = _uiState.value.copy(
                                    isSending = false,
                                    message = error,
                                    isError = true
                                )
                            }
                        )
                    }
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSending = false,
                    message = "Failed to send email: ${e.message}",
                    isError = true
                )
            }
        }
    }

    private fun buildSuccessMessage(recipientEmail: String, hasPdf: Boolean): String {
        return if (hasPdf) {
            "Email with PDF attachment sent successfully to $recipientEmail"
        } else {
            "Email sent successfully to $recipientEmail"
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    fun clearConfigError() {
        _uiState.value = _uiState.value.copy(configError = null)
    }
}