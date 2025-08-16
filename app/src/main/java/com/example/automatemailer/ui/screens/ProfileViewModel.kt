package com.example.automatemailer.ui.screens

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
import android.net.Uri

data class ProfileUiState(
    val userName: String = "",
    val userEmail: String = "",
    val userPassword: String = "",
    val pdfPath: String? = null,
    val selectedPdfUri: Uri? = null, // NEW: For editing PDF
    val shouldOpenPdfPicker: Boolean = false, // NEW: PDF picker trigger
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val profileUpdated: Boolean = false,
    val userNameError: String? = null,
    val userEmailError: String? = null,
    val userPasswordError: String? = null,
    val errorMessage: String? = null,
    // NEW: Add signout states
    val showSignOutDialog: Boolean = false,
    val signedOut: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    // Store original data for cancel functionality
    private var originalUserProfile: UserProfile? = null

    init {
        loadUserProfile()
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            try {
                val profile = userRepository.getUserProfile()
                if (profile != null) {
                    originalUserProfile = profile
                    _uiState.value = _uiState.value.copy(
                        userName = profile.userName,
                        userEmail = profile.userEmail,
                        userPassword = profile.userPassword,
                        pdfPath = profile.pdfPath,
                        isLoading = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "No profile found"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Failed to load profile: ${e.message}"
                )
            }
        }
    }

    fun enableEditing() {
        _uiState.value = _uiState.value.copy(
            isEditing = true,
            errorMessage = null
        )
    }

    fun cancelEditing() {
        originalUserProfile?.let { profile ->
            _uiState.value = _uiState.value.copy(
                userName = profile.userName,
                userEmail = profile.userEmail,
                userPassword = profile.userPassword,
                pdfPath = profile.pdfPath,
                selectedPdfUri = null, // Reset PDF selection
                isEditing = false,
                userNameError = null,
                userEmailError = null,
                userPasswordError = null,
                errorMessage = null
            )
        }
    }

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
        _uiState.value = _uiState.value.copy(
            selectedPdfUri = uri,
            errorMessage = null
        )
    }

    fun openPdfPicker() {
        _uiState.value = _uiState.value.copy(shouldOpenPdfPicker = true)
    }

    fun pdfPickerOpened() {
        _uiState.value = _uiState.value.copy(shouldOpenPdfPicker = false)
    }

    fun removePdf() {
        _uiState.value = _uiState.value.copy(
            selectedPdfUri = null,
            pdfPath = null
        )
    }

    fun saveProfile() {
        if (!validateInput()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            try {
                val updatedProfile = UserProfile(
                    id = 1,
                    userName = _uiState.value.userName.trim(),
                    userEmail = _uiState.value.userEmail.trim(),
                    userPassword = _uiState.value.userPassword,
                    pdfPath = _uiState.value.selectedPdfUri?.toString() ?: _uiState.value.pdfPath // Use new PDF if selected, otherwise keep current
                )

                userRepository.updateUserProfile(updatedProfile)
                originalUserProfile = updatedProfile

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isEditing = false,
                    profileUpdated = true,
                    pdfPath = updatedProfile.pdfPath, // Update current PDF path
                    selectedPdfUri = null // Clear selection
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Failed to update profile: ${e.message}"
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

    fun clearProfileUpdated() {
        _uiState.value = _uiState.value.copy(profileUpdated = false)
    }

    // NEW: Sign out functionality
    fun showSignOutDialog() {
        _uiState.value = _uiState.value.copy(showSignOutDialog = true)
    }

    fun hideSignOutDialog() {
        _uiState.value = _uiState.value.copy(showSignOutDialog = false)
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                userRepository.signOut()
                _uiState.value = _uiState.value.copy(
                    showSignOutDialog = false,
                    signedOut = true
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    showSignOutDialog = false,
                    errorMessage = "Failed to sign out: ${e.message}"
                )
            }
        }
    }

    fun clearSignedOut() {
        _uiState.value = _uiState.value.copy(signedOut = false)
    }


}