package com.beatlyd.domain.usecase

import com.beatlyd.domain.model.Song
import com.beatlyd.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow

class ObserveSongsUseCase(private val repository: LibraryRepository) {
    operator fun invoke(): Flow<List<Song>> = repository.observeSongs()
}
