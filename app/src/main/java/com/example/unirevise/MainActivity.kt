package com.example.unirevise

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.unirevise.data.local.AppDatabase
import com.example.unirevise.data.local.SessionManager
import com.example.unirevise.data.remote.RetrofitClient
import com.example.unirevise.data.repository.UniReviseRepository
import com.example.unirevise.ui.AppNavigation
import com.example.unirevise.ui.Routes
import com.example.unirevise.worker.SyncAttemptsWorker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sessionManager = SessionManager(applicationContext)
        val dao = AppDatabase.getInstance(applicationContext).appDao()
        val api = RetrofitClient.create(sessionManager)
        val repo = UniReviseRepository(api, dao, sessionManager)

        // Upload any pending offline quiz attempts when connectivity returns
        SyncAttemptsWorker.enqueue(applicationContext)

        setContent {
            val isDarkMode by sessionManager.darkModeFlow.collectAsState(initial = false)
            var initialToken by remember { mutableStateOf<String?>(null) }
            var tokenLoaded by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                initialToken = sessionManager.getToken()
                tokenLoaded = true
            }

            MaterialTheme(
                colorScheme = if (isDarkMode) darkColorScheme() else lightColorScheme()
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (!tokenLoaded) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val startDestination = if (initialToken.isNullOrBlank()) {
                            Routes.LOGIN
                        } else {
                            Routes.HOME
                        }
                        AppNavigation(
                            repo = repo,
                            sessionManager = sessionManager,
                            startDestination = startDestination
                        )
                    }
                }
            }
        }
    }
}