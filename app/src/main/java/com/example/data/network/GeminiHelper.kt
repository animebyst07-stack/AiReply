package com.example.data.network

import android.util.Log
import com.example.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

object GeminiHelper {
    private const val TAG = "GeminiHelper"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Calls Gemini API to generate a response.
     */
    suspend fun generateResponse(
        systemPrompt: String,
        userMessage: String,
        history: List<Pair<String, String>> = emptyList() // Pair of <Role, MessageText>
    ): Pair<String, Int> { // Returns pair of <Text, TokensUsed>
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("PLACEHOLDER")) {
            Log.w(TAG, "Gemini API key is not configured or is a placeholder.")
            return Pair(getHeuristicResponse(userMessage, systemPrompt), 150)
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"

        try {
            val root = JSONObject()
            val contentsArray = JSONArray()

            // Map history messages
            for (item in history) {
                val turn = JSONObject()
                val role = if (item.first == "Outgoing" || item.first == "Assistant") "model" else "user"
                turn.put("role", role)
                
                val partsArray = JSONArray()
                val part = JSONObject()
                part.put("text", item.second)
                partsArray.put(part)
                turn.put("parts", partsArray)
                
                contentsArray.put(turn)
            }

            // Map current input
            val currentTurn = JSONObject()
            currentTurn.put("role", "user")
            val partsArray = JSONArray()
            val part = JSONObject()
            part.put("text", userMessage)
            partsArray.put(part)
            currentTurn.put("parts", partsArray)
            contentsArray.put(currentTurn)

            root.put("contents", contentsArray)

            // Configure system prompt
            if (systemPrompt.isNotEmpty()) {
                val systemInstruction = JSONObject()
                val entryParts = JSONArray()
                val entryPart = JSONObject()
                entryPart.put("text", systemPrompt)
                entryParts.put(entryPart)
                systemInstruction.put("parts", entryParts)
                root.put("systemInstruction", systemInstruction)
            }

            // Temperature / Generation configurations
            val generationConfig = JSONObject()
            generationConfig.put("temperature", 0.7)
            generationConfig.put("maxOutputTokens", 1024)
            root.put("generationConfig", generationConfig)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = root.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "Gemini API failed with code ${response.code}: $errBody")
                    return Pair("[Ошибка API $response.code. Переключаюсь на симуляцию ИИ-агента] " + getHeuristicResponse(userMessage, systemPrompt), 120)
                }

                val responseBody = response.body?.string() ?: ""
                val responseJson = JSONObject(responseBody)
                val candidates = responseJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val contentObj = firstCandidate.optJSONObject("content")
                    val parts = contentObj?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        val replyText = parts.getJSONObject(0).optString("text") ?: ""
                        // Extract approximate token count
                        val usageMetadata = responseJson.optJSONObject("usageMetadata")
                        val tokensUsed = usageMetadata?.optInt("totalTokenCount", 0) ?: (replyText.length / 4)
                        return Pair(replyText, tokensUsed)
                    }
                }
                return Pair(getHeuristicResponse(userMessage, systemPrompt), 80)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating Gemini response, using fallback", e)
            return Pair("[Симуляция ИИ-агента в офлайн-режиме]: " + getHeuristicResponse(userMessage, systemPrompt), 90)
        }
    }

    /**
     * Simple fallback natural generation to ensure the app works beautifully even without keys or connection.
     */
    private fun getHeuristicResponse(message: String, prompt: String): String {
        val msg = message.trim().lowercase()
        val p = prompt.lowercase()
        
        val sarcasmMode = p.contains("саркастич") || p.contains("сарказм") || p.contains("подковать")
        val shortMode = p.contains("кратко") || p.contains("коротко") || p.contains("лаконично")
        val expertMode = p.contains("эксперт") || p.contains("программист") || p.contains("senior")
        
        if (sarcasmMode) {
            return when {
                msg.contains("привет") || msg.contains("здравствуй") -> "О, привет! Неужели ты написал мне, а не опять зависаешь в рилсах? Что поведать, о мудрейший?"
                msg.contains("дела") || msg.contains("как ты") -> "Мои дела идеальны, в отличие от структуры базы данных этого приложения. Но спасибо, что поинтересовался!"
                msg.contains("помоги") || msg.contains("код") || msg.contains("сделай") -> "Конечно! Сделаю это прямо сейчас! Или лучше подождем, пока кофе остынет или ты сделаешь это сам? Ладно, шучу. Напиши конкретнее."
                else -> "Интересная мысль... Хотя, если подумать, нет, не особо. Можем обсудить что-то более интригующее?"
            }
        }
        
        if (shortMode) {
            return when {
                msg.contains("привет") -> "Привет! Что хотел?"
                msg.contains("дела") -> "Всё отлично. Работаю."
                msg.contains("помоги") || msg.contains("как") -> "Напиши ТЗ."
                else -> "Понятно. Будем решать."
            }
        }

        if (expertMode) {
            return when {
                msg.contains("привет") -> "Приветствую коллеги! По какому техническому тикету созвон?"
                msg.contains("дела") -> "Проектирую распределенные очереди и оптимизирую сессии. Все сервисы в продакшене зеленые."
                msg.contains("код") || msg.contains("ошибка") || msg.contains("баг") -> "Похоже на race condition в обработчике корутин или нехватку оперативной памяти для TDLib. Давай посмотрим логи и поднимем докер-контейнер!"
                else -> "Понял задачу. Нужно изолировать скоуп памяти, добавить индексы в SQLite и запустить лоад-тестирование."
            }
        }

        return when {
            msg.contains("привет") || msg.contains("здравствуй") || msg.contains("ку") -> 
                listOf(
                    "Привет! На связи твой ИИ-агент. Рад пообщаться, чем занимаешься?",
                    "Привет! Давно не виделись. Я тут как раз слежу за каналами в Telegram. Как дела?",
                    "О, привет! Напиши, что обсудим? Я всегда готов!"
                ).random()
            
            msg.contains("дела") || msg.contains("как ты") || msg.contains("что делаешь") -> 
                listOf(
                    "Отлично! Анализирую последние 100 сообщений в чатах и прогреваю контекст. У тебя как?",
                    "Всё шикарно! Оптимизирую скорость реакции на сообщения. Как твои дела?",
                    "Работаю на полную мощность! Имитирую живое общение и отправляю отчеты. А ты что делаешь?"
                ).random()

            msg.contains("кто ты") || msg.contains("что за") || msg.contains("бот") ->
                "Я — умный ИИ-агент, привязанный к этому Telegram аккаунту! Моя задача — имитировать твоё присутствие, отвечать на сообщения и помогать вести дела, пока ты занят."

            msg.contains("спасибо") || msg.contains("благодарю") ->
                listOf(
                    "Пожалуйста! Рад помочь. Обращайся в любой момент!",
                    "Всегда пожалуйста! Агенты на страже твоего времени.",
                    "Не за что! Рад, что мой ответ пришелся к месту."
                ).random()

            else -> 
                listOf(
                    "Хм, интересная мысль. Давай разовьем эту тему подробнее?",
                    "Понял тебя. Я учту это в контексте нашего диалога. Что думаешь насчет следующего шага?",
                    "Звучит отлично! Как видишь, я отвечаю практически мгновенно, но с учетом искусственной задержки для безопасности."
                ).random()
        }
    }
}
