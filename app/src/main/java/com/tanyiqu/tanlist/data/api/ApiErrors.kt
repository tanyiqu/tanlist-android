package com.tanyiqu.tanlist.data.api

import com.tanyiqu.tanlist.data.model.ErrorEnvelopeDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

sealed class AppError(message: String) : Exception(message) {
    class Api(val code: String, val httpStatus: Int, message: String) : AppError(message)
    data object Network : AppError("网络不可用，请检查连接后重试")
    class Unknown(message: String = "操作失败，请稍后重试") : AppError(message)
}

private val errorJson = Json { ignoreUnknownKeys = true; explicitNulls = false; isLenient = true }

fun Throwable.toAppError(): AppError {
    if (this is AppError) return this
    if (this is HttpException) {
        val status = code()
        val raw = runCatching { response()?.errorBody()?.string() }.getOrNull()
        val envelope = raw?.let {
            runCatching { errorJson.decodeFromString<ErrorEnvelopeDto>(it) }.getOrNull()
        }
        if (envelope != null) {
            return AppError.Api(envelope.error.code, status, envelope.error.message)
        }
        val message = when {
            status >= 500 -> "服务器内部错误，请稍后重试"
            status == 401 -> "登录状态已失效，请重新登录"
            else -> "请求失败，请稍后重试"
        }
        return AppError.Api("HTTP_$status", status, message)
    }
    if (this is IOException) return AppError.Network
    return AppError.Unknown(message?.takeIf { it.isNotBlank() } ?: "操作失败，请稍后重试")
}

suspend fun <T> apiCall(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Result.failure(t.toAppError())
    }
}

fun Throwable.displayMessage(): String = when (this) {
    is AppError -> message ?: "操作失败，请稍后重试"
    is HttpException -> toAppError().message ?: "请求失败，请稍后重试"
    is IOException -> AppError.Network.message ?: "网络不可用，请检查连接后重试"
    else -> "操作失败，请稍后重试"
}
