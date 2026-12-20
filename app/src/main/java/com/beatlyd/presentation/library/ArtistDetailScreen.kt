package com.beatlyd.presentation.library

import com.beatlyd.domain.model.Song

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size

/**
 * Artist detail screen aligned with beatlyd's global MaterialTheme colorScheme
 * (Light, Dark, System, Material You dynamic colors, and custom Settings accent)
 * and card relief preferences.
 */
@Composable
fun ArtistDetailScreen(
    uiState: ArtistDetailUiState,
    onBack: () -> Unit,
    onArtistMenuClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onToggleBioExpanded: () -> Unit,
    onRetryBio: () -> Unit,
    onAlbumClick: (ArtistAlbumItem) -> Unit,
    onAlbumMenuClick: (ArtistAlbumItem) -> Unit,
    onSongClick: (ArtistSongItem) -> Unit,
    onSongMenuClick: (ArtistSongItem) -> Unit,
    onAppearsInAlbumClick: (AppearsInAlbumItem) -> Unit,
    onAppearsInMenuClick: (AppearsInAlbumItem) -> Unit,
    modifier: Modifier = Modifier,
    onSingleClick: (ArtistAlbumItem) -> Unit = onAlbumClick,
    onSingleMenuClick: (ArtistAlbumItem) -> Unit = onAlbumMenuClick,
    onSelectSection: (ArtistDetailSection) -> Unit = {},
    onSelectGenreFilter: (String?) -> Unit = {},
    onChangeSongSort: (ArtistSongSortMode, Boolean) -> Unit = { _, _ -> },
    onChangeAlbumSort: (ArtistAlbumSortMode, Boolean) -> Unit = { _, _ -> },
    onAddTagClick: (() -> Unit)? = null,
    onSimilarArtistClick: ((String) -> Unit)? = null,
    onOpenBioSource: ((String) -> Unit)? = null,
    applyStatusBarPadding: Boolean = false,
) {
    var sortSection by remember { mutableStateOf<ArtistDetailSection?>(null) }
    sortSection?.let { section ->
        val songs = section == ArtistDetailSection.SONGS
        ArtistSectionSortSheet(
            labels = if (songs) ArtistSongSortMode.entries.map { it.label } else ArtistAlbumSortMode.entries.map { it.label },
            selected = if (songs) uiState.songSortMode.label else uiState.albumSortMode.label,
            ascending = if (songs) uiState.songSortAscending else uiState.albumSortAscending,
            onDismiss = { sortSection = null },
            onSelect = { label, ascending ->
                if (songs) ArtistSongSortMode.entries.firstOrNull { it.label == label }?.let { onChangeSongSort(it, ascending) }
                else ArtistAlbumSortMode.entries.firstOrNull { it.label == label }?.let { onChangeAlbumSort(it, ascending) }
                sortSection = null
            },
        )
    }
    val context = LocalContext.current
    val cardRelief = remember(context) {
        context.getSharedPreferences("beatlyd_user", Context.MODE_PRIVATE)
            .getBoolean("song_card_relief", true)
    }
    val configuration = LocalConfiguration.current
    val isLandscapeConfig = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (uiState.isLoading && uiState.artist == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
            ) {
                SecondaryTopBar(
                    title = "",
                    subtitle = null,
                    onBack = onBack,
                    onArtistMenuClick = onArtistMenuClick,
                )
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BeatlydLoadingIndicator()
                }
            }
            return@BoxWithConstraints
        }

        if (uiState.artist == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
            ) {
                SecondaryTopBar(
                    title = "",
                    subtitle = null,
                    onBack = onBack,
                    onArtistMenuClick = onArtistMenuClick,
                )
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No se encontró información del artista.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@BoxWithConstraints
        }

        val useTwoPaneLandscape = maxWidth >= 720.dp && (isLandscapeConfig || maxWidth >= 900.dp)

        AnimatedContent(
            targetState = uiState.selectedSection,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "artistDetailViewSwitcher",
        ) { section ->
            when (section) {
                ArtistDetailSection.OVERVIEW -> {
                    if (useTwoPaneLandscape) {
                        ArtistOverviewLandscape(
                            uiState = uiState,
                            cardRelief = cardRelief,
                            applyStatusBarPadding = applyStatusBarPadding,
                            onBack = onBack,
                            onArtistMenuClick = onArtistMenuClick,
                            onPlayAll = onPlayAll,
                            onShuffleAll = onShuffleAll,
                            onToggleBioExpanded = onToggleBioExpanded,
                            onRetryBio = onRetryBio,
                            onAlbumClick = onAlbumClick,
                            onAlbumMenuClick = onAlbumMenuClick,
                            onSingleClick = onSingleClick,
                            onSingleMenuClick = onSingleMenuClick,
                            onSongClick = onSongClick,
                            onSongMenuClick = onSongMenuClick,
                            onAppearsInAlbumClick = onAppearsInAlbumClick,
                            onAppearsInMenuClick = onAppearsInMenuClick,
                            onSelectSection = onSelectSection,
                            onAddTagClick = onAddTagClick,
                            onSimilarArtistClick = onSimilarArtistClick,
                            onOpenBioSource = onOpenBioSource,
                        )
                    } else {
                        ArtistOverviewPortrait(
                            uiState = uiState,
                            cardRelief = cardRelief,
                            applyStatusBarPadding = applyStatusBarPadding,
                            onBack = onBack,
                            onArtistMenuClick = onArtistMenuClick,
                            onPlayAll = onPlayAll,
                            onShuffleAll = onShuffleAll,
                            onToggleBioExpanded = onToggleBioExpanded,
                            onRetryBio = onRetryBio,
                            onAlbumClick = onAlbumClick,
                            onAlbumMenuClick = onAlbumMenuClick,
                            onSingleClick = onSingleClick,
                            onSingleMenuClick = onSingleMenuClick,
                            onSongClick = onSongClick,
                            onSongMenuClick = onSongMenuClick,
                            onAppearsInAlbumClick = onAppearsInAlbumClick,
                            onAppearsInMenuClick = onAppearsInMenuClick,
                            onSelectSection = onSelectSection,
                            onAddTagClick = onAddTagClick,
                            onSimilarArtistClick = onSimilarArtistClick,
                            onOpenBioSource = onOpenBioSource,
                        )
                    }
                }

                ArtistDetailSection.SONGS -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
                ) {
                    SecondaryTopBar(
                        title = "Canciones",
                        subtitle = uiState.artistName,
                        onBack = { onSelectSection(ArtistDetailSection.OVERVIEW) },
                        onArtistMenuClick = onArtistMenuClick,
                        onSort = { sortSection = ArtistDetailSection.SONGS },
                    )
                    ArtistSongsView(
                        songs = uiState.songs,
                        genres = uiState.genres,
                        selectedGenre = uiState.selectedGenreFilter,
                        cardRelief = cardRelief,
                        onSelectGenre = onSelectGenreFilter,
                        onSongClick = onSongClick,
                        onSongMenuClick = onSongMenuClick,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }

                ArtistDetailSection.ALBUMS -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
                ) {
                    SecondaryTopBar(
                        title = "Álbumes",
                        subtitle = uiState.artistName,
                        onBack = { onSelectSection(ArtistDetailSection.OVERVIEW) },
                        onArtistMenuClick = onArtistMenuClick,
                        onSort = { sortSection = ArtistDetailSection.ALBUMS },
                    )
                    ArtistAlbumsView(
                        albums = uiState.albums,
                        cardRelief = cardRelief,
                        onAlbumClick = onAlbumClick,
                        onAlbumMenuClick = onAlbumMenuClick,
                        columns = if (useTwoPaneLandscape) 4 else 2,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }

                ArtistDetailSection.SINGLES -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
                ) {
                    SecondaryTopBar(
                        title = "Sencillos",
                        subtitle = uiState.artistName,
                        onBack = { onSelectSection(ArtistDetailSection.OVERVIEW) },
                        onArtistMenuClick = onArtistMenuClick,
                        onSort = { sortSection = ArtistDetailSection.SINGLES },
                    )
                    ArtistSinglesView(
                        singles = uiState.singles,
                        cardRelief = cardRelief,
                        onSingleClick = onSingleClick,
                        onSingleMenuClick = onSingleMenuClick,
                        columns = if (useTwoPaneLandscape) 4 else 2,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }

                ArtistDetailSection.APPEARS_IN -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
                ) {
                    SecondaryTopBar(
                        title = "Aparece en",
                        subtitle = uiState.artistName,
                        onBack = { onSelectSection(ArtistDetailSection.OVERVIEW) },
                        onArtistMenuClick = onArtistMenuClick,
                        onSort = { sortSection = ArtistDetailSection.APPEARS_IN },
                    )
                    ArtistAppearsInView(
                        albums = uiState.appearsInAlbums,
                        cardRelief = cardRelief,
                        onAppearsInAlbumClick = onAppearsInAlbumClick,
                        onAppearsInMenuClick = onAppearsInMenuClick,
                        columns = if (useTwoPaneLandscape) 4 else 2,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistOverviewPortrait(
    uiState: ArtistDetailUiState,
    cardRelief: Boolean,
    applyStatusBarPadding: Boolean,
    onBack: () -> Unit,
    onArtistMenuClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onToggleBioExpanded: () -> Unit,
    onRetryBio: () -> Unit,
    onAlbumClick: (ArtistAlbumItem) -> Unit,
    onAlbumMenuClick: (ArtistAlbumItem) -> Unit,
    onSingleClick: (ArtistAlbumItem) -> Unit,
    onSingleMenuClick: (ArtistAlbumItem) -> Unit,
    onSongClick: (ArtistSongItem) -> Unit,
    onSongMenuClick: (ArtistSongItem) -> Unit,
    onAppearsInAlbumClick: (AppearsInAlbumItem) -> Unit,
    onAppearsInMenuClick: (AppearsInAlbumItem) -> Unit,
    onSelectSection: (ArtistDetailSection) -> Unit,
    onAddTagClick: (() -> Unit)?,
    onSimilarArtistClick: ((String) -> Unit)?,
    onOpenBioSource: ((String) -> Unit)?,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "hero-header") {
            ArtistFullBleedHeroHeader(
                uiState = uiState,
                compact = false,
                applyStatusBarPadding = applyStatusBarPadding,
                onBack = onBack,
                onArtistMenuClick = onArtistMenuClick,
                onPlayAll = onPlayAll,
                onShuffleAll = onShuffleAll,
                modifier = Modifier.fillMaxWidth().height(396.dp),
            )
        }

        artistOrderedContentItems(
            uiState = uiState,
            cardRelief = cardRelief,
            onToggleBioExpanded = onToggleBioExpanded,
            onRetryBio = onRetryBio,
            onAlbumClick = onAlbumClick,
            onAlbumMenuClick = onAlbumMenuClick,
            onSingleClick = onSingleClick,
            onSingleMenuClick = onSingleMenuClick,
            onSongClick = onSongClick,
            onSongMenuClick = onSongMenuClick,
            onAppearsInAlbumClick = onAppearsInAlbumClick,
            onAppearsInMenuClick = onAppearsInMenuClick,
            onSelectSection = onSelectSection,
            onAddTagClick = onAddTagClick,
            onSimilarArtistClick = onSimilarArtistClick,
            onOpenBioSource = onOpenBioSource,
        )
    }
}

@Composable
private fun ArtistOverviewLandscape(
    uiState: ArtistDetailUiState,
    cardRelief: Boolean,
    applyStatusBarPadding: Boolean,
    onBack: () -> Unit,
    onArtistMenuClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onToggleBioExpanded: () -> Unit,
    onRetryBio: () -> Unit,
    onAlbumClick: (ArtistAlbumItem) -> Unit,
    onAlbumMenuClick: (ArtistAlbumItem) -> Unit,
    onSingleClick: (ArtistAlbumItem) -> Unit,
    onSingleMenuClick: (ArtistAlbumItem) -> Unit,
    onSongClick: (ArtistSongItem) -> Unit,
    onSongMenuClick: (ArtistSongItem) -> Unit,
    onAppearsInAlbumClick: (AppearsInAlbumItem) -> Unit,
    onAppearsInMenuClick: (AppearsInAlbumItem) -> Unit,
    onSelectSection: (ArtistDetailSection) -> Unit,
    onAddTagClick: (() -> Unit)?,
    onSimilarArtistClick: ((String) -> Unit)?,
    onOpenBioSource: ((String) -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        ArtistFullBleedHeroHeader(
            uiState = uiState,
            compact = true,
            applyStatusBarPadding = applyStatusBarPadding,
            onBack = onBack,
            onArtistMenuClick = onArtistMenuClick,
            onPlayAll = onPlayAll,
            onShuffleAll = onShuffleAll,
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight(),
        )

        LazyColumn(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            artistOrderedContentItems(
                uiState = uiState,
                cardRelief = cardRelief,
                onToggleBioExpanded = onToggleBioExpanded,
                onRetryBio = onRetryBio,
                onAlbumClick = onAlbumClick,
                onAlbumMenuClick = onAlbumMenuClick,
                onSingleClick = onSingleClick,
                onSingleMenuClick = onSingleMenuClick,
                onSongClick = onSongClick,
                onSongMenuClick = onSongMenuClick,
                onAppearsInAlbumClick = onAppearsInAlbumClick,
                onAppearsInMenuClick = onAppearsInMenuClick,
                onSelectSection = onSelectSection,
                onAddTagClick = onAddTagClick,
                onSimilarArtistClick = onSimilarArtistClick,
                onOpenBioSource = onOpenBioSource,
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.artistOrderedContentItems(
    uiState: ArtistDetailUiState,
    cardRelief: Boolean,
    onToggleBioExpanded: () -> Unit,
    onRetryBio: () -> Unit,
    onAlbumClick: (ArtistAlbumItem) -> Unit,
    onAlbumMenuClick: (ArtistAlbumItem) -> Unit,
    onSingleClick: (ArtistAlbumItem) -> Unit,
    onSingleMenuClick: (ArtistAlbumItem) -> Unit,
    onSongClick: (ArtistSongItem) -> Unit,
    onSongMenuClick: (ArtistSongItem) -> Unit,
    onAppearsInAlbumClick: (AppearsInAlbumItem) -> Unit,
    onAppearsInMenuClick: (AppearsInAlbumItem) -> Unit,
    onSelectSection: (ArtistDetailSection) -> Unit,
    onAddTagClick: (() -> Unit)?,
    onSimilarArtistClick: ((String) -> Unit)?,
    onOpenBioSource: ((String) -> Unit)?,
) {
    val uncategorizedAlbums = uiState.albums.filter { it.releaseType.isNullOrBlank() }
    val uncategorizedSingles = uiState.singles.filter { it.releaseType.isNullOrBlank() }
    val categorizedReleases = (uiState.albums + uiState.singles)
        .filter { !it.releaseType.isNullOrBlank() }
        .groupBy { it.releaseType!!.trim() }
        .toSortedMap(String.CASE_INSENSITIVE_ORDER)

    // 1) Canciones
    item(key = "section-songs-header") {
        ArtistSectionHeader(
            title = "Canciones",
            subtitle = if (uiState.songCount == 1) "1 pista" else "${uiState.songCount} pistas",
            showViewAll = uiState.songs.isNotEmpty(),
            onViewAll = { onSelectSection(ArtistDetailSection.SONGS) },
        )
    }
    if (uiState.songs.isEmpty()) {
        item(key = "section-songs-empty") {
            ArtistSectionEmptyHint(
                text = "No hay canciones disponibles para este artista.",
                cardRelief = cardRelief,
            )
        }
    } else {
        items(uiState.songs.take(6), key = { "artist-song-preview-${it.id}" }) { songItem ->
            ArtistSongRow(
                item = songItem,
                cardRelief = cardRelief,
                onClick = { onSongClick(songItem) },
                onMoreClick = { onSongMenuClick(songItem) },
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }

    // 2) Álbumes
    item(key = "section-albums-header") {
        ArtistSectionHeader(
            title = "Álbumes",
            subtitle = if (uncategorizedAlbums.size == 1) "1 disco" else "${uncategorizedAlbums.size} discos",
            showViewAll = uiState.albums.isNotEmpty(),
            onViewAll = { onSelectSection(ArtistDetailSection.ALBUMS) },
        )
    }
    if (uncategorizedAlbums.isEmpty()) {
        item(key = "section-albums-empty") {
            ArtistSectionEmptyHint(
                text = "Sin álbumes completos en tu biblioteca.",
                cardRelief = cardRelief,
            )
        }
    } else {
        item(key = "section-albums-row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uncategorizedAlbums, key = { it.key }) { album ->
                    ArtistReleaseCard(
                        tracks = album.tracks,
                        title = album.title,
                        subtitle = formatReleaseSubtitle(album.year, album.trackCount),
                        artworkUri = album.artworkUri,
                        contentUri = album.contentUri,
                        cardRelief = cardRelief,
                        onClick = { onAlbumClick(album) },
                        onMoreClick = { onAlbumMenuClick(album) },
                        modifier = Modifier.width(166.dp),
                    )
                }
            }
        }
    }

    // 3) Sencillos (1 canción) — exact same aesthetic, size, typography & structure as Álbumes
    item(key = "section-singles-header") {
        ArtistSectionHeader(
            title = "Sencillos",
            subtitle = if (uncategorizedSingles.size == 1) "1 lanzamiento de 1 canción" else "${uncategorizedSingles.size} lanzamientos de 1 canción",
            showViewAll = uiState.singles.isNotEmpty(),
            onViewAll = { onSelectSection(ArtistDetailSection.SINGLES) },
        )
    }
    if (uncategorizedSingles.isEmpty()) {
        item(key = "section-singles-empty") {
            ArtistSectionEmptyHint(
                text = "Sin sencillos registrados en tu biblioteca.",
                cardRelief = cardRelief,
            )
        }
    } else {
        item(key = "section-singles-row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uncategorizedSingles, key = { "single-${it.key}" }) { single ->
                    ArtistReleaseCard(
                        tracks = single.tracks,
                        title = single.title,
                        subtitle = formatReleaseSubtitle(single.year, single.trackCount),
                        artworkUri = single.artworkUri,
                        contentUri = single.contentUri,
                        cardRelief = cardRelief,
                        onClick = { onSingleClick(single) },
                        onMoreClick = { onSingleMenuClick(single) },
                        modifier = Modifier.width(166.dp),
                    )
                }
            }
        }
    }

    categorizedReleases.forEach { (releaseType, releases) ->
        val sectionTitle = when (releaseType.lowercase(java.util.Locale.ROOT)) {
            "live" -> "En vivo"
            "album" -> "Álbum · clasificado"
            "single" -> "Sencillos · clasificados"
            "compilation" -> "Compilaciones"
            "soundtrack" -> "Bandas sonoras"
            "remix" -> "Remixes"
            "remix single" -> "Sencillos remix"
            "dj-mix" -> "DJ mixes"
            "mixtape/street" -> "Mixtapes / Street"
            "broadcast" -> "Broadcast"
            "demo" -> "Demos"
            "ep" -> "EP"
            "other" -> "Otros lanzamientos"
            else -> releaseType
        }
        item(key = "section-release-type-$releaseType") {
            ArtistSectionHeader(
                title = sectionTitle,
                subtitle = if (releases.size == 1) "1 lanzamiento" else "${releases.size} lanzamientos",
                showViewAll = false,
                onViewAll = {},
            )
        }
        item(key = "section-release-type-row-$releaseType") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(releases, key = { "release-$releaseType-${it.key}" }) { release ->
                    ArtistReleaseCard(
                        tracks = release.tracks,
                        title = release.title,
                        subtitle = formatReleaseSubtitle(release.year, release.trackCount),
                        artworkUri = release.artworkUri,
                        contentUri = release.contentUri,
                        cardRelief = cardRelief,
                        onClick = { if (release.trackCount == 1) onSingleClick(release) else onAlbumClick(release) },
                        onMoreClick = { if (release.trackCount == 1) onSingleMenuClick(release) else onAlbumMenuClick(release) },
                        modifier = Modifier.width(166.dp),
                    )
                }
            }
        }
    }

    // 4) Aparece en — exact same card aesthetic as Álbumes, showing album title + primary artist below
    item(key = "section-appears-header") {
        ArtistSectionHeader(
            title = "Aparece en",
            subtitle = if (uiState.appearsInCount == 1) "1 álbum externo" else "${uiState.appearsInCount} álbumes externos",
            showViewAll = uiState.appearsInAlbums.isNotEmpty(),
            onViewAll = { onSelectSection(ArtistDetailSection.APPEARS_IN) },
        )
    }
    if (uiState.appearsInAlbums.isEmpty()) {
        item(key = "section-appears-empty") {
            ArtistSectionEmptyHint(
                text = "Sin apariciones registradas en álbumes de otros intérpretes.",
                cardRelief = cardRelief,
            )
        }
    } else {
        item(key = "section-appears-row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.appearsInAlbums, key = { it.key }) { item ->
                    ArtistReleaseCard(
                        tracks = item.tracks,
                        title = item.albumTitle,
                        subtitle = item.primaryArtist,
                        artworkUri = item.artworkUri,
                        contentUri = item.contentUri,
                        cardRelief = cardRelief,
                        onClick = { onAppearsInAlbumClick(item) },
                        onMoreClick = { onAppearsInMenuClick(item) },
                        modifier = Modifier.width(166.dp),
                    )
                }
            }
        }
    }

    // 5) Biografía (API)
    item(key = "section-biography") {
        ArtistBioCard(
            bioState = uiState.bioState,
            cardRelief = cardRelief,
            onToggleExpanded = onToggleBioExpanded,
            onRetry = onRetryBio,
            onOpenSource = onOpenBioSource,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
        )
    }

    // Preserved optional tags & similar artists below biography
    if (uiState.tags.isNotEmpty() || onAddTagClick != null) {
        item(key = "section-tags") {
            ArtistTagsRow(
                tags = uiState.tags,
                onAddTagClick = onAddTagClick,
            )
        }
    }

    if (uiState.similarArtists.isNotEmpty() && onSimilarArtistClick != null) {
        item(key = "section-similar") {
            ArtistSimilarRow(
                similarArtists = uiState.similarArtists,
                onSimilarArtistClick = onSimilarArtistClick,
            )
        }
    }
}

