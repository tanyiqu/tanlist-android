package com.tanyiqu.tanlist.domain

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface RefreshOutcome {
    data class Success(val accessToken: String) : RefreshOutcome
    data object InvalidSession : RefreshOutcome
    data object NetworkError : RefreshOutcome
}

/**
 * 访问令牌刷新协调器：
 * - 并发 401 只允许一个刷新请求在途，其余请求等待并复用刷新结果；
 * - 如果当前令牌已经比失败请求的令牌更新，则直接返回当前令牌，不再重复刷新；
 * - 只有刷新接口明确返回会话失效时才清除会话，网络错误属于离线，不登出。
 */
class TokenRefresher(
    private val refreshCall: suspend () -> RefreshOutcome,
    private val onSessionInvalid: () -> Unit = {},
) {
    private val mutex = Mutex()

    @Volatile
    private var token: String? = null

    fun currentToken(): String? = token

    fun setToken(newToken: String?) {
        token = newToken
    }

    suspend fun refreshIfNeeded(failedToken: String?): String? {
        val current = token
        if (!current.isNullOrEmpty() && current != failedToken) return current
        return mutex.withLock {
            val latest = token
            if (!latest.isNullOrEmpty() && latest != failedToken) return@withLock latest
            when (val outcome = refreshCall()) {
                is RefreshOutcome.Success -> {
                    token = outcome.accessToken
                    outcome.accessToken
                }
                RefreshOutcome.InvalidSession -> {
                    token = null
                    onSessionInvalid()
                    null
                }
                RefreshOutcome.NetworkError -> null
            }
        }
    }
}
