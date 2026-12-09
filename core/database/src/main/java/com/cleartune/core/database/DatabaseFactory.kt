package com.cleartune.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseFactory {
    fun create(context: Context, accountKey: String): ClearTuneDatabase {
        require(accountKey.matches(Regex("[0-9a-f]{64}")))
        return Room.databaseBuilder(
            context.applicationContext,
            ClearTuneDatabase::class.java,
            "cleartune_account_$accountKey.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
            .enableMultiInstanceInvalidation()
            .build()
    }

    internal val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE folder_libraries (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL)")
            db.execSQL("CREATE TABLE folder_paths (songId TEXT NOT NULL PRIMARY KEY, libraryId TEXT NOT NULL, path TEXT NOT NULL)")
            db.execSQL("CREATE INDEX index_folder_paths_libraryId ON folder_paths(libraryId)")
        }
    }

    internal val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE playlist_songs_new (playlistId TEXT NOT NULL, songId TEXT NOT NULL, position INTEGER NOT NULL, addedAt INTEGER, allowLocalTime INTEGER NOT NULL, PRIMARY KEY(playlistId, position))")
            db.execSQL("INSERT INTO playlist_songs_new SELECT playlistId, songId, position, NULL, 1 FROM playlist_songs")
            db.execSQL("DROP TABLE playlist_songs")
            db.execSQL("ALTER TABLE playlist_songs_new RENAME TO playlist_songs")
            db.execSQL("CREATE INDEX index_playlist_songs_playlistId ON playlist_songs(playlistId)")
            db.execSQL("CREATE INDEX index_playlist_songs_position ON playlist_songs(position)")
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS playlist_additions (playlistId TEXT NOT NULL, songId TEXT NOT NULL, addedAt INTEGER NOT NULL, PRIMARY KEY(playlistId, songId))")
        }
    }

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE songs ADD COLUMN replayGainTrackDb REAL")
            db.execSQL("ALTER TABLE songs ADD COLUMN replayGainAlbumDb REAL")
            db.execSQL("ALTER TABLE songs ADD COLUMN replayGainTrackPeak REAL")
            db.execSQL("ALTER TABLE songs ADD COLUMN replayGainAlbumPeak REAL")
            db.execSQL("ALTER TABLE songs ADD COLUMN replayGainBaseDb REAL")
            db.execSQL("ALTER TABLE songs ADD COLUMN replayGainFallbackDb REAL")
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS search_documents USING FTS4(
                    entityType TEXT NOT NULL,
                    entityId TEXT NOT NULL,
                    title TEXT NOT NULL,
                    subtitle TEXT NOT NULL,
                    keywords TEXT NOT NULL,
                    pinyin TEXT NOT NULL,
                    initials TEXT NOT NULL,
                    tokenize=unicode61
                )
                """.trimIndent(),
            )
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS lyrics_cache (
                    serverUrl TEXT NOT NULL,
                    username TEXT NOT NULL,
                    songId TEXT NOT NULL,
                    synced INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL,
                    PRIMARY KEY(serverUrl, username, songId)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_lyrics_cache_updatedAt ON lyrics_cache(updatedAt)",
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS lyric_lines (
                    serverUrl TEXT NOT NULL,
                    username TEXT NOT NULL,
                    songId TEXT NOT NULL,
                    position INTEGER NOT NULL,
                    startMs INTEGER,
                    text TEXT NOT NULL,
                    PRIMARY KEY(serverUrl, username, songId, position)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS index_lyric_lines_serverUrl_username_songId
                ON lyric_lines(serverUrl, username, songId)
                """.trimIndent(),
            )
        }
    }
}
