package com.example.data.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

// --- FavoriteAPI Models ---
data class FavoriteMessage(
    val role: String,
    val content: String
)

data class FavoriteChatRequest(
    val messages: List<FavoriteMessage>,
    val model: String? = null,
    val stream: Boolean = false
)

data class FavoriteChatResponse(
    val choices: List<FavoriteChoice>,
    val context_kb: Double? = null,
    val log_code: String? = null
)

data class FavoriteChoice(
    val message: FavoriteChoiceMessage
)

data class FavoriteChoiceMessage(
    val role: String,
    val content: String
)

interface FavoriteApiClient {
    @POST("{path}")
    suspend fun getCompletion(
        @Path(value = "path", encoded = true) path: String,
        @Header("Authorization") token: String,
        @Body request: FavoriteChatRequest
    ): FavoriteChatResponse
}

// --- OpenRouter Models ---
data class OpenRouterMessage(
    val role: String,
    val content: String
)

data class OpenRouterChatRequest(
    val model: String,
    val messages: List<OpenRouterMessage>,
    val temperature: Double = 0.7
)

data class OpenRouterChoice(
    val message: OpenRouterMessage
)

data class OpenRouterChatResponse(
    val choices: List<OpenRouterChoice>
)

interface OpenRouterApiClient {
    @POST("api/v1/chat/completions")
    suspend fun getCompletion(
        @Header("Authorization") token: String,
        @Header("X-Title") appTitle: String = "TG AI Agents Hub",
        @Body request: OpenRouterChatRequest
    ): OpenRouterChatResponse
}

// --- Dynamic API Manager ---
object ApiService {

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    // Dynamic builder for FavoriteAPI
    fun getFavoriteClient(baseUrl: String): FavoriteApiClient {
        val cleanUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(cleanUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(FavoriteApiClient::class.java)
    }

    // Builder for OpenRouter
    fun getOpenRouterClient(): OpenRouterApiClient {
        return Retrofit.Builder()
            .baseUrl("https://openrouter.ai/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(OpenRouterApiClient::class.java)
    }
}
