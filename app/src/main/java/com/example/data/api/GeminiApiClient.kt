package com.example.data.api

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

// --- Moshi Data Models for Gemini REST API ---

data class InlineData(
    val mimeType: String,
    val data: String
)

data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

data class Content(
    val parts: List<Part>
)

data class GenerationConfig(
    val temperature: Float? = 0.5f,
    val topP: Float? = 0.95f,
    val topK: Int? = 40
)

data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

data class Candidate(
    val content: Content?
)

data class GenerateContentResponse(
    val candidates: List<Candidate>?
)

// --- Retrofit Service ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}

// --- Companion Helper ---

object GeminiApiClient {
    private const val TAG = "GeminiApiClient"

    // Helper to compress and convert Bitmap to Base64
    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Sends user photos and custom prompt instructions to Gemini.
     * Returns descriptive analyses, smart enhancements, or status text.
     */
    suspend fun enhancePhoto(
        prompt: String,
        bitmap: Bitmap? = null
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("placeholder", ignoreCase = true)) {
            Log.e(TAG, "Gemini API key is not configured.")
            return@withContext "API_KEY_MISSING"
        }

        val partsList = mutableListOf<Part>()
        partsList.add(Part(text = prompt))
        if (bitmap != null) {
            try {
                val base64Data = bitmap.toBase64()
                partsList.add(Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Data)))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to encode bitmap to base64: ${e.message}")
            }
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = partsList)),
            generationConfig = GenerationConfig(temperature = 0.4f),
            systemInstruction = Content(
                parts = listOf(
                    Part(text = "You are PixelMind AI, an expert photo creative assistant. Help analyze or suggest detailed creative modifications. Be concise and artistic.")
                )
            )
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "AI processing completed successfully but no response text was returned."
        } catch (e: Exception) {
            Log.e(TAG, "Gemini call failed Exception: ${e.message}", e)
            "ERROR: ${e.localizedMessage ?: "Connection error"}"
        }
    }
}
