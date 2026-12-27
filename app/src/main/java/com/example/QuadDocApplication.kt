package com.example

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class QuadDocApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            PDFBoxResourceLoader.init(applicationContext)
        }
    }
}
