package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private const val TAG = "CreativeAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String
)

enum class CreativeAspectRatio(val label: String) {
    SQUARE("1:1"),
    PORTRAIT("3:4"),
    LANDSCAPE("4:3"),
    STORY("9:16"),
    WIDE("16:9")
}

class CreativeAiRepository {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemPrompt?.let { content { text(it) } }
    )

    private val primaryTextModel by lazy {
        createTextModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemPrompt = "You are Creative X AI, an expert creative director, fashion designer, brand strategist, 3D concept artist, and freelance business mentor. Be concise, practical, and production-ready."
        )
    }

    private val fallbackTextModel by lazy {
        createTextModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemPrompt = "You are Creative X AI, an expert creative director, fashion designer, brand strategist, 3D concept artist, and freelance business mentor. Be concise, practical, and production-ready."
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamText(prompt: String): Flow<String> = flow {
        var emittedAny = false
        val fullText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    emittedAny = true
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (!emittedAny && fullText.isNotBlank()) {
            emit(fullText)
        }
    }

    suspend fun generateText(prompt: String): Result<String> = try {
        val text = runWithFallback { model ->
            val response = model.generateContent(prompt)
            response.text.orEmpty()
        }
        if (text.isBlank()) {
            Result.failure(IllegalStateException("Model returned an empty response."))
        } else {
            Result.success(text)
        }
    } catch (e: TimeoutCancellationException) {
        Result.failure(Exception("Request timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Text generation failed", e)
        Result.failure(e)
    }

    suspend fun analyzeImageToText(bitmap: Bitmap, instruction: String): Result<String> = try {
        val text = runWithFallback { model ->
            val response = model.generateContent(
                content {
                    image(bitmap)
                    text(instruction)
                }
            )
            response.text.orEmpty()
        }
        if (text.isBlank()) {
            Result.failure(IllegalStateException("Model returned an empty analysis."))
        } else {
            Result.success(text)
        }
    } catch (e: TimeoutCancellationException) {
        Result.failure(Exception("Vision analysis timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Multimodal vision analysis failed", e)
        Result.failure(e)
    }

    suspend fun sendChatMessage(history: List<ChatMessage>, userMessage: String): Result<String> = try {
        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            content(role = if (msg.isFromUser) "user" else "model") {
                text(msg.text)
            }
        }
        val reply = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (reply.isBlank()) {
            Result.failure(IllegalStateException("Assistant returned an empty reply."))
        } else {
            Result.success(reply)
        }
    } catch (e: TimeoutCancellationException) {
        Result.failure(Exception("Assistant timed out. Please retry."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Chat turn failed", e)
        Result.failure(e)
    }

    private fun buildImageModel(
        modelName: String,
        aspectRatio: CreativeAspectRatio
    ): GenerativeModel {
        val sdkAspectRatio = when (aspectRatio) {
            CreativeAspectRatio.SQUARE -> AspectRatio.SQUARE_1x1
            CreativeAspectRatio.PORTRAIT -> AspectRatio.PORTRAIT_3x4
            CreativeAspectRatio.LANDSCAPE -> AspectRatio.LANDSCAPE_4x3
            CreativeAspectRatio.STORY -> AspectRatio.PORTRAIT_9x16
            CreativeAspectRatio.WIDE -> AspectRatio.LANDSCAPE_16x9
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(sdkAspectRatio)
                .build()
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config
        )
    }

    suspend fun generateImage(
        prompt: String,
        aspectRatio: CreativeAspectRatio = CreativeAspectRatio.SQUARE,
        modelName: String = "gemini-nano-banana-2.1",
        referenceBitmap: Bitmap? = null
    ): Result<Bitmap> = try {
        val model = buildImageModel(modelName, aspectRatio)
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (referenceBitmap != null) {
                model.generateContent(
                    content {
                        image(referenceBitmap)
                        text(prompt)
                    }
                )
            } else {
                model.generateContent(prompt)
            }
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
        if (bitmap != null) {
            Result.success(bitmap)
        } else {
            Result.failure(IllegalStateException("No image was returned by $modelName. Verify Blaze plan or adjust prompt."))
        }
    } catch (e: TimeoutCancellationException) {
        Result.failure(Exception("Image generation timed out after 60 seconds."))
    } catch (e: QuotaExceededException) {
        Result.failure(Exception("Image generation quota exceeded. Please try again later."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Image generation failed", e)
        Result.failure(e)
    }

    suspend fun testExternalProviderEndpoint(
        endpointUrl: String,
        apiKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = endpointUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter an HTTPS endpoint URL to test."))
        }
        if (!trimmed.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Endpoint must use https:// for security."))
        }
        return@withContext try {
            val reqBuilder = Request.Builder().url(trimmed).get()
            if (apiKey.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer $apiKey")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                Result.success("HTTP ${resp.code} (${resp.message.ifBlank { "Connected" }})")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
