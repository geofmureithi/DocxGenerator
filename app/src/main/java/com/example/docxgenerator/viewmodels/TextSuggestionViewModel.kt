package com.example.docxgenerator.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.docxgenerator.repositories.TextSuggestionRepository
import com.example.docxgenerator.screens.SuggestionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TextSuggestionViewModel(
    private val repository: TextSuggestionRepository
) : ViewModel() {
    private val _userText = MutableStateFlow("")
    val userText: StateFlow<String> = _userText.asStateFlow()
    private val _documentName = MutableStateFlow("")
    val documentName: StateFlow<String> = _documentName.asStateFlow()
    private val _suggestionState = MutableStateFlow<SuggestionState>(SuggestionState.Idle)
    val suggestionState: StateFlow<SuggestionState> = _suggestionState.asStateFlow()
    private val _isAiEnabled = MutableStateFlow(true)
    val isAiEnabled: StateFlow<Boolean> = _isAiEnabled.asStateFlow()
    private var debounceJob: Job? = null
    private val minCharactersForSuggestion = 35
    private val debounceDelayMillis = 1500L
    private var oldText = ""

    fun onDocumentNameChanged(name: String){
        _documentName.value = name
    }

    fun onTextChanged(newText: String) {
        if (newText == oldText) return
        oldText = newText
        _userText.value = newText
        // Cancel previous debounce job and reset suggestion state
        debounceJob?.cancel()
        // If there's a suggestion or loading, reset to Idle immediately
        if (_suggestionState.value is SuggestionState.Success || _suggestionState.value is SuggestionState.Loading) {
            _suggestionState.value = SuggestionState.Idle
        }
        if (!_isAiEnabled.value || newText.length < minCharactersForSuggestion) {
            _suggestionState.value = SuggestionState.Idle
            return
        }
        debounceJob = viewModelScope.launch {
            delay(debounceDelayMillis)
            _suggestionState.value = SuggestionState.Loading
            fetchSuggestion(newText)
        }
    }

    private suspend fun fetchSuggestion(text: String) {
        val result = repository.getTextSuggestions(text)
        _suggestionState.value = result.fold(
            onSuccess = { suggestion -> SuggestionState.Success(suggestion.first()) },
            onFailure = { error ->
                error.printStackTrace()
                SuggestionState.Error(error.message ?: "Unknown error occurred")
            }
        )
    }

    fun applySuggestion(suggestionText: String) {
        _userText.value = suggestionText
        oldText = suggestionText
        _suggestionState.value = SuggestionState.Idle
    }

    fun clearError() {
        if (_suggestionState.value is SuggestionState.Error) {
            _suggestionState.value = SuggestionState.Idle
        }
    }

    fun toggleAi(enabled: Boolean) {
        _isAiEnabled.value = enabled
        if (!enabled) {
            _suggestionState.value = SuggestionState.Idle
            debounceJob?.cancel()
        } else if (_userText.value.length >= minCharactersForSuggestion) {
            // Trigger a fetch when enabling if text is sufficient
            onTextChanged(_userText.value)
        }
    }
}