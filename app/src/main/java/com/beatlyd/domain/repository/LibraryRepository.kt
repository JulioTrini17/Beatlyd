package com.beatlyd.domain.repository

import com.beatlyd.domain.model.Song
import kotlinx.coroutines.flow.Flow

interface LibraryRepository {
    fun observeSongs(): Flow<List<Song>>
    suspend fun recordPlay(songId: Long, playedAtEpochMs: Long)
    suspend fun songsNotPlayedSince(beforeEpochMs: Long, limit: Int): List<Song>
}
