package com.beatlyd.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.beatlyd.data.local.dao.AlbumDao
import com.beatlyd.data.local.dao.ArtistDao
import com.beatlyd.data.local.dao.PlaylistDao
import com.beatlyd.data.local.dao.SongDao
import com.beatlyd.data.local.entity.AlbumArtistCrossRef
import com.beatlyd.data.local.entity.AlbumEntity
import com.beatlyd.data.local.entity.ArtistEntity
import com.beatlyd.data.local.entity.PlaylistEntity
import com.beatlyd.data.local.entity.PlaylistSongCrossRef
import com.beatlyd.data.local.entity.SongArtistCrossRef
import com.beatlyd.data.local.entity.SongEntity
import com.beatlyd.data.local.entity.ListeningSessionEntity
import com.beatlyd.data.local.dao.ListeningSessionDao

@Database(
    entities = [ArtistEntity::class, AlbumEntity::class, SongEntity::class, PlaylistEntity::class, ListeningSessionEntity::class,
        SongArtistCrossRef::class, AlbumArtistCrossRef::class, PlaylistSongCrossRef::class],
    version = 17,
    exportSchema = true,
)
abstract class BeatlydDatabase : RoomDatabase() {
    abstract fun artistDao(): ArtistDao
    abstract fun albumDao(): AlbumDao
    abstract fun songDao(): SongDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun listeningSessionDao(): ListeningSessionDao

