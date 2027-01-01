package com.tanyiqu.tanlist.data.api

import com.tanyiqu.tanlist.data.model.AuthResponseDto
import com.tanyiqu.tanlist.data.model.ChangePasswordRequest
import com.tanyiqu.tanlist.data.model.CompleteResponseDto
import com.tanyiqu.tanlist.data.model.ListRequest
import com.tanyiqu.tanlist.data.model.LoginRequest
import com.tanyiqu.tanlist.data.model.LogoutRequest
import com.tanyiqu.tanlist.data.model.OverviewDto
import com.tanyiqu.tanlist.data.model.PageDto
import com.tanyiqu.tanlist.data.model.RefreshRequest
import com.tanyiqu.tanlist.data.model.RefreshResponseDto
import com.tanyiqu.tanlist.data.model.RegisterRequest
import com.tanyiqu.tanlist.data.model.TagDto
import com.tanyiqu.tanlist.data.model.TagRequest
import com.tanyiqu.tanlist.data.model.TaskDto
import com.tanyiqu.tanlist.data.model.TaskListDto
import com.tanyiqu.tanlist.data.model.UpdateMeRequest
import com.tanyiqu.tanlist.data.model.UserDto
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.QueryMap

interface AuthApi {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponseDto

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): RefreshResponseDto

    @POST("auth/logout")
    suspend fun logout(@Header("Authorization") authorization: String, @Body body: LogoutRequest)

    @GET("users/me")
    suspend fun me(@Header("Authorization") authorization: String): UserDto

    @PATCH("users/me")
    suspend fun updateMe(
        @Header("Authorization") authorization: String,
        @Body body: UpdateMeRequest,
    ): UserDto

    @POST("users/me/password")
    suspend fun changePassword(
        @Header("Authorization") authorization: String,
        @Body body: ChangePasswordRequest,
    )
}

interface MetaApi {
    @GET("lists")
    suspend fun lists(): List<TaskListDto>

    @POST("lists")
    suspend fun createList(@Body body: ListRequest): TaskListDto

    @PATCH("lists/{id}")
    suspend fun updateList(@Path("id") id: Long, @Body body: ListRequest): TaskListDto

    @DELETE("lists/{id}")
    suspend fun deleteList(@Path("id") id: Long)

    @GET("tags")
    suspend fun tags(): List<TagDto>

    @POST("tags")
    suspend fun createTag(@Body body: TagRequest): TagDto

    @PATCH("tags/{id}")
    suspend fun updateTag(@Path("id") id: Long, @Body body: TagRequest): TagDto

    @DELETE("tags/{id}")
    suspend fun deleteTag(@Path("id") id: Long)

    @GET("overview")
    suspend fun overview(): OverviewDto
}

interface TaskApi {
    @GET("tasks")
    suspend fun list(@QueryMap params: Map<String, String>): PageDto<TaskDto>

    @POST("tasks")
    suspend fun create(@Body body: RequestBody): TaskDto

    @GET("tasks/{id}")
    suspend fun get(@Path("id") id: Long): TaskDto

    @PATCH("tasks/{id}")
    suspend fun update(@Path("id") id: Long, @Body body: RequestBody): TaskDto

    @DELETE("tasks/{id}")
    suspend fun delete(@Path("id") id: Long)

    @POST("tasks/{id}/complete")
    suspend fun complete(
        @Path("id") id: Long,
        @Header("Idempotency-Key") idempotencyKey: String,
    ): CompleteResponseDto

    @POST("tasks/{id}/uncomplete")
    suspend fun uncomplete(@Path("id") id: Long): TaskDto
}
