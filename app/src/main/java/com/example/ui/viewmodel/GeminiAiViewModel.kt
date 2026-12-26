package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiChatMessage
import com.example.data.model.ChatSpecialtyMode
import com.example.data.model.MessageSender
import com.example.data.repository.GeminiAiRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "GeminiAiViewModel"

data class GeminiAiUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val selectedMode: ChatSpecialtyMode = ChatSpecialtyMode.CALCULATIONS,
    val isGenerating: Boolean = false,
    val streamingMessageId: String? = null,
    val activeModelLabel: String = "Gemini 4",
    val errorMessage: String? = null,
    val postGenerationLoading: Boolean = false,
    val bioGenerationLoading: Boolean = false
)

class GeminiAiViewModel(
    private val repository: GeminiAiRepository = GeminiAiRepository()
) : ViewModel() {

    private var activeGenerationJob: Job? = null

    private val _uiState = MutableStateFlow(
        GeminiAiUiState(
            messages = listOf(
                welcomeMessage()
            )
        )
    )
    val uiState: StateFlow<GeminiAiUiState> = _uiState.asStateFlow()

    private fun welcomeMessage(): AiChatMessage = AiChatMessage(
        id = "welcome_msg",
        sender = MessageSender.GEMINI,
        text = "مرحباً بك! أنا مساعد **Gemini** الفني لتطبيق أدوات الكهرباء.\n\nيمكنني مساعدتك في:\n• حسابات الدوائر الكهربائية (قانون أوم، القدرة، 1~ و3~، هبوط الجهد، مقاسات الكابلات).\n• قراءة ألوان المقاومات وتصحيح معامل القدرة.\n• تشخيص الأعطال، دوائر التحكم وPLC، وإجراءات السلامة.\n• تحليل صور المخططات ولوحات بيانات المحركات (Nameplate).\n\nاكتب سؤالك أو اختر أحد الاقتراحات السريعة أدناه!"
    )

    fun selectMode(mode: ChatSpecialtyMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _uiState.update { state ->
            val currentId = state.streamingMessageId
            state.copy(
                isGenerating = false,
                streamingMessageId = null,
                messages = state.messages.map { msg ->
                    if (msg.id == currentId) {
                        val updatedText = msg.text.ifBlank { "تم إيقاف الإجابة بناءً على طلبك." }
                        msg.copy(text = updatedText, isStreaming = false)
                    } else {
                        msg
                    }
                }
            )
        }
    }

    fun clearChat() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _uiState.update {
            it.copy(
                messages = listOf(welcomeMessage()),
                isGenerating = false,
                streamingMessageId = null,
                errorMessage = null
            )
        }
    }

    fun retryErrorMessage(errorMessageId: String) {
        val failedMsg = _uiState.value.messages.firstOrNull { it.id == errorMessageId } ?: return
        val promptToRetry = failedMsg.failedPrompt ?: return
        val modeToRetry = failedMsg.failedMode
        _uiState.update { state ->
            state.copy(
                messages = state.messages.filterNot { it.id == errorMessageId },
                errorMessage = null
            )
        }
        sendMessage(userText = promptToRetry, modeOverride = modeToRetry)
    }

    fun sendMessage(
        userText: String,
        attachedImage: Bitmap? = null,
        modeOverride: ChatSpecialtyMode? = null
    ) {
        val trimmed = userText.trim()
        if ((trimmed.isBlank() && attachedImage == null) || _uiState.value.isGenerating) return

        val effectivePrompt = trimmed.ifBlank {
            "حلّل هذه الصورة الكهربائية واشرح مكوناتها وقيمها وأي ملاحظات فنية أو حسابات مهمة."
        }
        val activeMode = modeOverride ?: _uiState.value.selectedMode

        val userMessage = AiChatMessage(
            id = UUID.randomUUID().toString(),
            sender = MessageSender.USER,
            text = effectivePrompt,
            attachedImage = attachedImage
        )

        val streamingId = UUID.randomUUID().toString()
        val initialGeminiMessage = AiChatMessage(
            id = streamingId,
            sender = MessageSender.GEMINI,
            text = "",
            isStreaming = true
        )

        val currentHistory = _uiState.value.messages

        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMessage + initialGeminiMessage,
                isGenerating = true,
                streamingMessageId = streamingId,
                errorMessage = null
            )
        }

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            var lastReceivedText = ""
            try {
                repository.sendChatMessageStream(
                    history = currentHistory,
                    userMessage = effectivePrompt,
                    mode = activeMode,
                    attachedImage = attachedImage
                ).collect { update ->
                    lastReceivedText = update.fullText
                    _uiState.update { state ->
                        state.copy(
                            activeModelLabel = update.modelLabel,
                            messages = state.messages.map { msg ->
                                if (msg.id == streamingId) {
                                    msg.copy(
                                        text = update.fullText,
                                        modelLabel = update.modelLabel,
                                        isStreaming = true,
                                        isError = false
                                    )
                                } else msg
                            }
                        )
                    }
                }

                _uiState.update { state ->
                    state.copy(
                        isGenerating = false,
                        streamingMessageId = null,
                        messages = state.messages.map { msg ->
                            if (msg.id == streamingId) {
                                msg.copy(isStreaming = false)
                            } else msg
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat generation timed out", e)
                val msgText = "استغرقت الاستجابة وقتاً أطول من المتوقع. يرجى التحقق من الاتصال وإعادة المحاولة."
                markStreamingMessageError(streamingId, lastReceivedText, msgText, effectivePrompt, activeMode)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "General chat execution failure", e)
                val msgText = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "حدث خطأ أثناء التواصل مع خدمة Gemini."
                markStreamingMessageError(streamingId, lastReceivedText, msgText, effectivePrompt, activeMode)
            } finally {
                activeGenerationJob = null
            }
        }
    }

    private fun markStreamingMessageError(
        streamingId: String,
        partialText: String,
        errorText: String,
        failedPrompt: String,
        failedMode: ChatSpecialtyMode
    ) {
        _uiState.update { state ->
            state.copy(
                isGenerating = false,
                streamingMessageId = null,
                errorMessage = errorText,
                messages = state.messages.map { msg ->
                    if (msg.id == streamingId) {
                        if (partialText.isNotBlank()) {
                            msg.copy(isStreaming = false, isError = false)
                        } else {
                            msg.copy(
                                text = "تعذّر إكمال الإجابة: $errorText",
                                isStreaming = false,
                                isError = true,
                                failedPrompt = failedPrompt,
                                failedMode = failedMode
                            )
                        }
                    } else msg
                }
            )
        }
    }

    fun generatePostDraft(
        topic: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (topic.isBlank()) {
            onError("يرجى كتابة فكرة أو موضوع المنشور أولاً")
            return
        }

        _uiState.update { it.copy(postGenerationLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val draft = repository.generatePostDraft(topic)
                _uiState.update { it.copy(postGenerationLoading = false) }
                if (draft.isNotBlank()) {
                    onSuccess(draft)
                } else {
                    onError("لم يتمكن النموذج من إنشاء مسودة مناسبة.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Post generation failed", e)
                _uiState.update { it.copy(postGenerationLoading = false) }
                onError(e.localizedMessage ?: "تعذر إنشاء المنشور بالذكاء الاصطناعي.")
            }
        }
    }

    fun generateBioSuggestion(
        roleOrSpecialty: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        _uiState.update { it.copy(bioGenerationLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val bio = repository.generateBioSuggestion(roleOrSpecialty)
                _uiState.update { it.copy(bioGenerationLoading = false) }
                if (bio.isNotBlank()) {
                    onSuccess(bio)
                } else {
                    onError("لم يتمكن النموذج من توليد نبذة.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Bio suggestion failed", e)
                _uiState.update { it.copy(bioGenerationLoading = false) }
                onError(e.localizedMessage ?: "تعذر توليد النبذة بالذكاء الاصطناعي.")
            }
        }
    }
}