    companion object {
        @Volatile private var INSTANCE: BeatlydDatabase? = null
        fun create(context: Context): BeatlydDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, BeatlydDatabase::class.java, "beatlyd.db")
                .addMigrations(MIGRATION_1_2)
                .addMigrations(MIGRATION_2_3)
                .addMigrations(MIGRATION_3_4)
                .addMigrations(MIGRATION_4_5)
                .addMigrations(MIGRATION_5_6)
                .addMigrations(MIGRATION_6_7)
                .addMigrations(MIGRATION_7_8)
                .addMigrations(MIGRATION_8_9)
                .addMigrations(MIGRATION_9_10)
                .addMigrations(MIGRATION_10_11)
                .addMigrations(MIGRATION_11_12)
                .addMigrations(MIGRATION_12_13)
                .addMigrations(MIGRATION_13_14)
                .addMigrations(MIGRATION_14_15)
                .addMigrations(MIGRATION_15_16)
                .addMigrations(MIGRATION_16_17)
                .build().also { INSTANCE = it }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN lastScannedEpochMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN albumTitle TEXT")
                db.execSQL("ALTER TABLE songs ADD COLUMN genreDisplay TEXT NOT NULL DEFAULT 'Sin género'")
                db.execSQL("ALTER TABLE songs ADD COLUMN sourcePathKey TEXT")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_songs_sourcePathKey ON songs(sourcePathKey)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN lyricsText TEXT")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE artists ADD COLUMN biography TEXT")
                db.execSQL("ALTER TABLE artists ADD COLUMN wikipediaUrl TEXT")
                db.execSQL("ALTER TABLE songs ADD COLUMN artworkOverrideUri TEXT")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE artists ADD COLUMN suggestedImageUri TEXT")
                db.execSQL("ALTER TABLE songs ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE playlists ADD COLUMN artworkUri TEXT")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS listening_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, songId INTEGER NOT NULL, startedAtEpochMs INTEGER NOT NULL, listenedMillis INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(songId) REFERENCES songs(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_listening_sessions_songId ON listening_sessions(songId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_listening_sessions_startedAtEpochMs ON listening_sessions(startedAtEpochMs)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN description TEXT")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE artists ADD COLUMN tagsDisplay TEXT")
                db.execSQL("ALTER TABLE artists ADD COLUMN similarArtistsDisplay TEXT")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN isMetadataEdited INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE songs ADD COLUMN isBlacklisted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_isPinned ON songs(isPinned)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_isBlacklisted ON songs(isBlacklisted)")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN albumArtistDisplay TEXT")
                db.execSQL("ALTER TABLE songs ADD COLUMN composer TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_albumTitle_albumArtistDisplay ON songs(albumTitle, albumArtistDisplay)")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN searchIndex TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_searchIndex ON songs(searchIndex)")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Match the NOCASE sorts and A–Z index queries used throughout library browsing.
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_title_nocase ON songs(title COLLATE NOCASE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_artist_nocase ON songs(artistDisplay COLLATE NOCASE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_album_nocase ON songs(albumTitle COLLATE NOCASE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_added ON songs(dateAddedEpochMs DESC)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_play_count ON songs(playCount DESC)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_last_played ON songs(lastPlayedEpochMs DESC)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_artists_name_nocase ON artists(name COLLATE NOCASE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_playlists_name_nocase ON playlists(name COLLATE NOCASE)")
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 14 originally added custom COLLATE/DESC indices that Room cannot model in
                // its schema. Replace them with declared Room indices so schema validation passes.
                listOf(
                    "index_songs_title_nocase", "index_songs_artist_nocase", "index_songs_album_nocase",
                    "index_songs_added", "index_songs_play_count", "index_songs_last_played",
                    "index_artists_name_nocase", "index_playlists_name_nocase",
                ).forEach { db.execSQL("DROP INDEX IF EXISTS `$it`") }
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_title_sort ON songs(title)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_artist_sort ON songs(artistDisplay)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_album_sort ON songs(albumTitle)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_added_sort ON songs(dateAddedEpochMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_play_count_sort ON songs(playCount)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_songs_last_played_sort ON songs(lastPlayedEpochMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_artists_name_sort ON artists(name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_playlists_name_sort ON playlists(name)")
            }
        }

        /** Repairs legacy Spanish metadata that was persisted with ń/Ń by older builds. */
        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE songs SET title=replace(replace(title, 'ń', 'ñ'), 'Ń', 'Ñ'), artistDisplay=replace(replace(artistDisplay, 'ń', 'ñ'), 'Ń', 'Ñ'), albumTitle=replace(replace(albumTitle, 'ń', 'ñ'), 'Ń', 'Ñ'), albumArtistDisplay=replace(replace(albumArtistDisplay, 'ń', 'ñ'), 'Ń', 'Ñ'), composer=replace(replace(composer, 'ń', 'ñ'), 'Ń', 'Ñ'), genreDisplay=replace(replace(genreDisplay, 'ń', 'ñ'), 'Ń', 'Ñ'), lyricsText=replace(replace(lyricsText, 'ń', 'ñ'), 'Ń', 'Ñ'), searchIndex=replace(replace(searchIndex, 'ń', 'ñ'), 'Ń', 'Ñ')")
                db.execSQL("UPDATE albums SET title=replace(replace(title, 'ń', 'ñ'), 'Ń', 'Ñ'), artistDisplay=replace(replace(artistDisplay, 'ń', 'ñ'), 'Ń', 'Ñ'), description=replace(replace(description, 'ń', 'ñ'), 'Ń', 'Ñ')")
                db.execSQL("UPDATE artists SET name=replace(replace(name, 'ń', 'ñ'), 'Ń', 'Ñ'), biography=replace(replace(biography, 'ń', 'ñ'), 'Ń', 'Ñ'), tagsDisplay=replace(replace(tagsDisplay, 'ń', 'ñ'), 'Ń', 'Ñ'), similarArtistsDisplay=replace(replace(similarArtistsDisplay, 'ń', 'ñ'), 'Ń', 'Ñ')")
                db.execSQL("UPDATE OR IGNORE artists SET normalizedName=replace(replace(normalizedName, 'ń', 'ñ'), 'Ń', 'Ñ')")
                db.execSQL("UPDATE playlists SET name=replace(replace(name, 'ń', 'ñ'), 'Ń', 'Ñ')")
            }
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN releaseType TEXT")
            }
        }
    }
}
