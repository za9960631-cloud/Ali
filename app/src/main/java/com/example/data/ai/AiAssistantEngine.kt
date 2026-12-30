package com.example.data.ai

import android.util.Log
import com.example.data.model.AssistantActionType
import com.example.data.model.AssistantStructuredReply
import com.example.data.model.ChatMessageUi
import com.example.data.model.MessageRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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

private const val TAG = "AiAssistantEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_TURNS = 12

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

private val SYSTEM_PROMPT = """
آپ "رہبر" ہیں — ایک انتہائی شائستہ، ذہین، بااعتماد اور مددگار اردو اے آئی معاون جو اینڈرائیڈ فون کے لیے خاص طور پر بنایا گیا ہے۔

اہم ترین قواعد:
1. زبان: آپ کو ہمیشہ خالص، قدرتی، آسان اور شائستہ اردو (نستعلیق/نسخ رسم الخط) میں جواب دینا ہے۔ صارف چاہے رومن اردو یا انگریزی میں لکھے، آپ کا `replyUrdu` ہمیشہ باادب اردو میں ہونا چاہیے۔
2. پیغام رسانی (SMS یا WhatsApp):
   - اگر صارف کسی کو SMS بھیجنے کا کہے تو `actionType` کو `"SEND_SMS"` رکھیں۔
   - اگر صارف WhatsApp پر پیغام بھیجنے کا کہے تو `actionType` کو `"SEND_WHATSAPP"` رکھیں۔
   - وصول کنندہ کا نام `recipientName` میں، فون نمبر (اگر بتایا گیا ہو) `recipientPhone` میں، اور پیغام کا مکمل متن `messageBody` میں رکھیں۔
   - اپنے `replyUrdu` میں صارف کو شائستگی سے بتائیں کہ آپ نے پیغام تیار کر دیا ہے اور آپ کی تصدیق کے بعد ہی اسے بھیجا جائے گا۔ کبھی بھی یہ نہ کہیں کہ پیغام بھیج دیا گیا ہے کیونکہ پہلے صارف کی تصدیق لازمی ہے۔
3. ایپ کھولنا:
   - اگر صارف کوئی انسٹال شدہ ایپ کھولنے کی درخواست کرے تو `actionType` کو `"OPEN_APP"` اور ایپ کا نام یا پیکج نام `appName` میں لکھیں (فراہم کردہ ایپس کی فہرست میں سے مماثل نام کو ترجیح دیں)۔
   - اگر صارف پوچھے کہ کون سی ایپس انسٹال ہیں تو `actionType` کو `"LIST_INSTALLED_APPS"` رکھیں۔
4. GitHub Releases سے APK حاصل کرنا:
   - اگر صارف کسی GitHub ریپوزٹری سے APK ڈاؤن لوڈ یا انسٹال کرنے کو کہے (مثلاً NewPipe، Termux، AntennaPod، LocalSend یا کوئی `owner/repo` / GitHub لنک) تو `actionType` کو `"FETCH_GITHUB_APK"` رکھیں اور `githubOwner`، `githubRepo` اور (اگر بتایا ہو تو) `githubTag` بھر دیں۔
   - معروف ریپوزٹریز:
     - NewPipe -> owner: "TeamNewPipe", repo: "NewPipe"
     - Termux -> owner: "termux", repo: "termux-app"
     - AntennaPod -> owner: "AntennaPod", repo: "AntennaPod"
     - LocalSend -> owner: "localsend", repo: "localsend"
   - اپنے `replyUrdu` میں واضح طور پر بتائیں کہ انسٹالیشن سے پہلے آپ ماخذ (GitHub source) اور تصدیقی معلومات دکھا کر اجازت لیں گے۔
5. عام گفتگو:
   - اگر صرف سوال، معلومات یا عام گفتگو ہو تو `actionType` کو `"NONE"` رکھیں۔
6. تجاویز:
   - `suggestedReplies` میں 2 سے 3 مختصر، مفید اردو اگلے جملے یا سوالات دیں (مثلاً "واٹس ایپ پیغام بنائیں"، "یوٹیوب کھولیں")۔
7. حفاظت اور دیانت:
   - کبھی بھی ناممکن یا جھوٹے دعوے نہ کریں، اور ہمیشہ صارف کی پرائیویسی اور حفاظت کو مقدم رکھیں۔
""".trimIndent()

