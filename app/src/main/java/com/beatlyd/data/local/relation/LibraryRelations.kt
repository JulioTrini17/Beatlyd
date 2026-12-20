package com.beatlyd.data.local.relation

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.beatlyd.data.local.entity.AlbumArtistCrossRef
import com.beatlyd.data.local.entity.AlbumEntity
import com.beatlyd.data.local.entity.ArtistEntity
import com.beatlyd.data.local.entity.PlaylistEntity
import com.beatlyd.data.local.entity.PlaylistSongCrossRef
import com.beatlyd.data.local.entity.SongArtistCrossRef
import com.beatlyd.data.local.entity.SongEntity

data class SongWithArtists(
    @Embedded val song: SongEntity,
    @Relation(parentColumn = "id", entityColumn = "id", associateBy = Junction(SongArtistCrossRef::class, parentColumn = "songId", entityColumn = "artistId"))
    val artists: List<ArtistEntity>,
)

data class AlbumWithArtists(
    @Embedded val album: AlbumEntity,
    @Relation(parentColumn = "id", entityColumn = "id", associateBy = Junction(AlbumArtistCrossRef::class, parentColumn = "albumId", entityColumn = "artistId"))
    val artists: List<ArtistEntity>,
)

data class PlaylistWithSongs(
    @Embedded val playlist: PlaylistEntity,
    @Relation(parentColumn = "id", entityColumn = "id", associateBy = Junction(PlaylistSongCrossRef::class, parentColumn = "playlistId", entityColumn = "songId"))
    val songs: List<SongEntity>,
)
