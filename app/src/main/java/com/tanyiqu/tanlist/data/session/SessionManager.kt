package com.tanyiqu.tanlist.data.session

import com.tanyiqu.tanlist.data.api.AppError
import com.tanyiqu.tanlist.data.api.AuthApi
import com.tanyiqu.tanlist.data.api.toAppError
import com.tanyiqu.tanlist.data.local.AppDatabase
import com.tanyiqu.tanlist.data.local.toDto
import com.tanyiqu.tanlist.data.local.toEntity
import com.tanyiqu.tanlist.data.model.AuthResponseDto
import com.tanyiqu.tanlist.data.model.ChangePasswordRequest
import com.tanyiqu.tanlist.data.model.LoginRequest
import com.tanyiqu.tanlist.data.model.LogoutRequest
import com.tanyiqu.tanlist.data.model.RefreshRequest
import com.tanyiqu.tanlist.data.model.RegisterRequest
import com.tanyiqu.tanlist.data.model.UpdateMeRequest
import com.tanyiqu.tanlist.data.model.UserDto
import com.tanyiqu.tanlist.domain.RefreshOutcome
import com.tanyiqu.tanlist.domain.TokenRefresher
import com.tanyiqu.tanlist.reminder.ReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SessionState {
    data object Loading : SessionState
    data class LoggedIn(val user: UserDto) : SessionState
    data object LoggedOut : SessionState
}

@Singleton
class SessionManager @Inject constructor(
    private val tokenStore: TokenStore,
    private val database: AppDatabase,
    private val plainAuthApi: AuthApi,
    private val reminderScheduler: ReminderScheduler,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val userDao = database.userDao()

    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    @Volatile
    private var refreshToken: String? = null

    @Volatile
    private var initialized = false

    private val refresher = TokenRefresher(
        refreshCall = { performRefresh() },
        onSessionInvalid = { scope.launch { handleInvalidSession() } },
    )

    fun isLoggedIn(): Boolean = _state.value is SessionState.LoggedIn

    fun currentAccessToken(): String? = refresher.currentToken()

    suspend fun refreshAccessToken(failedToken: String?): String? = refresher.refreshIfNeeded(failedToken)

    private suspend fun performRefresh(): RefreshOutcome {
        val token = refreshToken ?: return RefreshOutcome.InvalidSession
        return try {
            val response = plainAuthApi.refresh(RefreshRequest(token))
            RefreshOutcome.Success(response.accessToken)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) RefreshOutcome.InvalidSession else RefreshOutcome.NetworkError
        } catch (e: IOException) {
            RefreshOutcome.NetworkError
        } catch (e: Throwable) {
            RefreshOutcome.NetworkError
        }
    }

    suspend fun initialize() {
        if (initialized) return
        initialized = true
        val stored = runCatching { tokenStore.loadRefreshToken() }.getOrNull()
        if (stored.isNullOrEmpty()) {
            _state.value = SessionState.LoggedOut
            return
        }
        refreshToken = stored
        try {
            val response = plainAuthApi.refresh(RefreshRequest(stored))
            refresher.setToken(response.accessToken)
            val user = plainAuthApi.me("Bearer ${response.accessToken}")
            userDao.upsert(user.toEntity())
            _state.value = SessionState.LoggedIn(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) {
                clearLocalSession()
                _state.value = SessionState.LoggedOut
            } else {
                fallbackToCachedUser()
            }
        } catch (e: IOException) {
            fallbackToCachedUser()
        } catch (e: Throwable) {
            fallbackToCachedUser()
        }
    }

    private suspend fun fallbackToCachedUser() {
        val cached = runCatching { userDao.first() }.getOrNull()
        _state.value = if (cached != null) SessionState.LoggedIn(cached.toDto()) else SessionState.LoggedOut
    }

    suspend fun login(username: String, password: String): Result<UserDto> {
        return try {
            val response = plainAuthApi.login(LoginRequest(username.trim().lowercase(), password))
            acceptAuth(response)
            Result.success(response.user)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t.toAppError())
        }
    }

    suspend fun register(username: String, password: String, displayName: String?): Result<UserDto> {
        return try {
            val normalizedName = displayName?.trim()?.takeIf { it.isNotEmpty() }
            val response = plainAuthApi.register(RegisterRequest(username.trim().lowercase(), password, normalizedName))
            acceptAuth(response)
            Result.success(response.user)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t.toAppError())
        }
    }

    private suspend fun acceptAuth(response: AuthResponseDto) {
        refresher.setToken(response.accessToken)
        refreshToken = response.refreshToken
        withContext(Dispatchers.IO) {
            runCatching { tokenStore.saveRefreshToken(response.refreshToken) }
            runCatching { userDao.upsert(response.user.toEntity()) }
        }
        initialized = true
        _state.value = SessionState.LoggedIn(response.user)
    }

    suspend fun updateDisplayName(displayName: String): Result<UserDto> {
        val token = refresher.currentToken()
            ?: return Result.failure(AppError.Api("UNAUTHORIZED", 401, "登录状态已失效，请重新登录"))
        return try {
            val updated = plainAuthApi.updateMe("Bearer $token", UpdateMeRequest(displayName.trim()))
            withContext(Dispatchers.IO) { runCatching { userDao.upsert(updated.toEntity()) } }
            _state.value = SessionState.LoggedIn(updated)
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t.toAppError())
        }
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> {
        val token = refresher.currentToken()
            ?: return Result.failure(AppError.Api("UNAUTHORIZED", 401, "登录状态已失效，请重新登录"))
        return try {
            plainAuthApi.changePassword("Bearer $token", ChangePasswordRequest(oldPassword, newPassword))
            clearLocalSession()
            _state.value = SessionState.LoggedOut
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t.toAppError())
        }
    }

    suspend fun logout() {
        val accessToken = refresher.currentToken()
        val rt = refreshToken
        if (!accessToken.isNullOrEmpty()) {
            runCatching { plainAuthApi.logout("Bearer $accessToken", LogoutRequest(rt)) }
        }
        clearLocalSession()
        _state.value = SessionState.LoggedOut
    }

    private suspend fun handleInvalidSession() {
        clearLocalSession()
        _state.value = SessionState.LoggedOut
    }

    private suspend fun clearLocalSession() {
        refresher.setToken(null)
        refreshToken = null
        withContext(Dispatchers.IO) {
            runCatching { tokenStore.clear() }
            runCatching { database.clearAllTables() }
            runCatching { reminderScheduler.clearAll() }
        }
    }

    fun errorMessage(error: Throwable): String = when (error) {
        is AppError -> error.message ?: "操作失败，请稍后重试"
        else -> "操作失败，请稍后重试"
    }
}
