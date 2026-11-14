package com.example.apptcc.ai

import com.example.apptcc.BuildConfig
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface AiFeedbackApiService {
    @POST("api/ai/educational-feedback")
    suspend fun fetchEducationalFeedback(
        @Header("Authorization") authorization: String,
        @Body request: EducationalFeedbackRequest
    ): Response<EducationalFeedbackResponse>

    @POST("api/ai/cindy-tip")
    suspend fun fetchCindyTip(
        @Header("Authorization") authorization: String,
        @Body request: CindyTipRequest
    ): Response<EducationalFeedbackResponse>

    @POST("api/ai/parent-insights")
    suspend fun fetchParentInsights(
        @Header("Authorization") authorization: String,
        @Body request: ParentInsightsRequest
    ): Response<ParentInsightsResponse>
}

object AiFeedbackNetworkModule {
    private const val CONNECT_TIMEOUT_SECONDS = 45L
    private const val READ_TIMEOUT_SECONDS = 90L
    private const val WRITE_TIMEOUT_SECONDS = 45L

    private val baseUrl: String =
        BuildConfig.LUDIKO_API_URL.trimEnd('/') + "/"

    internal val apiBaseUrl: String
        get() = baseUrl

    internal val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    internal val httpClient: OkHttpClient
        get() = okHttpClient

    val apiService: AiFeedbackApiService by lazy {
        val contentType = "application/json".toMediaType()
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(AiFeedbackApiService::class.java)
    }
}
