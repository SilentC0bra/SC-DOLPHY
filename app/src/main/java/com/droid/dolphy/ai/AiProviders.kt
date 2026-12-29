package com.droid.dolphy.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

/** One AI backend the plugin generator can talk to. */
interface AiProvider {
    val id: String
    val label: String
    val defaultModel: String
    val models: List<String>
    suspend fun complete(apiKey: String, model: String, system: String, prompt: String): String
}

data class AiProviderInfo(
    val id: String,
    val label: String,
    val defaultModel: String,
    val models: List<String>,
)

private fun postJson(url: String, headers: Map<String, String>, body: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 20_000
        connection.readTimeout = 90_000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
        if (code !in 200..299) {
            throw IllegalStateException("HTTP $code: " + text.take(400))
        }
        return text
    } finally {
        connection.disconnect()
    }
}

/** Google Gemini, free tier available from Google AI Studio. */
object GeminiProvider : AiProvider {
    override val id = "gemini"
    override val label = "Google Gemini"
    override val defaultModel = "gemini-2.0-flash"
    override val models = listOf("gemini-2.0-flash", "gemini-1.5-flash", "gemini-1.5-pro")

    override suspend fun complete(apiKey: String, model: String, system: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))),
                )
                .put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", prompt))),
                    ),
                )
                .put(
                    "generationConfig",
                    JSONObject().put("temperature", 0.2).put("maxOutputTokens", 4096),
                )
                .toString()
            val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                "$model:generateContent?key=$apiKey"
            val response = postJson(url, emptyMap(), body)
            val root = JSONObject(response)
            val candidates = root.optJSONArray("candidates") ?: JSONArray()
            val first = candidates.optJSONObject(0) ?: throw IllegalStateException("Empty response")
            val parts = first.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
            val builder = StringBuilder()
            for (i in 0 until parts.length()) {
                builder.append(parts.optJSONObject(i)?.optString("text").orEmpty())
            }
            builder.toString()
        }
}

/** OpenAI chat completions. */
object OpenAiProvider : AiProvider {
    override val id = "openai"
    override val label = "OpenAI"
    override val defaultModel = "gpt-4o-mini"
    override val models = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini")

    override suspend fun complete(apiKey: String, model: String, system: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("model", model)
                .put("temperature", 0.2)
                .put(
                    "messages",
                    JSONArray()
                        .put(JSONObject().put("role", "system").put("content", system))
                        .put(JSONObject().put("role", "user").put("content", prompt)),
                )
                .toString()
            val response = postJson(
                "https://api.openai.com/v1/chat/completions",
                mapOf("Authorization" to "Bearer $apiKey"),
                body,
            )
            JSONObject(response).optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?: throw IllegalStateException("Empty response")
        }
}

/** Anthropic Claude messages API. */
object ClaudeProvider : AiProvider {
    override val id = "claude"
    override val label = "Anthropic Claude"
    override val defaultModel = "claude-3-5-haiku-latest"
    override val models = listOf("claude-3-5-haiku-latest", "claude-3-5-sonnet-latest")

    override suspend fun complete(apiKey: String, model: String, system: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("model", model)
                .put("max_tokens", 4096)
                .put("temperature", 0.2)
                .put("system", system)
                .put(
                    "messages",
                    JSONArray().put(JSONObject().put("role", "user").put("content", prompt)),
                )
                .toString()
            val response = postJson(
                "https://api.anthropic.com/v1/messages",
                mapOf(
                    "x-api-key" to apiKey,
                    "anthropic-version" to "2023-06-01",
                ),
                body,
            )
            val content = JSONObject(response).optJSONArray("content") ?: JSONArray()
            val builder = StringBuilder()
            for (i in 0 until content.length()) {
                val block = content.optJSONObject(i) ?: continue
                if (block.optString("type") == "text") builder.append(block.optString("text"))
            }
            builder.toString()
        }
}

object AiProviders {
    val all: List<AiProvider> = listOf(GeminiProvider, OpenAiProvider, ClaudeProvider)

    fun byId(id: String?): AiProvider =
        all.firstOrNull { it.id == id } ?: GeminiProvider

    fun info(id: String): AiProviderInfo = byId(id).let {
        AiProviderInfo(it.id, it.label, it.defaultModel, it.models)
    }
}
