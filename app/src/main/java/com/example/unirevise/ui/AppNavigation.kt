package com.example.unirevise.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.unirevise.data.local.SessionManager
import com.example.unirevise.data.repository.UniReviseRepository
import com.example.unirevise.ui.auth.AuthViewModel
import com.example.unirevise.ui.auth.LoginScreen
import com.example.unirevise.ui.auth.RegisterScreen
import kotlinx.coroutines.launch

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val LESSONS = "lessons/{topicId}"
    const val QUIZ = "quiz/{topicId}"
    const val PROGRESS = "progress"
    const val LEADERBOARD = "leaderboard"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavigation(
    repo: UniReviseRepository,
    sessionManager: SessionManager,
    startDestination: String
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(repo))

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Routes.REGISTER)
                }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                viewModel = authViewModel,
                onRegisterSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        // Temporary placeholder until Step 7 (Home & Lessons)
        composable(Routes.HOME) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Logged in to UniRevise!", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = {
                    scope.launch {
                        sessionManager.clearSession()
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    }
                }) {
                    Text("Log Out")
                }
            }
        }
    }
}