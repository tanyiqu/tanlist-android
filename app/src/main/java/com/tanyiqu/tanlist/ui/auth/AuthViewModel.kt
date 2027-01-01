package com.tanyiqu.tanlist.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.session.SessionManager
import com.tanyiqu.tanlist.domain.validateDisplayName
import com.tanyiqu.tanlist.domain.validatePassword
import com.tanyiqu.tanlist.domain.validateUsername
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val sessionManager: SessionManager,
) : ViewModel() {

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun clearError() {
        error = null
    }

    fun login(username: String, password: String) {
        if (loading) return
        validateUsername(username)?.let { error = it; return }
        if (password.isEmpty()) {
            error = "请输入密码"
            return
        }
        loading = true
        error = null
        viewModelScope.launch {
            val result = sessionManager.login(username, password)
            loading = false
            result.onFailure { error = sessionManager.errorMessage(it) }
        }
    }

    fun register(username: String, displayName: String, password: String, confirmPassword: String) {
        if (loading) return
        validateUsername(username)?.let { error = it; return }
        if (displayName.isNotBlank()) {
            validateDisplayName(displayName)?.let { error = it; return }
        }
        validatePassword(password)?.let { error = it; return }
        if (password != confirmPassword) {
            error = "两次输入的密码不一致"
            return
        }
        loading = true
        error = null
        viewModelScope.launch {
            val result = sessionManager.register(username, password, displayName.ifBlank { null })
            loading = false
            result.onFailure { error = sessionManager.errorMessage(it) }
        }
    }
}
