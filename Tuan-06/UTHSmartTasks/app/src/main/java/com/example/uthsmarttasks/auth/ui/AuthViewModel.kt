package com.example.uthsmarttasks.auth.ui

import android.content.Context
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uthsmarttasks.auth.model.AuthUiState
import com.example.uthsmarttasks.auth.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
    private val _profileError = MutableStateFlow<String?>(null)
    val profileError: StateFlow<String?> = _profileError.asStateFlow()
    private val _profileUpdating = MutableStateFlow(false)
    val profileUpdating = _profileUpdating.asStateFlow()

    private var isSigningOut = false

    init {
        checkCurrentAuth()
    }

    private fun checkCurrentAuth() {
        val user = repository.currentUser
        _uiState.value = if (user != null) {
            AuthUiState.Success(
                email = user.email.orEmpty(),
                displayName = user.displayName,
                photoUrl = user.photoUrl?.toString()
            )
        } else {
            AuthUiState.Idle
        }
    }

    fun signInWithGoogle(
        clientId: String,
        getCredential: suspend (GetCredentialRequest) -> GetCredentialResponse
    ) {
        if (_uiState.value is AuthUiState.Loading || isSigningOut) return
        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = try {
                repository.signInWithGoogle(clientId, getCredential)
            } catch (error: CancellationException) {
                checkCurrentAuth()
                throw error
            }
            result.fold(
                onSuccess = { user ->
                    _uiState.value = AuthUiState.Success(
                        email = user.email.orEmpty(),
                        displayName = user.displayName,
                        photoUrl = user.photoUrl?.toString()
                    )
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(
                        message = error.message ?: "Đăng nhập Google thất bại."
                    )
                }
            )
        }
    }

    fun signOut(context: Context) {
        if (isSigningOut || _uiState.value is AuthUiState.Loading) return
        isSigningOut = true
        val applicationContext = context.applicationContext
        viewModelScope.launch {
            try {
                repository.signOut(applicationContext)
            } finally {
                // Firebase đã đăng xuất trước khi xóa trạng thái Credential Manager.
                _uiState.value = AuthUiState.Idle
                isSigningOut = false
            }
        }
    }

    fun updateDisplayName(name: String) {
        if (name.isBlank() || _uiState.value !is AuthUiState.Success || _profileUpdating.value || isSigningOut) return
        _profileError.value = null
        _profileUpdating.value = true
        val uid = repository.currentUser?.uid
        viewModelScope.launch {
            try {
                val result = repository.updateDisplayName(name)
                if (uid == repository.currentUser?.uid && !isSigningOut) {
                    result.onFailure { _profileError.value = it.message ?: "Không cập nhật được hồ sơ." }
                    checkCurrentAuth()
                }
            } finally {
                _profileUpdating.value = false
            }
        }
    }

    fun dismissProfileError() { _profileError.value = null }

    fun dismissError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.Idle
        }
    }
}
