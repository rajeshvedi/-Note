package com.palnote.diary

import android.app.Application
import com.palnote.diary.ai.deleteOldCleanCopies
import com.palnote.diary.data.DiaryDatabase
import com.palnote.diary.data.PageStore
import com.palnote.diary.data.photoKeys
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.media.PhotoStore
import com.palnote.diary.media.deleteOldCameraPhoto
import com.palnote.diary.settings.startAppearance
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PalNoteApp : Application() {

    val pages by lazy {
        val photos = PhotoStore(File(filesDir, "photos"), File(cacheDir, "previews"), photoKeys(this)::key)
        PageStore(DiaryDatabase.open(this), photos)
    }

    val lock by lazy { DiaryLock(this) }

    override fun onCreate() {
        super.onCreate()
        startAppearance(this)
        CoroutineScope(Dispatchers.IO).launch {
            deleteOldCameraPhoto(this@PalNoteApp)
            deleteOldCleanCopies(this@PalNoteApp)
            pages.cleanUp()
        }
    }
}
