package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AnnotationEntity
import com.example.data.model.BookEntity
import com.example.data.model.CustomDictEntryEntity
import com.example.data.model.FolderEntity
import com.example.data.model.OpdsCatalogEntity
import com.example.data.model.ReadingSessionEntity

@Database(
    entities = [
        BookEntity::class,
        FolderEntity::class,
        AnnotationEntity::class,
        CustomDictEntryEntity::class,
        ReadingSessionEntity::class,
        OpdsCatalogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AureaDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun folderDao(): FolderDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun customDictionaryDao(): CustomDictionaryDao
    abstract fun readingSessionDao(): ReadingSessionDao
    abstract fun opdsCatalogDao(): OpdsCatalogDao

    companion object {
        @Volatile
        private var INSTANCE: AureaDatabase? = null

        fun getInstance(context: Context): AureaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AureaDatabase::class.java,
                    "aurea_library.db"
                ).fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
