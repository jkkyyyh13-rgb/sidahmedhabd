package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

// --- Gemini REST API Requests & Configs ---

@JsonClass(generateAdapter = true)
data class GeminiPart(val text: String)

@JsonClass(generateAdapter = true)
data class GeminiContent(val parts: List<GeminiPart>)

@JsonClass(generateAdapter = true)
data class ResponseFormatSchema(val mimeType: String)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val temperature: Double = 0.0,
    val responseMimeType: String = "application/json"
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig(),
    val systemInstruction: GeminiContent? = null
)

// --- Task 1: Matching Outputs ---
@JsonClass(generateAdapter = true)
data class MatchItem(
    val email: String,
    val match_score: Int,
    val reason: String // Arabic reason, max 10 words
)

@JsonClass(generateAdapter = true)
data class MatchResponse(val matches: List<MatchItem>)

// --- Task 2: Moderation Outputs ---
@JsonClass(generateAdapter = true)
data class ModerationResponse(
    val status: String, // approve/reject/review_needed
    val violation_type: String, // none, hate_speech, harassment, etc.
    val confidence: Double,
    val reason: String // Arabic reason
)

// --- Task 3: Feed Ranking Outputs ---
@JsonClass(generateAdapter = true)
data class FeedRankingResponse(
    val ranked_post_ids: List<Int>,
    val reason: String // Arabic reason for top post
)

