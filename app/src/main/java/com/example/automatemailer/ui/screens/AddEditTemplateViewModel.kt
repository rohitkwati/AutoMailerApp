package com.example.automatemailer.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automatemailer.data.database.EmailTemplate
import com.example.automatemailer.data.repository.EmailTemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddEditTemplateUiState(
    val name: String = "",
    val subject: String = "",
    val body: String = "",
    val isLoading: Boolean = false,
    val nameError: String? = null,
    val subjectError: String? = null,
    val bodyError: String? = null,
    val message: String? = null,
    val navigateBack: Boolean = false
)

@HiltViewModel
class AddEditTemplateViewModel @Inject constructor(
    private val repository: EmailTemplateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditTemplateUiState())
    val uiState: StateFlow<AddEditTemplateUiState> = _uiState.asStateFlow()

    private var currentTemplateId: Int? = null

    fun loadTemplate(templateId: Int) {
        currentTemplateId = templateId
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                val template = repository.getTemplateByIdForCurrentUser(templateId)
                template?.let {
                    _uiState.value = _uiState.value.copy(
                        name = it.templateName,
                        subject = it.subject,
                        body = it.body,
                        isLoading = false
                    )
                } ?: run {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        message = "Template not found"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    message = "Error loading template: ${e.message}"
                )
            }
        }
    }

    fun updateName(name: String) {
        _uiState.value = _uiState.value.copy(
            name = name,
            nameError = null
        )
    }

    fun updateSubject(subject: String) {
        _uiState.value = _uiState.value.copy(
            subject = subject,
            subjectError = null
        )
    }

    fun updateBody(body: String) {
        _uiState.value = _uiState.value.copy(
            body = body,
            bodyError = null
        )
    }

    fun saveTemplate() {
        val currentState = _uiState.value

        // Validate inputs
        val nameError = when {
            currentState.name.isBlank() -> "Template name is required"
            currentState.name.length < 3 -> "Template name must be at least 3 characters"
            else -> null
        }

        val subjectError = when {
            currentState.subject.isBlank() -> "Email subject is required"
            else -> null
        }

        val bodyError = when {
            currentState.body.isBlank() -> "Email body is required"
            currentState.body.length < 10 -> "Email body must be at least 10 characters"
            else -> null
        }

        if (nameError != null || subjectError != null || bodyError != null) {
            _uiState.value = currentState.copy(
                nameError = nameError,
                subjectError = subjectError,
                bodyError = bodyError
            )
            return
        }

        // Save template
        viewModelScope.launch {
            try {
                _uiState.value = currentState.copy(isLoading = true)

                val template = EmailTemplate(
                    id = currentTemplateId ?: 0,
                    userId = 0,
                    templateName =  currentState.name.trim(),
                    subject = currentState.subject.trim(),
                    body = currentState.body.trim(),
                    createdAt = System.currentTimeMillis(),
                )

                if (currentTemplateId == null) {
                    // Add new template
                    repository.insertTemplate(template.copy(id = 0))
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        message = "Template created successfully",
                        navigateBack = true
                    )
                } else {
                    // Update existing template
                    repository.updateTemplate(template)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        message = "Template updated successfully",
                        navigateBack = true
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    message = "Error saving template: ${e.message}"
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }
}
