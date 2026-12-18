package com.plainsuite.plainspend.data.scanner

import android.content.ContentResolver
import android.net.Uri
import com.plainsuite.plainspend.data.model.ExpenseCategory
import com.plainsuite.plainspend.data.preferences.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.time.LocalDate

typealias ScannedReceiptResult = ExtractedExpense

class GeminiReceiptScanner {

    suspend fun fetchAvailableModels(apiKey: String): List<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) return@withContext emptyList()

        val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("x-goog-api-key", cleanKey)
        }

        val responseCode: Int
        val responseBody: String
        try {
            responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        } catch (_: IOException) {
            return@withContext emptyList()
        } finally {
            connection.disconnect()
        }

        if (responseCode !in 200..299) return@withContext emptyList()
        parseAvailableModels(responseBody)
    }

    suspend fun scanReceipt(
        contentResolver: ContentResolver,
        imageUri: Uri,
        apiKey: String,
        model: String,
        availableCategories: List<String>,
        onModelResolved: (suspend (String) -> Unit)? = null
    ): ScannedReceiptResult = withContext(Dispatchers.IO) {
        val base64Jpeg = ReceiptImageProcessor.encodeToBase64Jpeg(contentResolver, imageUri)
        val categoryChoices = availableCategories.ifEmpty {
            ExpenseCategory.entries.map { it.label }
        }
        val categoriesText = categoryChoices.joinToString(", ")
        val prompt = buildString {
            append("Analyze this receipt image and extract the expense details. ")
            append("Return ONLY JSON matching the schema. ")
            append("For 'amount', return the final total paid as a plain number. ")
            append("For 'category', pick the single best exact match from this list: [$categoriesText]. ")
            append("If none fit well, return \"Misc\". ")
            append("For 'date', extract the receipt date as YYYY-MM-DD, or null if unreadable. ")
            append("For 'note', write a short merchant or item summary (max 40 characters).")
        }

        executeStructuredExtract(
            apiKey = apiKey,
            model = model,
            mimeType = "image/jpeg",
            base64Data = base64Jpeg,
            prompt = prompt,
            availableCategories = categoryChoices,
            unreadableMessage = "Could not read receipt.",
            onModelResolved = onModelResolved
        )
    }

    suspend fun extractFromVoice(
        base64Mp4: String,
        apiKey: String,
        model: String,
        currencyUnit: String,
        availableCategories: List<String>,
        today: LocalDate = LocalDate.now(),
        onModelResolved: (suspend (String) -> Unit)? = null
    ): ScannedReceiptResult = withContext(Dispatchers.IO) {
        val categoryChoices = availableCategories.ifEmpty {
            ExpenseCategory.entries.map { it.label }
        }
        val categoriesText = categoryChoices.joinToString(", ")
        val cleanCurrency = currencyUnit.trim().ifBlank { "MMK" }
        val prompt = buildString {
            append("Listen to this spoken expense note and extract the expense details. ")
            append("The audio may be in English, Burmese, or mixed Burmese and English. ")
            append("Today's date is ${today}. ")
            append("The user's active currency is $cleanCurrency. ")
            append("Return ONLY JSON matching the schema. ")
            append("For 'amount', return the numeric amount spent in $cleanCurrency as a plain number. ")
            append("For 'category', pick the single best exact match from this list: [$categoriesText]. ")
            append("If none fit well, return \"Misc\". ")
            append("For 'date', resolve relative dates (e.g. 'yesterday' -> ${today.minusDays(1)}) into YYYY-MM-DD format, or return null if no date is mentioned or implied. ")
            append("For 'note', write a short, clean merchant or item description (max 40 characters).")
        }

        executeStructuredExtract(
            apiKey = apiKey,
            model = model,
            mimeType = "audio/mp4",
            base64Data = base64Mp4,
            prompt = prompt,
            availableCategories = categoryChoices,
            today = today,
            unreadableMessage = "Could not understand voice expense.",
            onModelResolved = onModelResolved
        )
    }

    private suspend fun executeStructuredExtract(
        apiKey: String,
        model: String,
        mimeType: String,
        base64Data: String,
        prompt: String,
        availableCategories: List<String>,
        today: LocalDate = LocalDate.now(),
        unreadableMessage: String,
        onModelResolved: (suspend (String) -> Unit)?
    ): ScannedReceiptResult {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            error("No Gemini API key configured.")
        }

        val requestedModel = model.trim().ifBlank { PreferencesRepository.DEFAULT_GEMINI_MODEL }
        val requestPayload = buildRequestBody(
            mimeType = mimeType,
            base64Data = base64Data,
            prompt = prompt
        )

        val firstAttempt = postGenerateContent(cleanKey, requestedModel, requestPayload)
        if (firstAttempt.code in 200..299) {
            return parseSuccessResponse(
                responseBody = firstAttempt.body,
                availableCategories = availableCategories,
                today = today,
                unreadableMessage = unreadableMessage
            )
        }

        val firstErrorMsg = extractApiErrorMessage(firstAttempt.body)
        if (isModelUnavailableError(firstAttempt.code, firstErrorMsg) || firstAttempt.code == 429) {
            val liveModels = fetchAvailableModels(cleanKey)
            val fallbackModel = pickBestFallbackModel(
                availableModels = liveModels,
                excludedModel = requestedModel
            )
            if (fallbackModel != null) {
                val retryAttempt = postGenerateContent(cleanKey, fallbackModel, requestPayload)
                if (retryAttempt.code in 200..299) {
                    onModelResolved?.invoke(fallbackModel)
                    return parseSuccessResponse(
                        responseBody = retryAttempt.body,
                        availableCategories = availableCategories,
                        today = today,
                        unreadableMessage = unreadableMessage
                    )
                }
                val retryErrorMsg = extractApiErrorMessage(retryAttempt.body)
                throwApiError(retryAttempt.code, retryErrorMsg)
            }
        }

        throwApiError(firstAttempt.code, firstErrorMsg)
    }

    private data class HttpResult(val code: Int, val body: String)

    private fun postGenerateContent(
        apiKey: String,
        model: String,
        requestPayload: String
    ): HttpResult {
        val endpoint = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/${Uri.encode(model)}:generateContent"
        )
        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 45_000
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        return try {
            connection.outputStream.use { out ->
                out.write(requestPayload.toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResult(code, body)
        } catch (_: UnknownHostException) {
            error("Offline or unable to reach Gemini API.")
        } catch (_: SocketTimeoutException) {
            error("Request timed out. Please try again.")
        } catch (_: IOException) {
            error("Network error while contacting Gemini API.")
        } finally {
            connection.disconnect()
        }
    }

    private fun throwApiError(responseCode: Int, apiError: String): Nothing {
        when (responseCode) {
            400, 401, 403 -> {
                val lower = apiError.lowercase()
                if (lower.contains("api key") || responseCode == 401 || responseCode == 403) {
                    error("Invalid Gemini API key. Check Settings.")
                }
                error(apiError.ifBlank { "Request rejected (HTTP $responseCode)." })
            }
            404 -> error(apiError.ifBlank { "Selected Gemini model is unavailable. Pick another in Settings." })
            429 -> error("Gemini rate limit reached. Try again shortly.")
            else -> error(apiError.ifBlank { "Gemini API error (HTTP $responseCode)." })
        }
    }

    private fun buildRequestBody(
        mimeType: String,
        base64Data: String,
        prompt: String
    ): String {
        val schema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put(
                        "amount",
                        JSONObject().apply {
                            put("type", "NUMBER")
                            put("description", "Final total amount spent")
                        }
                    )
                    put(
                        "category",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("description", "Best matching category from the provided list, or Misc")
                        }
                    )
                    put(
                        "date",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("nullable", true)
                            put("description", "Expense date in YYYY-MM-DD format, or null if unreadable/unspecified")
                        }
                    )
                    put(
                        "note",
                        JSONObject().apply {
                            put("type", "STRING")
                            put("description", "Short merchant or item summary, max 40 chars")
                        }
                    )
                }
            )
            put("required", JSONArray(listOf("amount", "category", "note")))
        }

        val parts = JSONArray().apply {
            put(
                JSONObject().apply {
                    put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", mimeType)
                            put("data", base64Data)
                        }
                    )
                }
            )
            put(
                JSONObject().apply {
                    put("text", prompt)
                }
            )
        }

        val root = JSONObject().apply {
            put(
                "contents",
                JSONArray().apply {
                    put(JSONObject().apply { put("parts", parts) })
                }
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("responseSchema", schema)
                }
            )
        }
        return root.toString()
    }

    private fun extractApiErrorMessage(responseBody: String): String {
        if (responseBody.isBlank()) return ""
        return runCatching {
            JSONObject(responseBody)
                .optJSONObject("error")
                ?.optString("message")
                ?.trim()
                .orEmpty()
        }.getOrDefault("")
    }

    private fun parseAvailableModels(responseBody: String): List<String> {
        val root = runCatching { JSONObject(responseBody) }.getOrNull() ?: return emptyList()
        val array = root.optJSONArray("models") ?: return emptyList()
        val candidates = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                var supportsGenerate = false
                for (m in 0 until methods.length()) {
                    if (methods.optString(m) == "generateContent") {
                        supportsGenerate = true
                        break
                    }
                }
                if (!supportsGenerate) continue

                val id = obj.optString("name").removePrefix("models/").trim()
                val lower = id.lowercase()
                if (!lower.startsWith("gemini-")) continue
                if (
                    lower.contains("tts") ||
                    lower.contains("image") ||
                    lower.contains("embedding") ||
                    lower.contains("robotics") ||
                    lower.contains("computer-use") ||
                    lower.contains("deep-research") ||
                    lower.contains("customtools") ||
                    lower.contains("omni") ||
                    lower.contains("live")
                ) {
                    continue
                }
                add(id)
            }
        }
        return prioritizeModels(candidates)
    }

    private fun parseSuccessResponse(
        responseBody: String,
        availableCategories: List<String>,
        today: LocalDate,
        unreadableMessage: String
    ): ScannedReceiptResult {
        val root = runCatching { JSONObject(responseBody) }
            .getOrElse { error("Unreadable response from Gemini.") }

        val candidates = root.optJSONArray("candidates")
            ?: error(unreadableMessage)
        if (candidates.length() == 0) {
            error(unreadableMessage)
        }

        val parts = candidates.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?: error(unreadableMessage)

        val rawJsonText = buildString {
            for (i in 0 until parts.length()) {
                val partText = parts.optJSONObject(i)?.optString("text")
                if (!partText.isNullOrBlank()) {
                    append(partText)
                }
            }
        }.trim()

        if (rawJsonText.isEmpty()) {
            error(unreadableMessage)
        }

        val cleanJsonText = rawJsonText
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val extracted = runCatching { JSONObject(cleanJsonText) }
            .getOrElse { error("Extracted details could not be parsed.") }

        val amount = extracted.optDouble("amount", Double.NaN)
        if (!amount.isFinite() || amount <= 0.0) {
            error("Could not detect a valid amount.")
        }

        val rawCategory = extracted.optString("category", "").trim()
        val matchedCategory = matchCategory(rawCategory, availableCategories)

        val rawDate = extracted.opt("date")?.takeIf { it != JSONObject.NULL }?.toString()?.trim()
        val parsedDate = rawDate
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            ?.let { dateText ->
                runCatching { LocalDate.parse(dateText) }.getOrNull()
            }
            ?.takeIf { !it.isAfter(today) }

        val note = extracted.optString("note", "")
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(40)

        return ScannedReceiptResult(
            amount = amount,
            category = matchedCategory,
            date = parsedDate,
            note = note
        )
    }

    companion object {
        fun matchCategory(rawCategory: String, availableCategories: List<String>): String {
            val normalized = rawCategory.trim()
            if (normalized.isNotEmpty()) {
                availableCategories.firstOrNull {
                    it.equals(normalized, ignoreCase = true)
                }?.let { return it }
            }
            return availableCategories.firstOrNull {
                it.equals(ExpenseCategory.MISC.label, ignoreCase = true)
            } ?: ExpenseCategory.MISC.label
        }

        fun isModelUnavailableError(httpCode: Int, message: String): Boolean {
            if (httpCode == 404) return true
            val lower = message.lowercase()
            return lower.contains("no longer available") ||
                lower.contains("not found") ||
                lower.contains("deprecated")
        }

        fun prioritizeModels(models: List<String>): List<String> {
            return models
                .distinct()
                .sortedWith(
                    compareByDescending<String> { it.contains("flash", ignoreCase = true) }
                        .thenByDescending { !it.contains("omni", ignoreCase = true) }
                        .thenByDescending { !it.contains("latest", ignoreCase = true) }
                        .thenByDescending { !it.contains("preview", ignoreCase = true) }
                        .thenByDescending { !it.contains("lite", ignoreCase = true) }
                        .thenByDescending { !it.contains("2.5", ignoreCase = true) && !it.contains("2.0", ignoreCase = true) }
                        .thenByDescending { it }
                )
        }

        fun pickBestFallbackModel(
            availableModels: List<String>,
            excludedModel: String
        ): String? {
            return prioritizeModels(availableModels)
                .firstOrNull { !it.equals(excludedModel, ignoreCase = true) }
        }
    }
}
