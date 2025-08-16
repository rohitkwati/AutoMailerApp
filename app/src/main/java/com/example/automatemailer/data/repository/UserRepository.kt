package com.example.automatemailer.data.repository

import com.example.automatemailer.data.database.UserProfile
import com.example.automatemailer.data.database.UserProfileDao
import javax.inject.Inject
import javax.inject.Singleton
import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext

@Singleton
class UserRepository @Inject constructor(
    private val userProfileDao: UserProfileDao,
    @ApplicationContext private val context: Context
) {

    // SharedPreferences for login session
    private val prefs: SharedPreferences = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)

    companion object {
        private const val PREF_IS_LOGGED_IN = "is_logged_in"
        private const val PREF_USER_EMAIL = "user_email"
    }

    suspend fun getUserProfile(): UserProfile? {
        return userProfileDao.getUserProfile()
    }

    suspend fun insertUserProfile(userProfile: UserProfile) {
        userProfileDao.insertUserProfile(userProfile)
    }

    suspend fun updateUserProfile(userProfile: UserProfile) {
        userProfileDao.updateUserProfile(userProfile)
    }

    suspend fun isUserProfileExists(): Boolean {
        return userProfileDao.getUserProfile() != null
    }

    suspend fun login(email: String, password: String): Boolean {
        val profile = userProfileDao.getUserProfile()
        return if (profile != null && profile.userEmail == email && profile.userPassword == password) {
            // Save login session
            prefs.edit()
                .putBoolean(PREF_IS_LOGGED_IN, true)
                .putString(PREF_USER_EMAIL, email)
                .apply()
            true
        } else {
            false
        }
    }

    // Check if user is logged in - but also verify profile still exists
    suspend fun isUserLoggedIn(): Boolean {
        val isLoggedInPref = prefs.getBoolean(PREF_IS_LOGGED_IN, false)

        // If SharedPreferences says user is logged in, verify profile still exists
        if (isLoggedInPref) {
            val profileExists = isUserProfileExists()

            // If profile doesn't exist but SharedPreferences says logged in,
            // clear the session (this handles the uninstall/reinstall case)
            if (!profileExists) {
                signOut()
                return false
            }
        }

        return isLoggedInPref
    }

    // Sign out user
    fun signOut() {
        prefs.edit()
            .clear() // Clear all session data
            .apply()
    }

    // Get logged in user email
    fun getLoggedInUserEmail(): String? {
        return prefs.getString(PREF_USER_EMAIL, null)
    }
}