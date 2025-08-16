// HomeViewModel.kt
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

data class HomeUiState(
    val templates: List<EmailTemplate> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val templateDeleted: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: EmailTemplateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadTemplates()
    }

    private fun loadTemplates() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

                repository.getAllTemplatesForCurrentUser().collect { templates ->
                    _uiState.value = _uiState.value.copy(
                        templates = templates,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Error loading templates: ${e.message}"
                )
            }
        }
    }

    fun deleteTemplate(template: EmailTemplate) {
        viewModelScope.launch {
            try {
                repository.deleteTemplate(template)
                _uiState.value = _uiState.value.copy(templateDeleted = true)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Error deleting template: ${e.message}"
                )
            }
        }
    }

    fun clearTemplateDeleted() {
        _uiState.value = _uiState.value.copy(templateDeleted = false)
    }

    fun clearErrorMessage() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}