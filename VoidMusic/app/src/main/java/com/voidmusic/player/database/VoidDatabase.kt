package com.voidmusic.player.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        FavoriteEntity::class,
        PlayHistoryEntity::class,
        EqualizerConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VoidDatabase : RoomDatabase() {
    abstract fun voidDao(): VoidDao

    companion object {
        @Volatile
        private var INSTANCE: VoidDatabase? = null

        fun getInstance(context: Context): VoidDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoidDatabase::class.java,
                    "void_music_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
