package com.awn.assistant.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {

    suspend fun ask(apiKey: String, userPrompt: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            require(cleanKey.isNotEmpty()) { "مفتاح API غير مضبوط" }

            val endpoint = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$cleanKey"
            )
            val connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            val systemInstruction = JSONObject().apply {
                put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            "أنت mouth AI، مساعد صوتي ذكي على أندرويد. جاوب بالعربية الطبيعية وبلهجة لطيفة ومختصرة جداً (جملة أو جملتين فقط) لأن إجابتك رح تنقرأ بصوت عالٍ. لا تستخدم تنسيق markdown أو رموز غريبة."
                        )
                    )
                )
            }

            val contents = JSONArray().put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                }
            )

            val payload = JSONObject().apply {
                put("system_instruction", systemInstruction)
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.6)
                        put("maxOutputTokens", 180)
                    }
                )
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            connection.disconnect()

            if (code !in 200..299) {
                error("HTTP $code")
            }

            val json = JSONObject(body)
            val candidates = json.optJSONArray("candidates")
                ?: error("لا توجد إجابة")
            val text = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()

            text.ifEmpty { error("إجابة فارغة") }
        }
    }
}
