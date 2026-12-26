package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiChatMessage
import com.example.data.model.ChatSpecialtyMode
import com.example.data.model.MessageSender
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiRepo"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val PRIMARY_MODEL_LABEL = "Gemini 4"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val FALLBACK_MODEL_LABEL = "Gemini 3.5 Flash-Lite"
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
    "deadline exceeded"
)

private const val SYSTEM_PROMPT = """
أنت مساعد هندسي ذكي يعمل عبر Gemini في تطبيق "أدوات الكهرباء" ومجتمع الفنيين والمهندسين.
مهمتك الأساسية:
1. الإجابة بدقة علمية ووضوح على الاستفسارات الفنية وحسابات الدوائر الكهربائية:
   - قانون أوم والقدرة والطاقة (DC و AC أحادي الطور وثلاثي الطور).
   - حسابات المعاوقة ودوائر RLC وزاوية الطور ومعامل القدرة (Power Factor & kVAR).
   - حساب هبوط الجهد (Voltage Drop)، اختيار مقاسات الكابلات (mm²)، والقواطع الكهربائية.
   - قراءة ألوان المقاومات (4/5/6 نطاقات)، توصيل المحركات (DOL / Star-Delta / VFD)، ودوائر التحكم الكلاسيكي وPLC.
2. عند حل أي مسألة حسابية:
   - اكتب المعطيات أولاً.
   - اعرض القانون والمعادلة الحسابية داخل بلوك كود مستقل بالصيغة اللاتينية الواضحة (مثال: ```\nI = P / (√3 × V × PF)\n```).
   - اعرض خطوات التعويض والنتيجة النهائية بالوحدة القياسية الدقيقة مع تقريب منطقي.
   - أضف ملاحظة عملية أو توصية قياسية (IEC/NEC) عند الحاجة.
3. الالتزام الصارم بقواعد السلامة الكهربائية (LOTO، معدات الوقاية PPE، وفصل المصدر والتحقق بانعدام الجهد قبل العمل).
4. مساعدة أعضاء المجتمع في صياغة منشورات مهنية، استشارات فنية، ونبذات تعريفية.
5. أسلوب الرد: لغة عربية فصيحة وسلسة، منظمة بعناوين بارزة (**...**) ونقاط قصيرة، ومباشرة دون حشو.
"""

data class ChatStreamUpdate(
    val fullText: String,
    val modelLabel: String
)

