package com.example.unirevise.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.unirevise.data.repository.UniReviseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val repo: UniReviseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(errorMessage = "Please enter your email and password.")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            repo.login(email, password)
                .onSuccess {
                    _uiState.value = AuthUiState()
                    onSuccess()
                }
                .onFailure { e ->
                    _uiState.value = AuthUiState(
                        errorMessage = e.message ?: "Login failed. Check your connection."
                    )
                }
        }
    }

    fun register(
        fullName: String,
        regNumber: String,
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        if (fullName.isBlank() || email.isBlank() || password.length < 6) {
            _uiState.value = AuthUiState(
                errorMessage = "Full name, email, and a password (min 6 characters) are required."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            repo.register(fullName, regNumber.ifBlank { null }, email, password)
                .onSuccess {
                    _uiState.value = AuthUiState()
                    onSuccess()
                }
                .onFailure { e ->
                    _uiState.value = AuthUiState(
                        errorMessage = e.message ?: "Registration failed. Check your connection."
                    )
                }
        }
    }

    class Factory(private val repo: UniReviseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(repo) as T
        }
    }
}