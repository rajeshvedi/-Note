package com.palnote.diary

import android.app.Application
import com.palnote.diary.settings.startAppearance

class PalNoteApp : Application() {

    override fun onCreate() {
        super.onCreate()
        startAppearance(this)
    }
}
