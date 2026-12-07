package com.example.data.ai

import android.content.Context
import com.example.BuildConfig
import com.example.security.SecureKeyVault
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ElevenLabsVoice(
    val voiceId: String,
    val name: String,
    val category: String = "Preset"
)

class ElevenLabsTtsClient {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun resolveApiKey(context: Context): String {
        val buildKey = BuildConfig.ELEVENLABS_API_KEY.trim()
        if (buildKey.isNotEmpty() && buildKey != PLACEHOLDER_KEY) {
            return buildKey
        }
        return SecureKeyVault.readEncryptedKey(context, "Text-to-Speech").trim()
    }

    fun isConfigured(context: Context): Boolean = resolveApiKey(context).isNotEmpty()

    suspend fun synthesizeSpeech(
        context: Context,
        text: String,
        voiceId: String,
        modelId: String = "eleven_multilingual_v2"
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(context)
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("ELEVENLABS_API_KEY is not configured. Add it in the AI Studio Secrets panel.")
            )
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter voice-over text first."))
        }
        try {
            val payload = JSONObject().apply {
                put("text", cleanText)
                put("model_id", modelId)
                put(
                    "voice_settings",
                    JSONObject().apply {
                        put("stability", 0.5)
                        put("similarity_boost", 0.75)
                    }
                )
            }.toString()

            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId")
                .addHeader("xi-api-key", apiKey)
                .addHeader("Accept", "audio/mpeg")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val bytes = response.body?.bytes()
                if (!response.isSuccessful) {
                    val detail = bytes?.toString(Charsets.UTF_8)?.let { extractErrorMessage(it) }
                        ?: response.message
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs error (${response.code}): $detail")
                    )
                }
                if (bytes == null || bytes.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("ElevenLabs returned empty audio data."))
                }
                Result.success(bytes)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchVoices(context: Context): Result<List<ElevenLabsVoice>> = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(context)
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("ELEVENLABS_API_KEY is missing. Set it in the AI Studio Secrets panel.")
            )
        }
        try {
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices")
                .addHeader("xi-api-key", apiKey)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs error (${response.code}): ${extractErrorMessage(body)}")
                    )
                }
                val json = JSONObject(body)
                val voicesArray = json.optJSONArray("voices")
                val parsed = buildList {
                    if (voicesArray != null) {
                        for (i in 0 until voicesArray.length()) {
                            val item = voicesArray.optJSONObject(i) ?: continue
                            val id = item.optString("voice_id")
                            val name = item.optString("name")
                            val category = item.optString("category", "ElevenLabs")
                            if (id.isNotBlank() && name.isNotBlank()) {
                                add(ElevenLabsVoice(voiceId = id, name = name, category = category))
                            }
                        }
                    }
                }
                Result.success(parsed.ifEmpty { DEFAULT_VOICES })
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractErrorMessage(raw: String): String {
        return try {
            val obj = JSONObject(raw)
            val detail = obj.opt("detail")
            when (detail) {
                is JSONObject -> detail.optString("message", raw)
                is String -> detail
                else -> obj.optString("message", raw.take(180))
            }
        } catch (_: Exception) {
            raw.take(180).ifBlank { "Request failed" }
        }
    }

    companion object {
        const val PLACEHOLDER_KEY = "MY_ELEVENLABS_API_KEY"

        val DEFAULT_VOICES = listOf(
            ElevenLabsVoice("21m00Tcm4TlvDq8ikWAM", "Rachel", "Calm Narration"),
            ElevenLabsVoice("pNInz6obpgDQGcFmaJgB", "Adam", "Deep Studio"),
            ElevenLabsVoice("ErXwobaYiN019PkySvjV", "Antoni", "Warm Conversational"),
            ElevenLabsVoice("EXAVITQu4vr4xnSDxMaL", "Bella", "Expressive"),
            ElevenLabsVoice("TxGEqnHWrfWFTfGW9XjX", "Josh", "Promo & Reels")
        )
    }
}
