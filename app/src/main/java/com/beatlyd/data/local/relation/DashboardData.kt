package com.beatlyd.data.local.relation

import com.beatlyd.data.local.entity.SongEntity

data class ListeningStats(
    val totalSongs: Int,
    val totalPlays: Long,
    val listenedMillis: Long,
)

data class DailyListeningPoint(val dateEpochMs: Long, val listenedMillis: Long)
data class ListeningRank(val label: String, val plays: Long, val artworkUri: String? = null, val albumId: Long? = null)
data class ListeningInsights(
    val lastSevenDays: List<DailyListeningPoint> = emptyList(),
    val morningMillis: Long = 0L,
    val afternoonMillis: Long = 0L,
    val nightMillis: Long = 0L,
    val streakDays: Int = 0,
    val sessions: Int = 0,
    val dailyHistory: List<DailyListeningPoint> = emptyList(),
    val hourlyHeatmap: List<Long> = emptyList(),
)

data class ListeningHistory(
    val recentlyPlayed: List<SongEntity>,
    val mostPlayed: List<SongEntity>,
    val rediscover: List<SongEntity>,
    val stats: ListeningStats,
)
