package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SavedCalculation
import com.example.data.model.SavedCalculationInput
import com.example.data.repository.SavedCalculationsRepository
import com.example.data.util.FirestoreErrorHandler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SavedCalcsUiState {
    data object Loading : SavedCalcsUiState
    data class Success(val items: List<SavedCalculation>) : SavedCalcsUiState
    data class Error(val message: String) : SavedCalcsUiState
}

/**
 * ViewModel scoped per authenticated user UID managing private saved calculations.
 */
class SavedCalculationsViewModel(
    private val userId: String,
    private val repository: SavedCalculationsRepository
) : ViewModel() {

    val uiState: StateFlow<SavedCalcsUiState> = repository
        .observeCalculations(userId)
        .map<List<SavedCalculation>, SavedCalcsUiState> { SavedCalcsUiState.Success(it) }
        .catch { error ->
            val firestoreErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (error is CancellationException && firestoreErr == null) {
                throw error
            }
            emit(
                SavedCalcsUiState.Error(
                    FirestoreErrorHandler.toArabicErrorMessage(
                        firestoreErr ?: error,
                        "تعذر تحميل قائمة المفضلة"
                    )
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SavedCalcsUiState.Loading
        )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun saveCalculation(input: SavedCalculationInput, onComplete: (Boolean) -> Unit = {}) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveCalculation(input)
            _isSaving.value = false
            result.onSuccess {
                _actionMessage.value = "تم الحفظ في المفضلة بنجاح"
                onComplete(true)
            }.onFailure { error ->
                _actionMessage.value = FirestoreErrorHandler.toArabicErrorMessage(
                    error,
                    "تعذر حفظ الحساب في المفضلة"
                )
                onComplete(false)
            }
        }
    }

    fun updateTitleAndNote(
        calcId: String,
        title: String,
        note: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateTitleAndNote(calcId, title, note)
            result.onSuccess {
                _actionMessage.value = "تم تحديث الملاحظة بنجاح"
                onComplete(true)
            }.onFailure { error ->
                _actionMessage.value = FirestoreErrorHandler.toArabicErrorMessage(
                    error,
                    "تعذر تحديث العنصر"
                )
                onComplete(false)
            }
        }
    }

    fun deleteCalculation(calcId: String) {
        viewModelScope.launch {
            val result = repository.deleteCalculation(calcId)
            result.onSuccess {
                _actionMessage.value = "تم حذف الحساب من المفضلة"
            }.onFailure { error ->
                _actionMessage.value = FirestoreErrorHandler.toArabicErrorMessage(
                    error,
                    "تعذر حذف الحساب"
                )
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
