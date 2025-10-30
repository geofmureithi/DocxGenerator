package com.example.docxgenerator.di

import com.example.docxgenerator.repositories.TextSuggestionRepository
import com.example.docxgenerator.repositories.TextSuggestionRepositoryImpl
import com.example.docxgenerator.utils.KtorClientFactory
import com.example.docxgenerator.viewmodels.TextSuggestionViewModel
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    single { KtorClientFactory.create() }

    single { Dispatchers.IO }

    single<TextSuggestionRepository> {
        TextSuggestionRepositoryImpl(
            httpClient = get(),
            ioDispatcher = get()
        )
    }

    viewModel {
        TextSuggestionViewModel(get())
    }
}
