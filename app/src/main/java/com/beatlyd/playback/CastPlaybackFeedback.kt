package com.beatlyd.playback

import kotlinx.coroutines.flow.MutableStateFlow

internal object CastPlaybackFeedback {
    val loading = MutableStateFlow(false)
    val preparing = MutableStateFlow<String?>(null)
    val message = MutableStateFlow<String?>(null)
}
