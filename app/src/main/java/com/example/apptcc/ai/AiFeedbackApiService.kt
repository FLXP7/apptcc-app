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
}

object AiFeedbackNetworkModule {
    private const val TIMEOUT_SECONDS = 30L

    private val baseUrl: String =
        BuildConfig.LUDIKO_API_URL.trimEnd('/') + "/"

    private val jsonConfiguration = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    val apiService: AiFeedbackApiService by lazy {
        val contentType = "application/json".toMediaType()
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(jsonConfiguration.asConverterFactory(contentType))
            .build()
            .create(AiFeedbackApiService::class.java)
    }
}
