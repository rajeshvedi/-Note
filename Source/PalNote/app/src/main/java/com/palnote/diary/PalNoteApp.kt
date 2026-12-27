package com.palnote.diary

import android.app.Application
import com.palnote.diary.ai.deleteOldCleanCopies
import com.palnote.diary.backup.BackupStatus
import com.palnote.diary.backup.DiaryBackup
import com.palnote.diary.backup.GoogleAccess
import com.palnote.diary.data.DiaryDatabase
import com.palnote.diary.data.PageStore
import com.palnote.diary.data.photoKeys
import com.palnote.diary.lock.DiaryLock
import com.palnote.diary.media.PhotoStore
import com.palnote.diary.media.deleteOldCameraPhoto
import com.palnote.diary.settings.readPreferences
import com.palnote.diary.settings.startAppearance
import com.palnote.diary.settings.usePreferences
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PalNoteApp : Application() {

    val pages by lazy {
        val photos = PhotoStore(File(filesDir, "photos"), File(cacheDir, "previews"), photoKeys(this)::key)
        PageStore(database, photos)
    }

    private val database by lazy { DiaryDatabase.open(this) }

    val backup by lazy { DiaryBackup(pages, database, { readPreferences(this) }, { usePreferences(this, it) }, BackupStatus(this), GoogleAccess(this)) }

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
