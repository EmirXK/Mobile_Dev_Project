package com.example.mobiledevproject

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Data Models
data class UserLoginRequest(val email: String, val password: String)
data class UserSignUpRequest(val email: String, val password: String, val full_name: String, val academic_major: String)
data class AuthResponse(val message: String, val user_id: String)
data class StudyItemCreate(val user_id: String, val title: String, val subtitle: String, val item_type: String)
data class StudyItemUpdateRequest(val notes_content: String?, val ai_summary: String?)
data class NotesPayload(val notes: String)
data class SummaryResponse(val summary: String)
data class QuizResponse(val question: String, val options: List<String>, val correctAnswerIndex: Int)

// NEW: Profile Models matching FastAPI schemas
data class ProfileResponse(val id: String, val full_name: String?, val academic_major: String?, val email: String?)
data class ProfileUpdateRequest(val full_name: String?, val academic_major: String?)

data class StudyItemResponse(
    val id: Int,
    val user_id: String,
    val title: String,
    val subtitle: String,
    val item_type: String,
    val notes_content: String?,
    val ai_summary: String?
)

interface ApiService {
    @POST("auth/login")
    suspend fun loginUser(@Body request: UserLoginRequest): Response<AuthResponse>

    @POST("auth/signup")
    suspend fun registerUser(@Body request: UserSignUpRequest): Response<AuthResponse>

    @GET("items/user/{user_id}")
    suspend fun getUserItems(@Path("user_id") userId: String): Response<List<StudyItemResponse>>

    @POST("items/add")
    suspend fun addStudyItem(@Body request: StudyItemCreate): Response<Unit>

    @GET("items/item/{item_id}")
    suspend fun getSingleItem(@Path("item_id") itemId: Int): Response<StudyItemResponse>

    @PUT("items/{item_id}")
    suspend fun updateStudyItem(@Path("item_id") itemId: Int, @Body updates: StudyItemUpdateRequest): Response<Unit>

    @POST("ai/summarize")
    suspend fun getAiSummary(@Body payload: NotesPayload): Response<SummaryResponse>

    @POST("ai/quiz")
    suspend fun getAiQuiz(@Body payload: NotesPayload): Response<QuizResponse>

    // NEW: Delete a study item card
    @DELETE("items/{item_id}")
    suspend fun deleteStudyItem(@Path("item_id") itemId: Int): Response<Unit>

    // NEW: Profile operations
    @GET("user/{user_id}")
    suspend fun getUserProfile(@Path("user_id") userId: String): Response<ProfileResponse>

    @PUT("user/{user_id}")
    suspend fun updateUserProfile(@Path("user_id") userId: String, @Body updates: ProfileUpdateRequest): Response<Unit>

    @DELETE("user/{user_id}")
    suspend fun deleteUserAccount(@Path("user_id") userId: String): Response<Unit>
}

object RetrofitClient {
    private const val BASE_URL = "http://10.113.104.124:8000/"

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}