/**
 * Full-bleed edge-to-edge hero header with smooth gradient fade into [MaterialTheme.colorScheme.background],
 * clean unboxed top navigation icons, and left-aligned artist identity + quick actions.
 */
@Composable
private fun ArtistFullBleedHeroHeader(
    uiState: ArtistDetailUiState,
    compact: Boolean,
    applyStatusBarPadding: Boolean,
    onBack: () -> Unit,
    onArtistMenuClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val heroModel: Any? = when {
        !uiState.artistImageUri.isNullOrBlank() -> uiState.artistImageUri
        !uiState.representativeArtworkUri.isNullOrBlank() -> uiState.representativeArtworkUri
        !uiState.representativeContentUri.isNullOrBlank() -> Uri.parse(uiState.representativeContentUri)
        else -> null
    }
    val hasHeroImage = heroModel != null
    val topIconTint = if (hasHeroImage) Color.White else MaterialTheme.colorScheme.onBackground

    Box(modifier = modifier) {
        if (heroModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(heroModel)
                    .size(Size(768, 768))
                    .crossfade(true)
                    .build(),
                contentDescription = uiState.artistName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Subtle top scrim for clean top icons without any circle/container behind them
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.44f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                    modifier = Modifier.size(96.dp),
                )
            }
        }

        // Smooth bottom gradient merging the artist photo into MaterialTheme.colorScheme.background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.36f to backgroundColor.copy(alpha = 0.12f),
                            0.62f to backgroundColor.copy(alpha = 0.68f),
                            0.82f to backgroundColor.copy(alpha = 0.94f),
                            1.0f to backgroundColor,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
        ) {
            // Clean top bar: ArrowBack left, MoreVert right, no circles or backing pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver a artistas",
                        tint = topIconTint,
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onArtistMenuClick) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Opciones del artista",
                        tint = topIconTint,
                    )
                }
            }

            // Left-aligned artist details & quick playback actions
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.BottomStart,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(horizontal = 18.dp)
                        .padding(bottom = if (compact) 16.dp else 10.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = uiState.artistName,
                        style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    val summaryText = buildArtistHeroSummary(
                        albumCount = uiState.albumCount,
                        singleCount = uiState.singleCount,
                        songCount = uiState.songCount,
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Button(
                            onClick = onPlayAll,
                            enabled = uiState.songCount > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Reproducir", maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = onShuffleAll,
                            enabled = uiState.songCount > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shuffle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Aleatorio", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryTopBar(
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    onArtistMenuClick: () -> Unit,
    onSort: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Volver",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
        ) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onSort != null) IconButton(onClick = onSort) {
            Icon(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.Sort, "Ordenar")
        }
        IconButton(onClick = onArtistMenuClick) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = "Opciones del artista",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun ArtistSectionHeader(
    title: String,
    subtitle: String,
    showViewAll: Boolean,
    onViewAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showViewAll) {
            TextButton(onClick = onViewAll) {
                Text("Ver todo")
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ArtistSectionEmptyHint(
    text: String,
    cardRelief: Boolean,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(if (cardRelief) 20.dp else 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (cardRelief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (cardRelief) 2.dp else 0.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        )
    }
}

/**
 * Shared release card used identically by Álbumes, Sencillos, and Aparece en
 * to keep card size, rounded corners, typography, and MoreVert placement uniform.
 */
internal val LocalReleasePlayback = androidx.compose.runtime.staticCompositionLocalOf<(List<Song>) -> Unit> { { _ -> } }

@Composable
private fun ArtistReleaseCard(
    tracks: List<Song>,
    title: String,
    subtitle: String,
    artworkUri: String?,
    contentUri: String?,
    cardRelief: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playRelease = LocalReleasePlayback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .97f else 1f, tween(150), label = "release press")
    Card(
        modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(if (cardRelief) 20.dp else 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (cardRelief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (cardRelief) 2.dp else 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(15.dp)),
            ) {
                SongArtwork(
                    audioUri = contentUri,
                    albumArtworkUri = artworkUri,
                    modifier = Modifier.fillMaxSize(),
                    thumbnailPx = 220,
                )
                if (tracks.isNotEmpty()) {
                    Surface(modifier = Modifier.align(Alignment.BottomStart).padding(7.dp), shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = .94f)) {
                        IconButton(onClick = { playRelease(tracks) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = "Reproducir $title", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    tonalElevation = 3.dp,
                ) {
                    IconButton(onClick = onMoreClick, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Opciones de $title",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtistSongRow(
    item: ArtistSongItem,
    cardRelief: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (cardRelief) 20.dp else 12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(if (cardRelief) 20.dp else 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (cardRelief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (cardRelief) 2.dp else 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            SongArtwork(
                audioUri = item.contentUri,
                albumArtworkUri = item.artworkUri,
                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(15.dp)),
                thumbnailPx = 160,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.albumTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = item.durationFormatted,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.isFavorite) {
                Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorita",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = "Más opciones de ${item.title}",
                )
            }
        }
    }
}

/**
 * Expandable API biography card adhering to beatlyd's MaterialTheme surfaces and card relief.
 * Smoothly expands/collapses using [animateContentSize] without leaving the screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtistBioCard(
    bioState: ArtistBioUiState,
    onToggleExpanded: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    cardRelief: Boolean = true,
    onOpenSource: ((String) -> Unit)? = null,
) {
    Card(
        modifier = modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        ),
        shape = RoundedCornerShape(if (cardRelief) 20.dp else 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (cardRelief) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (cardRelief) 2.dp else 0.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (bioState) {
                is ArtistBioUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Biografía",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        BeatlydLoadingIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    BioLoadingSkeleton()
                    Text(
                        text = "Buscando biografía e imagen…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is ArtistBioUiState.Empty -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Biografía",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRetry) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reintentar")
                        }
                    }
                    Text(
                        text = "No se encontró una biografía para este artista.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is ArtistBioUiState.Error -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Biografía",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = bioState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(onClick = onRetry) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reintentar")
                    }
                }

                is ArtistBioUiState.Content -> {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (bioState.isExpanded) 180f else 0f,
                        animationSpec = tween(220),
                        label = "bioChevron",
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Biografía",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        if (bioState.hasExpandableDetails || bioState.isExpanded) {
                            TextButton(onClick = onToggleExpanded, modifier = Modifier.height(48.dp)) {
                                Text(if (bioState.isExpanded) "Menos" else "Más")
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = if (bioState.isExpanded) "Contraer biografía" else "Expandir biografía",
                                    modifier = Modifier.size(18.dp).rotate(chevronRotation),
                                )
                            }
                        }
                    }

                    Text(
                        text = if (bioState.isExpanded) bioState.fullBiography else bioState.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (bioState.isExpanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Justify,
                    )

                    if (bioState.isExpanded) {
                        val hasFacts = !bioState.origin.isNullOrBlank() ||
                            !bioState.genre.isNullOrBlank() ||
                            !bioState.activeYears.isNullOrBlank()
                        if (hasFacts) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                bioState.origin?.takeIf(String::isNotBlank)?.let { origin ->
                                    BioFactChip(Icons.Outlined.Place, "Origen: $origin")
                                }
                                bioState.genre?.takeIf(String::isNotBlank)?.let { genre ->
                                    BioFactChip(Icons.Outlined.MusicNote, "Género: $genre")
                                }
                                bioState.activeYears?.takeIf(String::isNotBlank)?.let { years ->
                                    BioFactChip(Icons.Outlined.DateRange, "Años activos: $years")
                                }
                            }
                        }
                        if (bioState.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                bioState.tags.take(6).forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Tag,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        bioState.sourceUrl?.takeIf(String::isNotBlank)?.let { url ->
                            TextButton(
                                onClick = { onOpenSource?.invoke(url) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Fuente y bibliografía")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BioFactChip(icon: ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun BioLoadingSkeleton() {
    val pulse = rememberInfiniteTransition(label = "bioSkeleton").animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "bioSkeletonAlpha",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = pulse.value)),
        )
        Box(
            Modifier.fillMaxWidth(0.92f).height(12.dp).clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = pulse.value * 0.85f)),
        )
        Box(
            Modifier.fillMaxWidth(0.68f).height(12.dp).clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = pulse.value * 0.7f)),
        )
    }
}

/** Dedicated "Ver todo" view for the artist's songs. */
@Composable
fun ArtistSongsView(
    songs: List<ArtistSongItem>,
    genres: List<String>,
    selectedGenre: String?,
    onSelectGenre: (String?) -> Unit,
    onSongClick: (ArtistSongItem) -> Unit,
    onSongMenuClick: (ArtistSongItem) -> Unit,
    modifier: Modifier = Modifier,
    cardRelief: Boolean = true,
) {
    if (songs.isEmpty() && selectedGenre == null) {
        SectionEmptyState(
            icon = Icons.Outlined.MusicNote,
            title = "Sin canciones",
            subtitle = "No se encontraron canciones locales de este artista.",
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (genres.isNotEmpty()) {
            item(key = "songs-genre-filter") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "genre-all") {
                        FilterChip(
                            selected = selectedGenre == null,
                            onClick = { onSelectGenre(null) },
                            label = { Text("Todos") },
                        )
                    }
                    items(genres, key = { "genre-$it" }) { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { onSelectGenre(genre) },
                            label = { Text(genre) },
                        )
                    }
                }
            }
        }

        items(songs, key = { "full-song-${it.id}" }) { songItem ->
            ArtistSongRow(
                item = songItem,
                cardRelief = cardRelief,
                onClick = { onSongClick(songItem) },
                onMoreClick = { onSongMenuClick(songItem) },
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }
}

/** Dedicated "Ver todo" view for the artist's full albums. */
@Composable
fun ArtistAlbumsView(
    albums: List<ArtistAlbumItem>,
    onAlbumClick: (ArtistAlbumItem) -> Unit,
    onAlbumMenuClick: (ArtistAlbumItem) -> Unit,
    modifier: Modifier = Modifier,
    cardRelief: Boolean = true,
    columns: Int = 2,
) {
    if (albums.isEmpty()) {
        SectionEmptyState(
            icon = Icons.Outlined.Album,
            title = "Sin álbumes",
            subtitle = "No hay álbumes completos de este artista en tu biblioteca.",
            modifier = modifier,
        )
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(albums, key = { it.key }) { album ->
            ArtistReleaseCard(
                tracks = album.tracks,
                title = album.title,
                subtitle = listOfNotNull(album.releaseType, formatReleaseSubtitle(album.year, album.trackCount)).joinToString(" · "),
                artworkUri = album.artworkUri,
                contentUri = album.contentUri,
                cardRelief = cardRelief,
                onClick = { onAlbumClick(album) },
                onMoreClick = { onAlbumMenuClick(album) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Dedicated "Ver todo" view for 1-song singles by the artist, sharing the exact
 * visual aesthetic, card structure, and typography of [ArtistAlbumsView].
 */
@Composable
fun ArtistSinglesView(
    singles: List<ArtistAlbumItem>,
    onSingleClick: (ArtistAlbumItem) -> Unit,
    onSingleMenuClick: (ArtistAlbumItem) -> Unit,
    modifier: Modifier = Modifier,
    cardRelief: Boolean = true,
    columns: Int = 2,
) {
    if (singles.isEmpty()) {
        SectionEmptyState(
            icon = Icons.Outlined.MusicNote,
            title = "Sin sencillos",
            subtitle = "No hay lanzamientos de una sola canción de este artista en tu biblioteca.",
            modifier = modifier,
        )
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(singles, key = { "full-single-${it.key}" }) { single ->
            ArtistReleaseCard(
                tracks = single.tracks,
                title = single.title,
                subtitle = listOfNotNull(single.releaseType, formatReleaseSubtitle(single.year, single.trackCount)).joinToString(" · "),
                artworkUri = single.artworkUri,
                contentUri = single.contentUri,
                cardRelief = cardRelief,
                onClick = { onSingleClick(single) },
                onMoreClick = { onSingleMenuClick(single) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Dedicated "Ver todo" view for "Aparece en" (external albums and compilations).
 * Strictly excludes the artist's own albums/singles, shares the exact same card aesthetic
 * as [ArtistAlbumsView], and shows the album title plus the primary artist below it.
 */
@Composable
fun ArtistAppearsInView(
    albums: List<AppearsInAlbumItem>,
    onAppearsInAlbumClick: (AppearsInAlbumItem) -> Unit,
    onAppearsInMenuClick: (AppearsInAlbumItem) -> Unit,
    modifier: Modifier = Modifier,
    cardRelief: Boolean = true,
    columns: Int = 2,
) {
    if (albums.isEmpty()) {
        SectionEmptyState(
            icon = Icons.Outlined.Group,
            title = "Sin apariciones externas",
            subtitle = "Este artista no aparece en álbumes de otros intérpretes o compilaciones.",
            modifier = modifier,
        )
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(albums, key = { it.key }) { item ->
            ArtistReleaseCard(
                tracks = item.tracks,
                title = item.albumTitle,
                subtitle = item.primaryArtist,
                artworkUri = item.artworkUri,
                contentUri = item.contentUri,
                cardRelief = cardRelief,
                onClick = { onAppearsInAlbumClick(item) },
                onMoreClick = { onAppearsInMenuClick(item) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistTagsRow(
    tags: List<String>,
    onAddTagClick: (() -> Unit)?,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Etiquetas",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (onAddTagClick != null) {
                TextButton(onClick = onAddTagClick) { Text("Añadir") }
            }
        }
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = tag,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistSimilarRow(
    similarArtists: List<String>,
    onSimilarArtistClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Artistas similares",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(similarArtists, key = { "similar-$it" }) { similar ->
                AssistChip(
                    onClick = { onSimilarArtistClick(similar) },
                    label = { Text(similar) },
                    leadingIcon = {
                        Icon(Icons.Outlined.PersonOutline, contentDescription = null)
                    },
                )
            }
        }
    }
}

@Composable
private fun SectionEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize().padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatReleaseSubtitle(year: Int?, trackCount: Int): String = buildString {
    if (year != null) {
        append(year)
        append(" · ")
    }
    append(if (trackCount == 1) "1 canción" else "$trackCount canciones")
}

private fun buildArtistHeroSummary(albumCount: Int, singleCount: Int, songCount: Int): String {
    val parts = buildList {
        if (albumCount > 0 || singleCount == 0) {
            add(if (albumCount == 1) "1 álbum" else "$albumCount álbumes")
        }
        if (singleCount > 0) {
            add(if (singleCount == 1) "1 sencillo" else "$singleCount sencillos")
        }
        add(if (songCount == 1) "1 canción" else "$songCount canciones")
    }
    return parts.joinToString(" · ")
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ArtistSectionSortSheet(
    labels: List<String>, selected: String, ascending: Boolean,
    onDismiss: () -> Unit, onSelect: (String, Boolean) -> Unit,
) {
    var asc by remember(ascending) { mutableStateOf(ascending) }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MaterialText("Ordenar por", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = asc, onClick = { asc = true }, label = { MaterialText("Ascendente") })
                FilterChip(selected = !asc, onClick = { asc = false }, label = { MaterialText("Descendente") })
            }
            labels.forEach { label ->
                Surface(onClick = { onSelect(label, asc) }, shape = RoundedCornerShape(16.dp),
                    color = if (label == selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                    MaterialText(label, Modifier.fillMaxWidth().padding(16.dp))
                }
            }
        }
    }
}
