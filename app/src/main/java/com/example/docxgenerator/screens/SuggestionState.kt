package com.example.docxgenerator.screens

sealed class SuggestionState {
    object Idle : SuggestionState()
    object Loading : SuggestionState()
    data class Success(val suggestion: String) : SuggestionState()
    data class Error(val message: String) : SuggestionState()
}