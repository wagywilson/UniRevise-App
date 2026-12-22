package com.example.unirevise.ui

import androidx.compose.ui.platform.LocalContext
import com.unirevise.ui.quiz.QuizScreen
import com.unirevise.ui.quiz.QuizViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.unirevise.data.local.LessonEntity
import com.example.unirevise.data.local.SessionManager
import com.example.unirevise.data.repository.UniReviseRepository
import com.example.unirevise.ui.auth.AuthViewModel
import com.example.unirevise.ui.auth.LoginScreen
import com.example.unirevise.ui.auth.RegisterScreen
import com.example.unirevise.ui.home.HomeScreen
import com.example.unirevise.ui.home.HomeViewModel
import com.example.unirevise.ui.lessons.LessonDetailScreen
import com.example.unirevise.ui.lessons.LessonListScreen
import com.example.unirevise.ui.lessons.LessonsViewModel
import kotlinx.coroutines.launch

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val LESSONS = "lessons/{topicId}"
    const val LESSON_DETAIL = "lesson_detail"
    const val QUIZ = "quiz/{topicId}"
    const val PROGRESS = "progress"
    const val LEADERBOARD = "leaderboard"
    const val SETTINGS = "settings"

    fun lessons(topicId: Int) = "lessons/$topicId"
    fun quiz(topicId: Int) = "quiz/$topicId"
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
    var selectedLesson by remember { mutableStateOf<LessonEntity?>(null) }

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

        composable(Routes.HOME) {
            val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repo))
            HomeScreen(
                viewModel = homeViewModel,
                onOpenLessons = { topicId ->
                    navController.navigate(Routes.lessons(topicId))
                },
                onStartQuiz = { topicId ->
                    navController.navigate(Routes.quiz(topicId))
                },
                onLogout = {
                    scope.launch {
                        sessionManager.clearSession()
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(
            route = Routes.LESSONS,
            arguments = listOf(navArgument("topicId") { type = NavType.IntType })
        ) { backStackEntry ->
            val topicId = backStackEntry.arguments?.getInt("topicId") ?: return@composable
            val lessonsViewModel: LessonsViewModel = viewModel(
                key = "lessons_$topicId",
                factory = LessonsViewModel.Factory(repo, topicId)
            )
            LessonListScreen(
                viewModel = lessonsViewModel,
                onSelectLesson = { lesson ->
                    selectedLesson = lesson
                    navController.navigate(Routes.LESSON_DETAIL)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.LESSON_DETAIL) {
            val lesson = selectedLesson
            if (lesson != null) {
                LessonDetailScreen(
                    lesson = lesson,
                    onBack = { navController.popBackStack() }
                )
            }
        }


        composable(
            route = Routes.QUIZ,
            arguments = listOf(navArgument("topicId") { type = NavType.IntType })
        ) { backStackEntry ->
            val topicId = backStackEntry.arguments?.getInt("topicId") ?: return@composable
            val context = LocalContext.current
            val quizViewModel: QuizViewModel = viewModel(
                key = "quiz_$topicId",
                factory = QuizViewModel.Factory(repo, context, topicId)
            )
            QuizScreen(
                viewModel = quizViewModel,
                onExit = { navController.popBackStack() }
            )
        }
    }
}