// --- Task 4: Spam Detection Outputs ---
@JsonClass(generateAdapter = true)
data class SpamResponse(
    val is_spam: Boolean,
    val spam_type: String,
    val confidence: Double
)

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun getApiKey(): String {
        return BuildConfig.GEMINI_API_KEY
    }

    private suspend fun callGeminiApiRaw(prompt: String, systemPrompt: String? = null): String? = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is not configured or holds placeholder value.")
            return@withContext null
        }

        try {
            val systemContent = systemPrompt?.let {
                GeminiContent(parts = listOf(GeminiPart(text = it)))
            }

            val requestObj = GeminiRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                generationConfig = GeminiGenerationConfig(temperature = 0.0, responseMimeType = "application/json"),
                systemInstruction = systemContent
            )

            val adapter = moshi.adapter(GeminiRequest::class.java)
            val jsonRequestBody = adapter.toJson(requestObj)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = jsonRequestBody.toRequestBody(mediaType)

            val url = "$BASE_URL?key=$apiKey"
            val httpRequest = Request.Builder()
                .url(url)
                .post(requestBody)
                .addHeader("Content-Type", "application/json")
                .build()

            okHttpClient.newCall(httpRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string()
                    Log.e(TAG, "API Error: ${response.code} - ${response.message}. Body: $errorBody")
                    return@withContext null
                }

                val responseBody = response.body?.string() ?: return@withContext null
                Log.d(TAG, "API Response Successful")
                
                // Parse the native Gemini Response structure
                // Response -> candidates[0] -> content -> parts[0] -> text
                val rootJson = JSONObject(responseBody)
                val candidates = rootJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text")
                        }
                    }
                }
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exceptions in callGeminiApiRaw: ${e.message}", e)
            null
        }
    }

    // --- Task 1: Matching ---
    suspend fun getMatches(targetUserJson: String, candidatePoolJson: String): MatchResponse {
        val systemPrompt = """
            You are Wasl Matchmaking Engine. 
            Identify the top matches from candidate pool for target user.
            You must output JSON with MIME type application/json schema:
            { "matches": [ { "email": "candidate_email", "match_score": 95, "reason": "عربي (max 10 words)" } ] }
            Do not recommend more than 5 candidates. Keep reasons in fluent classic Arabic pointing out mutual interests/goals, maximum 10 words.
        """.trimIndent()

        val prompt = """
            Target User: $targetUserJson
            Candidate Pool: $candidatePoolJson
        """.trimIndent()

        val rawResponse = callGeminiApiRaw(prompt, systemPrompt)
        if (rawResponse != null) {
            try {
                val adapter = moshi.adapter(MatchResponse::class.java)
                val cleanResponse = cleanJsonString(rawResponse)
                return adapter.fromJson(cleanResponse) ?: getFallbackMatches(targetUserJson, candidatePoolJson)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse MatchResponse, fallback to default", e)
            }
        }
        return getFallbackMatches(targetUserJson, candidatePoolJson)
    }

    // --- Task 2: Moderation ---
    suspend fun moderateText(text: String): ModerationResponse {
        val systemPrompt = """
            You are Wasl Content Moderation AI. 
            Analyze text content and deny if it contains explicit inappropriate content, religious discrimination, hate speech, vulgarity, or extreme secular politics.
            Otherwise approve. Return a JSON with the following schema:
            { "status": "approve" / "reject" / "review_needed", "violation_type": "none" or name of violation, "confidence": 0.0 to 1.0, "reason": "Arabic reason explaining status" }
            Provide a polite and helpful Arabic reason representing content guidelines.
        """.trimIndent()

        val rawResponse = callGeminiApiRaw("Text Content: \"$text\"", systemPrompt)
        if (rawResponse != null) {
            try {
                val adapter = moshi.adapter(ModerationResponse::class.java)
                val cleanResponse = cleanJsonString(rawResponse)
                return adapter.fromJson(cleanResponse) ?: getFallbackModeration(text)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse ModerationResponse", e)
            }
        }
        return getFallbackModeration(text)
    }

    // --- Task 3: Feed Ranking ---
    suspend fun rankFeed(userJson: String, postsJson: String): FeedRankingResponse {
        val systemPrompt = """
            You are Wasl Feed Ranker. 
            Analyze user profile and a list of posts. Return a JSON object with ranked posts order:
            { "ranked_post_ids": [list of integers], "reason": "Arabic reason explaining top matching post in under 12 words" }
            Match them dynamically based on user goals, interests, and field of study. No infinite scrolling.
        """.trimIndent()

        val prompt = """
            User Profile: $userJson
            Post List: $postsJson
        """.trimIndent()

        val rawResponse = callGeminiApiRaw(prompt, systemPrompt)
        if (rawResponse != null) {
            try {
                val adapter = moshi.adapter(FeedRankingResponse::class.java)
                val cleanResponse = cleanJsonString(rawResponse)
                return adapter.fromJson(cleanResponse) ?: getFallbackRanking(postsJson)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse FeedRankingResponse", e)
            }
        }
        return getFallbackRanking(postsJson)
    }

    // --- Task 4: Spam Detection ---
    suspend fun detectSpam(text: String): SpamResponse {
        val systemPrompt = """
            You are Wasl AntiSpam Guard. 
            Analyze the input text and detect if it is spam, commercial ad, cryptocurrency bait, mass promotion, or link-farming.
            Return a JSON object:
            { "is_spam": true/false, "spam_type": "promotion" / "commercial" / "none" / "link", "confidence": 0.0 to 1.0 }
        """.trimIndent()

        val rawResponse = callGeminiApiRaw("Text Content: \"$text\"", systemPrompt)
        if (rawResponse != null) {
            try {
                val adapter = moshi.adapter(SpamResponse::class.java)
                val cleanResponse = cleanJsonString(rawResponse)
                return adapter.fromJson(cleanResponse) ?: getFallbackSpam(text)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse SpamResponse", e)
            }
        }
        return getFallbackSpam(text)
    }

    // Cleaning trailing markups generated sometimes by some formats
    private fun cleanJsonString(input: String): String {
        var clean = input.trim()
        if (clean.startsWith("```json")) {
            clean = clean.substring(7)
        } else if (clean.startsWith("```")) {
            clean = clean.substring(3)
        }
        if (clean.endsWith("```")) {
            clean = clean.substring(0, clean.length - 3)
        }
        return clean.trim()
    }

    // --- Deterministic Fallbacks for offline operations ---

    private fun getFallbackMatches(targetUserJson: String, candidatePoolJson: String): MatchResponse {
        val list = mutableListOf<MatchItem>()
        try {
            val target = JSONObject(targetUserJson)
            val candidates = JSONArray(candidatePoolJson)
            
            val targetInterests = target.optString("interests").lowercase()
            val targetCity = target.optString("city").lowercase()

            for (i in 0 until candidates.length()) {
                val cand = candidates.getJSONObject(i)
                val candEmail = cand.optString("email")
                val candInterests = cand.optString("interests").lowercase()
                val candCity = cand.optString("city").lowercase()

                var score = 50
                if (targetCity == candCity) score += 25
                
                // Match overlapping interest terms
                val sharedKeywords = targetInterests.split(",", " ", ";")
                    .map { it.trim().lowercase() }
                    .filter { it.length > 2 && candInterests.contains(it) }

                score += (sharedKeywords.size * 10).coerceAtMost(25)

                val candName = cand.optString("name")
                val arabicReason = "اهتمامات مشتركة في " + if (sharedKeywords.isNotEmpty()) {
                    sharedKeywords.take(2).joinToString(" و ")
                } else {
                    "العمل التعاوني والدراسة"
                }

                list.add(MatchItem(email = candEmail, match_score = score, reason = arabicReason))
            }
        } catch (e: Exception) {
            // Safe static fallback
            Log.e(TAG, "Fallback computation error: ${e.message}")
            list.add(MatchItem("ahmed.tech@wasl.net", 85, "مشارك مهتم بالتقنية والقران الكريم"))
            list.add(MatchItem("abdullah.hifz@wasl.net", 75, "مهتم بدراسات تحفيظ القران برياض"))
        }

        val sorted = list.sortedByDescending { it.match_score }.take(5)
        return MatchResponse(matches = sorted)
    }

    private fun getFallbackModeration(text: String): ModerationResponse {
        val lowercase = text.lowercase()
        // Basic keywords block list
        val harmfulWords = listOf("crypto promo", "buy drugs", "hate", "scam", "vulgar", "dating")
        for (word in harmfulWords) {
            if (lowercase.contains(word)) {
                return ModerationResponse(
                    status = "reject",
                    violation_type = "harmful_content",
                    confidence = 0.9,
                    reason = "تم رفض المحتوى لمخالفته إرشادات مجتمع وصل المحافظ"
                )
            }
        }
        return ModerationResponse(
            status = "approve",
            violation_type = "none",
            confidence = 1.0,
            reason = "المحتوى يبدو مناسبا ومحترما"
        )
    }

    private fun getFallbackRanking(postsJson: String): FeedRankingResponse {
        val ids = mutableListOf<Int>()
        try {
            val array = JSONArray(postsJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                ids.add(obj.optInt("id"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in ranking fallback: ${e.message}")
        }
        return FeedRankingResponse(
            ranked_post_ids = ids,
            reason = "ترتيب افتراضي حسب التاريخ والاهتمامات"
        )
    }

    private fun getFallbackSpam(text: String): SpamResponse {
        val lowercase = text.lowercase()
        val spamIndicators = listOf("buy now", "click here", "make money online", "invest today", "whatsapp group link")
        for (ind in spamIndicators) {
            if (lowercase.contains(ind)) {
                return SpamResponse(is_spam = true, spam_type = "promotion", confidence = 0.85)
            }
        }
        return SpamResponse(is_spam = false, spam_type = "none", confidence = 1.0)
    }
}
