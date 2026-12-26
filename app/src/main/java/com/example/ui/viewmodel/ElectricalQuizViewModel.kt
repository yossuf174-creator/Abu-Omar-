package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.QuizAnswerRecord
import com.example.data.model.QuizDifficulty
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizTopic
import com.example.data.repository.ElectricalQuizRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ElectricalQuizVM"

sealed interface QuizPhase {
    data object Setup : QuizPhase
    data object Loading : QuizPhase
    data object Active : QuizPhase
    data object Summary : QuizPhase
    data class Error(val message: String) : QuizPhase
}

data class ElectricalQuizUiState(
    val phase: QuizPhase = QuizPhase.Setup,
    val selectedTopic: QuizTopic = QuizTopic.MIXED,
    val selectedDifficulty: QuizDifficulty = QuizDifficulty.TECHNICIAN,
    val questionCount: Int = 5,
    val quizTitle: String = "",
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswerLocked: Boolean = false,
    val answers: List<QuizAnswerRecord> = emptyList(),
    val score: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val sessionBestPercent: Int? = null,
    val activeModelLabel: String = "Gemini 4"
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)
}

class ElectricalQuizViewModel(
    private val repository: ElectricalQuizRepository = ElectricalQuizRepository()
) : ViewModel() {

    private var generationJob: Job? = null

    private val _uiState = MutableStateFlow(ElectricalQuizUiState())
    val uiState: StateFlow<ElectricalQuizUiState> = _uiState.asStateFlow()

    fun selectTopic(topic: QuizTopic) {
        _uiState.update { it.copy(selectedTopic = topic) }
    }

    fun selectDifficulty(difficulty: QuizDifficulty) {
        _uiState.update { it.copy(selectedDifficulty = difficulty) }
    }

    fun selectQuestionCount(count: Int) {
        _uiState.update { it.copy(questionCount = count.coerceIn(3, 10)) }
    }

    fun backToSetup() {
        generationJob?.cancel()
        generationJob = null
        _uiState.update {
            it.copy(
                phase = QuizPhase.Setup,
                selectedOptionIndex = null,
                isAnswerLocked = false
            )
        }
    }

    fun startQuiz() {
        val state = _uiState.value
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = QuizPhase.Loading,
                    questions = emptyList(),
                    answers = emptyList(),
                    currentIndex = 0,
                    selectedOptionIndex = null,
                    isAnswerLocked = false,
                    score = 0,
                    currentStreak = 0,
                    bestStreak = 0
                )
            }

            try {
                val payload = repository.generateQuiz(
                    topic = state.selectedTopic,
                    difficulty = state.selectedDifficulty,
                    questionCount = state.questionCount
                )
                _uiState.update {
                    it.copy(
                        phase = QuizPhase.Active,
                        quizTitle = payload.quizTitle,
                        questions = payload.questions,
                        activeModelLabel = payload.modelLabel,
                        currentIndex = 0,
                        selectedOptionIndex = null,
                        isAnswerLocked = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _uiState.update {
                    it.copy(
                        phase = QuizPhase.Error(
                            "استغرق توليد الاختبار وقتاً أطول من المعتاد. تحقق من اتصال الإنترنت وحاول مرة أخرى."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                val friendlyMsg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "تعذر توليد الاختبار عبر الذكاء الاصطناعي. يرجى المحاولة مجدداً."
                _uiState.update { it.copy(phase = QuizPhase.Error(friendlyMsg)) }
            }
        }
    }

    fun selectAnswer(optionIndex: Int) {
        val state = _uiState.value
        if (state.phase != QuizPhase.Active || state.isAnswerLocked) return
        val question = state.currentQuestion ?: return
        if (optionIndex !in question.options.indices) return

        val isCorrect = optionIndex == question.correctIndex
        val newScore = if (isCorrect) state.score + 1 else state.score
        val newStreak = if (isCorrect) state.currentStreak + 1 else 0
        val newBestStreak = maxOf(state.bestStreak, newStreak)

        _uiState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                isAnswerLocked = true,
                score = newScore,
                currentStreak = newStreak,
                bestStreak = newBestStreak,
                answers = it.answers + QuizAnswerRecord(
                    question = question,
                    selectedIndex = optionIndex,
                    isCorrect = isCorrect
                )
            )
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.phase != QuizPhase.Active || !state.isAnswerLocked) return

        val nextIdx = state.currentIndex + 1
        if (nextIdx >= state.questions.size) {
            val pct = if (state.questions.isNotEmpty()) {
                (state.score * 100) / state.questions.size
            } else 0
            val updatedBest = maxOf(state.sessionBestPercent ?: 0, pct)
            _uiState.update {
                it.copy(
                    phase = QuizPhase.Summary,
                    sessionBestPercent = updatedBest
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    currentIndex = nextIdx,
                    selectedOptionIndex = null,
                    isAnswerLocked = false
                )
            }
        }
    }
}
