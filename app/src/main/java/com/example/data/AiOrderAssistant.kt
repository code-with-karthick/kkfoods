package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiOrderAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    "deadline exceeded",
)

class AiOrderAssistant {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Friendly concise response explaining the matched items or suggestion"),
            "matchedItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "foodItemId" to Schema.string(description = "Exact ID from the provided menu catalog"),
                        "quantity" to Schema.integer(description = "Quantity requested, minimum 1"),
                    )
                ),
                description = "Matched menu items from the live catalog",
            ),
            "readyToOrder" to Schema.boolean(description = "True if the user clearly asked to order these items"),
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = this@AiOrderAssistant.responseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemInstruction = content {
        text(
            "You are the KK Foods Madurai ordering assistant. " +
                "Only recommend or match food items that exist in the provided LIVE MENU JSON list. " +
                "Never invent dish IDs, prices, or hotels. Respect veg-only and budget constraints strictly. " +
                "Keep replies warm, crisp, and under 2 sentences."
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstruction,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemInstruction,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    data class AiOrderResult(
        val reply: String,
        val matchedItems: List<AiMatchedOrderItem>,
        val readyToOrder: Boolean,
    )

    suspend fun processOrderQuery(
        userPrompt: String,
        availableMenu: List<FoodItem>,
    ): Result<AiOrderResult> {
        if (availableMenu.isEmpty()) {
            return Result.success(
                AiOrderResult(
                    reply = "The Madurai menu is currently empty. Ask an admin to load the sample menu first!",
                    matchedItems = emptyList(),
                    readyToOrder = false,
                )
            )
        }

        val catalogSummary = availableMenu.joinToString(separator = "\n") { item ->
            "- id=${item.id} | name=${item.name} | hotel=${item.hotelName} (${item.hotelArea}) | " +
                "cat=${item.categoryName} | veg=${item.veg} | price=₹${item.price.toInt()} | " +
                "discount=${item.discountPercent}% | finalPrice=₹${item.computedFinalPrice.toInt()} | rating=${item.rating}"
        }

        val prompt = """
            LIVE MENU:
            $catalogSummary

            CUSTOMER REQUEST:
            "$userPrompt"

            Match the best items using their exact `id` values. Return structured JSON.
        """.trimIndent()

        return try {
            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }

            val json = JSONObject(rawJson)
            val reply = json.optString("reply", "Here are the best matching dishes from KK Foods!")
            val readyToOrder = json.optBoolean("readyToOrder", false)
            val matchedArray = json.optJSONArray("matchedItems")
            val byId = availableMenu.associateBy { it.id }

            val matched = mutableListOf<AiMatchedOrderItem>()
            if (matchedArray != null) {
                for (i in 0 until matchedArray.length()) {
                    val obj = matchedArray.optJSONObject(i) ?: continue
                    val id = obj.optString("foodItemId")
                    val qty = obj.optInt("quantity", 1).coerceIn(1, 20)
                    val item = byId[id] ?: continue
                    matched.add(AiMatchedOrderItem(foodItem = item, quantity = qty))
                }
            }

            Result.success(AiOrderResult(reply = reply, matchedItems = matched, readyToOrder = readyToOrder))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI request timed out after fallback", e)
            Result.failure(IllegalStateException("AI assistant timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI order request failed", e)
            Result.failure(e)
        }
    }
}
