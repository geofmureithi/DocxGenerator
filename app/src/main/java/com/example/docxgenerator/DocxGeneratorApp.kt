package com.example.docxgenerator

import android.app.Application
import com.example.docxgenerator.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext.startKoin

class DocxGeneratorApp: Application() {

    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidLogger()
            androidContext(this@DocxGeneratorApp)
            modules(appModule)
        }
    }
}