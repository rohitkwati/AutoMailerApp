// AutomateMailerApp.kt
package com.example.automatemailer.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.automatemailer.data.repository.UserRepository
import com.example.automatemailer.ui.screens.HomeScreen
import com.example.automatemailer.ui.screens.LoginScreen
import com.example.automatemailer.ui.screens.ProfileScreen
import com.example.automatemailer.ui.screens.SetupProfileScreen
import com.example.automatemailer.ui.screens.AddEditTemplateScreen
import com.example.automatemailer.ui.screens.SendEmailScreen
import kotlinx.coroutines.launch

@Composable
fun AutomateMailerApp(userRepository: UserRepository) {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    var startDestination by remember { mutableStateOf<String?>(null) }

    // Check if profile exists and user login status to determine start destination
    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                val profileExists = userRepository.isUserProfileExists()
                val isLoggedIn = userRepository.isUserLoggedIn()

                startDestination = when {
                    // If user is logged in and profile exists, go to home
                    isLoggedIn && profileExists -> "home"
                    // If profile exists but not logged in, go to login
                    profileExists -> "login"
                    // If no profile exists, go to setup
                    else -> "setup_profile"
                }
            } catch (e: Exception) {
                // Default to setup_profile on error (safest option)
                startDestination = "setup_profile"
            }
        }
    }

    // Show loading or navigation based on start destination determination
    startDestination?.let { destination ->
        NavHost(
            navController = navController,
            startDestination = destination
        ) {
            composable("login") {
                LoginScreen(
                    onNavigateToSetupProfile = {
                        navController.navigate("setup_profile") {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            composable("setup_profile") {
                SetupProfileScreen(
                    onNavigateToHome = {
                        navController.navigate("home") {
                            popUpTo("setup_profile") { inclusive = true }
                        }
                    }
                )
            }

            composable("home") {
                HomeScreen(
                    onNavigateToProfile = {
                        navController.navigate("profile")
                    },
                    onAddTemplate = {
                        navController.navigate("add_template")
                    },
                    onEditTemplate = { templateId ->
                        navController.navigate("edit_template/$templateId")
                    },
                    onSendEmail = { templateId ->
                        navController.navigate("send_email/$templateId")
                    }
                )
            }

            composable("profile") {
                ProfileScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onSignOut = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable("add_template") {
                AddEditTemplateScreen(
                    templateId = null,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = "edit_template/{templateId}",
                arguments = listOf(
                    navArgument("templateId") {
                        type = NavType.IntType
                    }
                )
            ) { backStackEntry ->
                val templateId = backStackEntry.arguments?.getInt("templateId")
                AddEditTemplateScreen(
                    templateId = templateId,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = "send_email/{templateId}",
                arguments = listOf(
                    navArgument("templateId") {
                        type = NavType.IntType
                    }
                )
            ) { backStackEntry ->
                val templateId = backStackEntry.arguments?.getInt("templateId") ?: return@composable
                SendEmailScreen(
                    templateId = templateId,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}