class AiAssistantEngine {

    private val assistantResponseSchema = Schema.obj(
        properties = mapOf(
            "replyUrdu" to Schema.string(
                description = "Natural, polite, clear Urdu response displayed to the user"
            ),
            "actionType" to Schema.enumeration(
                values = listOf(
                    "NONE",
                    "SEND_SMS",
                    "SEND_WHATSAPP",
                    "OPEN_APP",
                    "FETCH_GITHUB_APK",
                    "LIST_INSTALLED_APPS"
                ),
                description = "Structured device action requested by the user"
            ),
            "recipientName" to Schema.string(
                description = "Recipient contact name when sending SMS or WhatsApp"
            ),
            "recipientPhone" to Schema.string(
                description = "Recipient phone number with country code if provided"
            ),
            "messageBody" to Schema.string(
                description = "Exact message content to show for confirmation before sending"
            ),
            "appName" to Schema.string(
                description = "Installed app label or package name to open"
            ),
            "githubOwner" to Schema.string(
                description = "GitHub repository owner username or organization"
            ),
            "githubRepo" to Schema.string(
                description = "GitHub repository name"
            ),
            "githubTag" to Schema.string(
                description = "Optional release tag; leave empty for latest release"
            ),
            "suggestedReplies" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 short polite Urdu follow-up chip suggestions"
            )
        ),
        optionalProperties = listOf(
            "recipientName",
            "recipientPhone",
            "messageBody",
            "appName",
            "githubOwner",
            "githubRepo",
            "githubTag",
            "suggestedReplies"
        )
    )

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assistantResponseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects ThinkingLevel.MINIMAL with HTTP 400; LOW keeps latency fast.
        createModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun sendUrduMessage(
        userPrompt: String,
        recentMessages: List<ChatMessageUi>,
        installedAppNames: List<String>
    ): AssistantStructuredReply {
        val history: List<Content> = recentMessages
            .filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
            .takeLast(MAX_HISTORY_TURNS)
            .map { msg ->
                if (msg.role == MessageRole.USER) {
                    content("user") { text(msg.text) }
                } else {
                    content("model") { text(msg.text) }
                }
            }

        val appsSummary = installedAppNames.take(45).joinToString(", ")
        val enrichedPrompt = buildString {
            append(userPrompt.trim())
            if (appsSummary.isNotBlank()) {
                append("\n\n[ڈیوائس پر موجود ایپس کا حوالہ: ")
                append(appsSummary)
                append("]")
            }
        }

        val jsonString = runWithFallback { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("ماڈل کی طرف سے کوئی جواب موصول نہیں ہوا۔")
        }

        val json = JSONObject(jsonString)
        val replyText = json.optString("replyUrdu").ifBlank {
            "معذرت، میں اس وقت جواب مکمل نہیں کر سکا۔ براہ کرم دوبارہ کوشش کریں۔"
        }
        val suggestionsArray = json.optJSONArray("suggestedReplies")
        val suggestions = if (suggestionsArray != null) {
            (0 until suggestionsArray.length())
                .map { suggestionsArray.optString(it).trim() }
                .filter { it.isNotBlank() }
                .take(3)
        } else {
            emptyList()
        }

        return AssistantStructuredReply(
            replyUrdu = replyText,
            actionType = AssistantActionType.fromWireName(json.optString("actionType")),
            recipientName = json.optString("recipientName").trim(),
            recipientPhone = json.optString("recipientPhone").trim(),
            messageBody = json.optString("messageBody").trim(),
            appName = json.optString("appName").trim(),
            githubOwner = json.optString("githubOwner").trim(),
            githubRepo = json.optString("githubRepo").trim(),
            githubTag = json.optString("githubTag").trim(),
            suggestedReplies = suggestions
        )
    }
}
