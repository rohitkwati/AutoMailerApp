package com.example.automatemailer.ui.screens

// LoginViewModel.kt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automatemailer.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val loginSuccess: Boolean = false,
    val noProfileExists: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // Check profile existence on initialization
    init {
        checkIfProfileExists()
    }

    fun updateEmail(email: String) {
        _uiState.value = _uiState.value.copy(
            email = email,
            emailError = null,
            errorMessage = null
        )
    }

    fun updatePassword(password: String) {
        _uiState.value = _uiState.value.copy(
            password = password,
            passwordError = null,
            errorMessage = null
        )
    }

    private fun checkIfProfileExists() {
        viewModelScope.launch {
            try {
                val profileExists = userRepository.isUserProfileExists()
                if (!profileExists) {
                    _uiState.value = _uiState.value.copy(noProfileExists = true)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Error checking profile: ${e.message}"
                )
            }
        }
    }

    fun login() {
        if (!validateInput()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            try {
                // Check if profile exists first
                val profileExists = userRepository.isUserProfileExists()
                if (!profileExists) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        noProfileExists = true
                    )
                    return@launch
                }

                // Attempt login
                val loginSuccess = userRepository.login(
                    email = _uiState.value.email.trim(),
                    password = _uiState.value.password
                )

                if (loginSuccess) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        loginSuccess = true
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Invalid email or password"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Login failed: ${e.message}"
                )
            }
        }
    }

    private fun validateInput(): Boolean {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password

        var hasError = false
        var emailError: String? = null
        var passwordError: String? = null

        // Email validation
        if (email.isEmpty()) {
            emailError = "Email is required"
            hasError = true
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailError = "Please enter a valid email"
            hasError = true
        }

        // Password validation
        if (password.isEmpty()) {
            passwordError = "Password is required"
            hasError = true
        } else if (password.length < 6) {
            passwordError = "Password must be at least 6 characters"
            hasError = true
        }

        _uiState.value = _uiState.value.copy(
            emailError = emailError,
            passwordError = passwordError
        )

        return !hasError
    }

    fun clearLoginSuccess() {
        _uiState.value = _uiState.value.copy(loginSuccess = false)
    }

    fun clearNoProfileExists() {
        _uiState.value = _uiState.value.copy(noProfileExists = false)
    }
}