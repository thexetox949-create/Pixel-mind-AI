package com.example.data.api

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

// --- Moshi Request/Response Models matching the Secure Backend Proxy ---

data class ProxyGeminiRequest(
    val prompt: String,
    val imageBase64: String? = null
)

data class ProxyAIResponse(
    val success: Boolean,
    val text: String? = null,
    val imageBase64: String? = null,
    val error: String? = null
)

data class ProxyPhotoRequest(
    val imageBase64: String,
    val stylePrompt: String? = null
)

// --- Retrofit Interface ---

interface SecureBackendService {
    @POST("api/gemini")
    suspend fun runGeminiProxy(
        @Body request: ProxyGeminiRequest
    ): ProxyAIResponse

    @POST("api/enhance")
    suspend fun runEnhancementProxy(
        @Body request: ProxyPhotoRequest
    ): ProxyAIResponse

    @POST("api/remove-bg")
    suspend fun runBackgroundRemovalProxy(
        @Body request: ProxyPhotoRequest
    ): ProxyAIResponse

    @POST("api/avatar")
    suspend fun runAvatarGenerationProxy(
        @Body request: ProxyPhotoRequest
    ): ProxyAIResponse
}

// --- Secure Backend Retrofit Client ---

object SecureBackendClient {
    private const val TAG = "SecureBackendClient"

    // Default configuration for production API gateway
    // Users can adjust this during cloud server provisioning (e.g., pointing to Cloud Run or Firebase Cloud Functions)
    var BACKEND_BASE_URL: String = "https://pixelmind-backend-service-o7wvp7t3xs-an.a.run.app/"
        set(value) {
            field = if (value.endsWith("/")) value else "$value/"
            rebuildService()
        }

    // Handshake handshake token loaded securely
    // In production, this can also be injected via BuildConfig or Google Play Integrity APIs
    private const val APP_INTEGRITY_TOKEN = "pxmind_integrity_security_hash_99a8b11c"

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val requestBuilder = original.newBuilder()
            .header("Content-Type", "application/json")
            .header("x-pixelmind-app-token", APP_INTEGRITY_TOKEN) // Prevents malicious clients from abusing your backend proxy
        
        val request = requestBuilder.build()
        chain.proceed(request)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private var _service: SecureBackendService? = null

    val service: SecureBackendService
        get() {
            if (_service == null) {
                rebuildService()
            }
            return _service!!
        }

    private fun rebuildService() {
        try {
            _service = Retrofit.Builder()
                .baseUrl(BACKEND_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SecureBackendService::class.java)
            Log.d(TAG, "Successfully initialized Secure Backend client pointing to: $BACKEND_BASE_URL")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Secure Backend client: ${e.message}")
        }
    }

    // Utility Base64 converters
    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Proxies text generation flow through backend
     */
    suspend fun requestGeminiResponse(prompt: String, bitmap: Bitmap? = null): String = withContext(Dispatchers.IO) {
        try {
            val imgBase64 = bitmap?.toBase64()
            val req = ProxyGeminiRequest(prompt = prompt, imageBase64 = imgBase64)
            val response = service.runGeminiProxy(req)
            if (response.success && response.text != null) {
                response.text
            } else {
                "BACKEND_ERROR: ${response.error ?: "Unknown server error"}"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Secure Gemini call failed:", e)
            "BACKEND_CONNECTION_ERROR"
        }
    }

    /**
     * Executes cloud AI enhancement via Hugging Face model
     */
    suspend fun requestAIEnhancement(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        try {
            val base64 = bitmap.toBase64()
            val req = ProxyPhotoRequest(imageBase64 = base64)
            val response = service.runEnhancementProxy(req)
            if (response.success && response.imageBase64 != null) {
                response.imageBase64
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Secure Enhance call failed:", e)
            null
        }
    }

    /**
     * Clears photo backgrounds securely via remove.bg proxy gateway
     */
    suspend fun requestBackgroundRemoval(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        try {
            val base64 = bitmap.toBase64()
            val req = ProxyPhotoRequest(imageBase64 = base64)
            val response = service.runBackgroundRemovalProxy(req)
            if (response.success && response.imageBase64 != null) {
                response.imageBase64
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Secure RemoveBg call failed:", e)
            null
        }
    }

    /**
     * Re-renders photo styles into gorgeous sci-fi Avatars via Replicate deployment
     */
    suspend fun requestSciFiAvatar(bitmap: Bitmap, stylePrompt: String): String? = withContext(Dispatchers.IO) {
        try {
            val base64 = bitmap.toBase64()
            val req = ProxyPhotoRequest(imageBase64 = base64, stylePrompt = stylePrompt)
            val response = service.runAvatarGenerationProxy(req)
            if (response.success && response.imageBase64 != null) {
                response.imageBase64
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Secure Avatar call failed:", e)
            null
        }
    }
}
