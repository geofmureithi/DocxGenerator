package com.example.docxgenerator.repositories

interface TextSuggestionRepository {

    suspend fun getTextSuggestions(prompt: String): Result<List<String>>
}