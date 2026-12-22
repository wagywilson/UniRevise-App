package com.example.unirevise.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.unirevise.data.local.LessonEntity
import com.example.unirevise.data.local.SessionManager
import com.example.unirevise.data.repository.UniReviseRepository
import com.example.unirevise.ui.auth.AuthViewModel
import com.example.unirevise.ui.auth.LoginScreen
import com.example.unirevise.ui.auth.RegisterScreen
import com.example.unirevise.ui.home.HomeScreen
import com.example.unirevise.ui.home.HomeViewModel
import com.example.unirevise.ui.leaderboard.LeaderboardScreen
import com.example.unirevise.ui.lessons.LessonDetailScreen
import com.example.unirevise.ui.lessons.LessonListScreen
import com.example.unirevise.ui.lessons.LessonsViewModel
import com.example.unirevise.ui.progress.ProgressScreen
import com.example.unirevise.ui.quiz.QuizScreen
import com.example.unirevise.ui.quiz.QuizViewModel
import com.example.unirevise.ui.settings.SettingsScreen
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

private data class BottomTab(val route: String, val label: String, val badge: String)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Modules", "M"),
    BottomTab(Routes.PROGRESS, "Progress", "P"),
    BottomTab(Routes.LEADERBOARD, "Ranks", "R"),
    BottomTab(Routes.SETTINGS, "Profile", "S")
)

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

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    val doLogout: () -> Unit = {
        scope.launch {
            sessionManager.clearSession()
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Text(tab.badge) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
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
                    onLogout = doLogout
                )
            }

            composable(
                route = Routes.LESSONS,
                arguments = listOf(navArgument("topicId") { type = NavType.IntType })
            ) { backStack ->
                val topicId = backStack.arguments?.getInt("topicId") ?: return@composable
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
                selectedLesson?.let { lesson ->
                    LessonDetailScreen(
                        lesson = lesson,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable(
                route = Routes.QUIZ,
                arguments = listOf(navArgument("topicId") { type = NavType.IntType })
            ) { backStack ->
                val topicId = backStack.arguments?.getInt("topicId") ?: return@composable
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

            composable(Routes.PROGRESS) {
                ProgressScreen(repo = repo)
            }

            composable(Routes.LEADERBOARD) {
                LeaderboardScreen(
                    repo = repo,
                    sessionManager = sessionManager
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    sessionManager = sessionManager,
                    onLogout = doLogout
                )
            }
        }
    }
}