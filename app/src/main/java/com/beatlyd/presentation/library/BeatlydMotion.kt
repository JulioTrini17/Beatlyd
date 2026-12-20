package com.beatlyd.presentation.library

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalBeatlydSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

internal val LocalBeatlydAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.beatlydSharedElement(key: String): Modifier {
    val sharedScope = LocalBeatlydSharedTransitionScope.current ?: return this
    val visibilityScope = LocalBeatlydAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@beatlydSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibilityScope,
        )
    }
}
