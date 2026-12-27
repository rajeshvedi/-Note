package com.palnote.diary.data

import android.content.Context
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import net.zetetic.database.sqlcipher.driver.SQLCipherDriver

@Database(
    entities = [
        Page::class, Note::class, Category::class, Tag::class, PageTag::class, MediaFile::class, PagePhoto::class,
        AiAnswer::class, OwnerProfile::class, Device::class, PageSearch::class,
    ],
    version = 1,
)
abstract class DiaryDatabase : RoomDatabase() {

    abstract fun pages(): PageDao

    companion object {
        fun open(context: Context, name: String = "diary.db", keys: DiaryKeys = DiaryKeys(context)): DiaryDatabase {
            System.loadLibrary("sqlcipher")
            return Room.databaseBuilder(context, DiaryDatabase::class.java, name)
                .setDriver(SQLCipherDriver(keys.databaseKey(), null, null))
                .build()
        }
    }
}

@Dao
interface PageDao {

    @Insert
    suspend fun insert(page: Page)

    @Insert
    suspend fun insert(words: PageSearch)

    @Query("SELECT * FROM pages WHERE id = :id")
    suspend fun find(id: String): Page?

    @Query("SELECT pageId FROM page_search WHERE page_search MATCH :query")
    suspend fun search(query: String): List<String>
}
