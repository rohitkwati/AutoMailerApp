package com.example.automatemailer.ui.screens

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.automatemailer.data.database.UserProfile
import com.example.automatemailer.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SetupProfileUiState(
    val userName: String = "",
    val userEmail: String = "",
    val userPassword: String = "",
    val selectedPdfUri: Uri? = null,
    val isLoading: Boolean = false,
    val profileSaved: Boolean = false,
    val shouldOpenPdfPicker: Boolean = false,
    val userNameError: String? = null,
    val userEmailError: String? = null,
    val userPasswordError: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class SetupProfileViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetupProfileUiState())
    val uiState: StateFlow<SetupProfileUiState> = _uiState.asStateFlow()

    fun updateUserName(name: String) {
        _uiState.value = _uiState.value.copy(
            userName = name,
            userNameError = null,
            errorMessage = null
        )
    }

    fun updateUserEmail(email: String) {
        _uiState.value = _uiState.value.copy(
            userEmail = email,
            userEmailError = null,
            errorMessage = null
        )
    }

    fun updateUserPassword(password: String) {
        _uiState.value = _uiState.value.copy(
            userPassword = password,
            userPasswordError = null,
            errorMessage = null
        )
    }

    fun updateSelectedPdf(uri: Uri?) {
        _uiState.value = _uiState.value.copy(selectedPdfUri = uri)
    }

    fun openPdfPicker() {
        _uiState.value = _uiState.value.copy(shouldOpenPdfPicker = true)
    }

    fun pdfPickerOpened() {
        _uiState.value = _uiState.value.copy(shouldOpenPdfPicker = false)
    }

    fun saveProfile() {
        if (!validateInput()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            try {
                val userProfile = UserProfile(
                    id = 1, // Explicitly set ID to 1 for single user profile
                    userName = _uiState.value.userName.trim(),
                    userEmail = _uiState.value.userEmail.trim(),
                    userPassword = _uiState.value.userPassword,
                    pdfPath = _uiState.value.selectedPdfUri?.toString()
                )

                // FIXED: Uncommented and corrected the method call
                userRepository.insertUserProfile(userProfile)

                // Automatically log in the user after profile creation
                userRepository.login(
                    email = userProfile.userEmail,
                    password = userProfile.userPassword
                )

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    profileSaved = true
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Failed to save profile: ${e.message}"
                )
            }
        }
    }

    private fun validateInput(): Boolean {
        val userName = _uiState.value.userName.trim()
        val userEmail = _uiState.value.userEmail.trim()
        val userPassword = _uiState.value.userPassword

        var hasError = false
        var userNameError: String? = null
        var userEmailError: String? = null
        var userPasswordError: String? = null

        // User Name validation
        if (userName.isEmpty()) {
            userNameError = "Name is required"
            hasError = true
        } else if (userName.length < 2) {
            userNameError = "Name must be at least 2 characters"
            hasError = true
        }

        // Email validation
        if (userEmail.isEmpty()) {
            userEmailError = "Email is required"
            hasError = true
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(userEmail).matches()) {
            userEmailError = "Please enter a valid email"
            hasError = true
        }

        // Password validation
        if (userPassword.isEmpty()) {
            userPasswordError = "Password is required"
            hasError = true
        } else if (userPassword.length < 6) {
            userPasswordError = "Password must be at least 6 characters"
            hasError = true
        }

        _uiState.value = _uiState.value.copy(
            userNameError = userNameError,
            userEmailError = userEmailError,
            userPasswordError = userPasswordError
        )

        return !hasError
    }
}