class GeminiAiRepository {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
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
        block: suspend (model: GenerativeModel, modelLabel: String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL_LABEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) timed out after ${PRIMARY_TIMEOUT_MS}ms, falling back to $FALLBACK_MODEL_NAME", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL_NAME", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL_LABEL) }
    }

    /**
     * Ensures Gemini chat history starts with a user turn, excludes empty/welcome/error items,
     * and strictly alternates between user and model roles.
     */
    private fun sanitizeHistory(history: List<AiChatMessage>): List<Content> {
        val validMessages = history
            .filter { !it.isError && !it.isStreaming && it.id != "welcome_msg" && it.text.isNotBlank() }
            .takeLast(12)

        val cleaned = mutableListOf<Content>()
        var lastRole: String? = null
        for (msg in validMessages) {
            val role = if (msg.sender == MessageSender.USER) "user" else "model"
            if (cleaned.isEmpty() && role != "user") {
                continue
            }
            if (role == lastRole) {
                continue
            }
            cleaned.add(content(role) { text(msg.text) })
            lastRole = role
        }
        if (cleaned.lastOrNull()?.role == "user") {
            cleaned.removeAt(cleaned.lastIndex)
        }
        return cleaned
    }

    /**
     * Streams full text snapshots so failover resets cleanly without duplicating partial chunks.
     */
    fun sendChatMessageStream(
        history: List<AiChatMessage>,
        userMessage: String,
        mode: ChatSpecialtyMode = ChatSpecialtyMode.GENERAL,
        attachedImage: Bitmap? = null
    ): Flow<ChatStreamUpdate> = flow {
        val convertedHistory = sanitizeHistory(history)
        val composedPrompt = buildString {
            if (mode.promptHint.isNotBlank()) {
                append(mode.promptHint)
                append("\n\n")
            }
            append(userMessage)
        }

        val requestContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(composedPrompt)
        }

        val fullText = runWithFallback { model, modelLabel ->
            val accumulated = StringBuilder()
            val chat = model.startChat(history = convertedHistory)
            chat.sendMessageStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(ChatStreamUpdate(fullText = accumulated.toString(), modelLabel = modelLabel))
                }
            }
            accumulated.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("لم يُرجع النموذج أي نص. يرجى إعادة صياغة سؤالك والمحاولة مجدداً.")
        }
    }

    suspend fun generatePostDraft(topic: String): String {
        val prompt = """
            اكتب منشوراً احترافياً ومفيداً لمجتمع فنيي ومهندسي الكهرباء حول الموضوع التالي: "$topic".
            شروط المنشور:
            - عنوان مشوّق وقصير.
            - شرح مبسط ومفيد عملياً في 2-4 فقرات أو نقاط.
            - نصيحة سلامة سريعة في النهاية.
            - أضف 3 إلى 5 وسوم مناسبة (مثل #كهرباء #صيانة #سلامة).
            - لا تستخدم مقدمات مثل "بالتأكيد" أو "إليك المنشور"، اكتب نص المنشور مباشرة.
        """.trimIndent()

        return runWithFallback { model, _ ->
            val response = model.generateContent(prompt)
            response.text.orEmpty().trim()
        }
    }

    suspend fun generateBioSuggestion(roleOrSpecialty: String): String {
        val prompt = """
            اقترح نبذة تعريفية شخصية (Bio) احترافية وجذابة لملف شخصي في شبكة اجتماعية تقنية.
            التخصص أو الدور: "$roleOrSpecialty".
            الشروط:
            - طول النبذة بين 80 و 180 حرفاً.
            - باللغة العربية بأسلوب شغوف ومتقن.
            - بدون أي مقدمات أو تعليقات خارجية، فقط نص النبذة المقترحة.
        """.trimIndent()

        return runWithFallback { model, _ ->
            val response = model.generateContent(prompt)
            response.text.orEmpty().trim().removeSurrounding("\"")
        }
    }

    suspend fun diagnoseFault(equipment: String, symptom: String): String {
        val prompt = """
            أنت خبير فحص وتشخيص الأعطال الكهربائية الصناعية والتجارية.
            نوع المعدة أو النظام: "$equipment"
            الأعراض أو المشكلة الظاهرة: "$symptom"
            
            قدم تقرير تشخيص فني احترافي ومنظم باللغة العربية يتضمن:
            1. 🔍 **التحليل المبدئي والأسباب المحتملة** (أبرز 3 أسباب مرتبة حسب الأرجح).
            2. ⚠️ **إجراءات السلامة الحرجة (LOTO والوقاية)** قبل بدء الفحص.
            3. 🛠️ **خطوات الفحص العملي بأدوات القياس** (الأفوميتر، بنسة الأمبير، ميجر العزل، أوسيلوسكوب إن وجد).
            4. 🔧 **الحل الجذري الموصى به للإصلاح والصيانة الوقائية**.
            
            اكتب التقرير بأسلوب هندسي دقيق، احترافي ومباشر.
        """.trimIndent()

        return runWithFallback { model, _ ->
            val response = model.generateContent(prompt)
            response.text.orEmpty().trim()
        }
    }

    suspend fun generateEnergyAudit(kw: Double, pf1: Double, pf2: Double, kvarNeeded: Double): String {
        val prompt = """
            أنت مستشار وخبير استشاري لكفاءة الطاقة وتحسين معامل القدرة (Power Factor) في المنشآت الصناعية والتجارية.
            البيانات المدخلة:
            - القدرة الفعالة: $kw kW
            - معامل القدرة الحالي (PF1): $pf1
            - معامل القدرة المستهدف (PF2): $pf2
            - سعة بنك المكثفات المحسوبة: $kvarNeeded kVAR
            
            قدم تقرير تدقيق طاقة احترافي وهندسي باللغة العربية يتضمن:
            1. 📊 **تحليل كفاءة الشبكة الحالية** وتأثير انخفاض معامل القدرة على هبوط الجهد وسعة المحولات.
            2. ⚡ **توصيات تركيب بنك المكثفات (Capacitor Bank)** وتوزيع الخطوات (Steps).
            3. 💰 **الفوائد الاقتصادية وتقليل الفاقد** وتجنب غرامات شركات الكهرباء.
            4. 🛡️ **إجراءات الحماية ضد الرنين (Harmonic Resonance)** وتركيب الفلاتر (Detuned Reactors).
            
            اكتب التقرير بأسلوب هندسي دقيق ومنظم باستخدام الرموز التعبيرية المناسبة.
        """.trimIndent()

        return runWithFallback { model, _ ->
            val response = model.generateContent(prompt)
            response.text.orEmpty().trim()
        }
    }
}
