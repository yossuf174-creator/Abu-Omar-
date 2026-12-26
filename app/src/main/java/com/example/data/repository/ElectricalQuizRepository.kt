package com.example.data.repository

import android.util.Log
import com.example.data.model.GeneratedQuizPayload
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizTopic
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

private const val TAG = "ElectricalQuizRepo"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val PRIMARY_MODEL_LABEL = "Gemini 4"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val FALLBACK_MODEL_LABEL = "Gemini 3.5 Flash-Lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

private const val QUIZ_SYSTEM_PROMPT = """
أنت خبير ومدرّب معتمد في الهندسة الكهربائية والتركيبات الصناعية والمنزلية ومعايير IEC/NEC.
مهمتك إعداد اختبارات اختيار من متعدد دقيقة وعلمية باللغة العربية الفصيحة الواضحة للفنيين والطلاب والمهندسين.
قواعد صارمة:
1. كل سؤال يجب أن يحتوي على إجابة واحدة فقط صحيحة علمياً بنسبة 100%، و3 مشتتات منطقية ومعقولة.
2. لا تضع أحرف الترقيم (أ/ب/ج/د أو A/B/C/D) في بداية نص الخيارات داخل المصفوفة.
3. نوّع موقع الإجابة الصحيحة (correctIndex بين 0 و 3) بشكل متوازن بين الأسئلة.
4. عند استخدام قوانين رياضية في formulaHint اكتبها بأحرف لاتينية واضحة (مثال: I = P / (V × PF)).
5. في explanation قدّم شرحاً موجزاً ومفيداً يوضح سبب صحة الإجابة وخطوة الحساب إن وُجدت.
6. التزم بتعليمات السلامة القياسية (LOTO، التأريض، وفصل المصدر) في safetyNote عند الحاجة.
"""

/**
 * Generates structured electrical engineering quizzes directly from Firebase AI Logic (Gemini).
 * Uses strict Schema.obj JSON output, streaming accumulation, and split-timeout failover.
 */
class ElectricalQuizRepository {

    private val quizQuestionSchema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string(description = "Arabic electrical engineering question text"),
            "options" to Schema.array(
                items = Schema.string(),
                description = "Exactly 4 distinct Arabic answer choices without letter prefixes"
            ),
            "correctIndex" to Schema.integer(description = "Zero-based index of the single correct choice (0..3)"),
            "explanation" to Schema.string(description = "Concise Arabic explanation of why the answer is correct"),
            "formulaHint" to Schema.string(description = "Optional Latin formula used in the question, e.g. P = V * I", nullable = true),
            "safetyNote" to Schema.string(description = "Optional concise Arabic safety tip related to the question", nullable = true)
        ),
        optionalProperties = listOf("formulaHint", "safetyNote")
    )

    private val quizResponseSchema = Schema.obj(
        properties = mapOf(
            "quizTitle" to Schema.string(description = "Short catchy Arabic title for this quiz"),
            "questions" to Schema.array(
                items = quizQuestionSchema,
                description = "List of generated multiple-choice questions"
            )
        )
    )

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizResponseSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(QUIZ_SYSTEM_PROMPT) },
            generationConfig = buildGenerationConfig(level)
        )

    private val primaryModel by lazy {
        createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(TAG, "Primary quiz model timed out, failing over to $FALLBACK_MODEL_NAME", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary quiz model hit transient error, failing over to $FALLBACK_MODEL_NAME", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL_LABEL) }
    }

    suspend fun generateQuiz(
        topic: QuizTopic,
        difficulty: QuizDifficulty,
        questionCount: Int
    ): GeneratedQuizPayload {
        val safeCount = questionCount.coerceIn(3, 10)
        val prompt = """
            أنشئ اختباراً قصيراً مكوناً من $safeCount أسئلة اختيار من متعدد باللغة العربية في الهندسة الكهربائية.
            الموضوع: ${topic.promptTopic}
            المستوى: ${difficulty.promptHint}
            تأكد من دقة القوانين والأرقام والوحدات الكهربائية (V, A, Ω, W, kW, kVAR, mm²)، وأن كل سؤال فريد ومختلف عن غيره.
            أعد بالضبط $safeCount أسئلة ضمن JSON مطابق للمخطط المطلوب، مع 4 خيارات فقط لكل سؤال.
        """.trimIndent()

        var usedLabel = PRIMARY_MODEL_LABEL
        val rawJson = runWithFallback { model, label ->
            usedLabel = label
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                }
            }
            accumulated.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("لم يُرجع نموذج الذكاء الاصطناعي بيانات الاختبار. حاول مجدداً.")
        }

        return parseQuizJson(rawJson, topic, usedLabel)
    }

    private fun parseQuizJson(
        rawJson: String,
        topic: QuizTopic,
        modelLabel: String
    ): GeneratedQuizPayload {
        val root = JSONObject(rawJson.trim())
        val quizTitle = root.optString("quizTitle")
            .takeIf { it.isNotBlank() }
            ?: "اختبار ${topic.titleAr}"

        val questionsArray = root.optJSONArray("questions")
            ?: throw IllegalStateException("تعذر قراءة قائمة الأسئلة من رد الذكاء الاصطناعي.")

        val parsedQuestions = mutableListOf<QuizQuestion>()
        for (i in 0 until questionsArray.length()) {
            val obj = questionsArray.optJSONObject(i) ?: continue
            val questionText = obj.optString("question").trim()
            if (questionText.isBlank()) continue

            val optionsJson = obj.optJSONArray("options") ?: continue
            val options = mutableListOf<String>()
            for (j in 0 until optionsJson.length()) {
                val opt = optionsJson.optString(j).trim()
                if (opt.isNotBlank()) options.add(opt)
            }
            if (options.size < 2) continue

            val finalOptions = options.take(4)
            val safeCorrectIdx = obj.optInt("correctIndex", 0)
                .coerceIn(0, finalOptions.lastIndex)

            val explanation = obj.optString("explanation").trim()
                .ifBlank { "راجع القانون الكهربائي المرتبط بهذا السؤال لفهم خطوات الحل." }
            val formulaHint = if (obj.isNull("formulaHint")) "" else obj.optString("formulaHint").trim()
            val safetyNote = if (obj.isNull("safetyNote")) "" else obj.optString("safetyNote").trim()

            parsedQuestions.add(
                QuizQuestion(
                    id = "q_${i}_${questionText.hashCode()}",
                    question = questionText,
                    options = finalOptions,
                    correctIndex = safeCorrectIdx,
                    explanation = explanation,
                    formulaHint = formulaHint,
                    safetyNote = safetyNote
                )
            )
        }

        if (parsedQuestions.isEmpty()) {
            throw IllegalStateException("لم يتم العثور على أسئلة صالحة في رد النموذج. يرجى المحاولة مرة أخرى.")
        }

        return GeneratedQuizPayload(
            quizTitle = quizTitle,
            questions = parsedQuestions,
            modelLabel = modelLabel
        )
    }
}
