package com.tanyiqu.tanlist.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.repository.TanListRepository
import com.tanyiqu.tanlist.data.session.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val repository: TanListRepository,
) : ViewModel() {

    val session: StateFlow<com.tanyiqu.tanlist.data.session.SessionState> = sessionManager.state

    fun updateDisplayName(name: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = sessionManager.updateDisplayName(name)
            onDone(result.map { Unit })
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = sessionManager.changePassword(oldPassword, newPassword)
            result.onSuccess { repository.clearCache() }
            onDone(result)
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            sessionManager.logout()
            onDone()
        }
    }
}
