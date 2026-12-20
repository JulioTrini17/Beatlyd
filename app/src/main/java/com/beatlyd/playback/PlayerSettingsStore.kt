package com.beatlyd.playback

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties

enum class ReplayGainMode(val title: String) {
    OFF("Desactivado"), TRACK("Por pista"), ALBUM("Por álbum"),
}

enum class PlayerTheme(val title: String) {
    CLASSIC("Normal"),
    COLOR_BLOCK("Color"),
    EDITORIAL_BLUR("Blur"),
    GLOW("Glow"),
    MATERIAL_YOU("Material You"),
    FULL_CARD("Full / Card"),
    GRADIENT_FADE("Gradient / Fade"),
    FLUID_MESH("Apple Music"),
    SPOTIFY("Spotify"),
    AMOLED("AMOLED (compatibilidad)"),
    FULL_BLEED_GLASS("Full-Bleed Glass (compatibilidad)"),

    ;

    val selectable: Boolean get() = this != AMOLED && this != FULL_BLEED_GLASS
}

data class PlayerSettings(
    val theme: PlayerTheme = PlayerTheme.MATERIAL_YOU,
    val gaplessPlayback: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val fadeInOutSeconds: Int = 0,
    val replayGain: ReplayGainMode = ReplayGainMode.OFF,
    val miniPlayerSkipButtons: Boolean = true,
    val playerBackButton: Boolean = true,
    val coverSizePercent: Int = 94,
    val showVolumeSlider: Boolean = false,
    val showVideoArtwork: Boolean = true,
    val spotifyCanvasEnabled: Boolean = true,
    val spotifySpDcCookie: String = "",
    val showSongData: Boolean = true,
    val lyricsAlignment: String = "LEFT",
    val lyricsBlur: Boolean = true,
    val lyricsParagraphMode: Boolean = false,
    val performanceMode: Boolean = false,
)

class PlayerSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("player_settings", Context.MODE_PRIVATE)
    private val mutableSettings = MutableStateFlow(read())
    val settings: StateFlow<PlayerSettings> = mutableSettings.asStateFlow()
    private val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        mutableSettings.value = read()
    }
    init { preferences.registerOnSharedPreferenceChangeListener(listener) }

    fun setTheme(theme: PlayerTheme) = update { it.copy(theme = theme) }
    fun setGapless(enabled: Boolean) = update { it.copy(gaplessPlayback = enabled) }
    fun setCrossfade(seconds: Int) = update { it.copy(crossfadeSeconds = seconds.coerceIn(0, 12)) }
    fun setFade(seconds: Int) = update { it.copy(fadeInOutSeconds = seconds.coerceIn(0, 10)) }
    fun setReplayGain(mode: ReplayGainMode) = update { it.copy(replayGain = mode) }
    fun setMiniPlayerSkipButtons(enabled: Boolean) = update { it.copy(miniPlayerSkipButtons = enabled) }
    fun setPlayerBackButton(enabled: Boolean) = update { it.copy(playerBackButton = enabled) }
    fun setCoverSizePercent(percent: Int) = update { it.copy(coverSizePercent = percent.coerceIn(62, 100)) }
    fun setShowVolumeSlider(enabled: Boolean) = update { it.copy(showVolumeSlider = enabled) }
    fun setShowVideoArtwork(enabled: Boolean) = update { it.copy(showVideoArtwork = enabled) }
    fun setSpotifyCanvasEnabled(enabled: Boolean) = update { it.copy(spotifyCanvasEnabled = enabled) }
    fun setSpotifySpDcCookie(cookie: String) {
        val value = cookie.trim()
        if (SpotifyCookieVault.store(preferences, value)) {
            update { it.copy(spotifySpDcCookie = value) }
        }
    }
    fun setShowSongData(enabled: Boolean) = update { it.copy(showSongData = enabled) }
    fun setLyricsBlur(enabled: Boolean) = update { it.copy(lyricsBlur = enabled) }
    fun setLyricsParagraphMode(enabled: Boolean) = update { it.copy(lyricsParagraphMode = enabled) }
    fun setPerformanceMode(enabled: Boolean) = update { it.copy(performanceMode = enabled) }
    fun setLyricsAlignment(value: String) = update { it.copy(lyricsAlignment = value.takeIf { it in setOf("LEFT", "CENTER", "RIGHT") } ?: "LEFT") }

    private fun update(transform: (PlayerSettings) -> PlayerSettings) {
        val next = transform(mutableSettings.value)
        preferences.edit()
            .putString(KEY_THEME, next.theme.name)
            .putBoolean(KEY_GAPLESS, next.gaplessPlayback)
            .putInt(KEY_CROSSFADE, next.crossfadeSeconds)
            .putInt(KEY_FADE, next.fadeInOutSeconds)
            .putString(KEY_REPLAY_GAIN, next.replayGain.name)
            .putBoolean(KEY_MINI_SKIP, next.miniPlayerSkipButtons)
            .putBoolean(KEY_PLAYER_BACK, next.playerBackButton)
            .putInt(KEY_COVER_SIZE, next.coverSizePercent)
            .putBoolean(KEY_SHOW_VOLUME, next.showVolumeSlider)
            .putBoolean(KEY_SHOW_VIDEO, next.showVideoArtwork)
            .putBoolean(KEY_SPOTIFY_CANVAS, next.spotifyCanvasEnabled)
            .putBoolean(KEY_SHOW_SONG_DATA, next.showSongData)
            .putString(KEY_LYRICS_ALIGNMENT, next.lyricsAlignment)
            .putBoolean("lyrics_blur", next.lyricsBlur)
            .putBoolean("lyrics_paragraph_mode", next.lyricsParagraphMode)
            .putBoolean("performance_mode", next.performanceMode)
            .apply()
        mutableSettings.value = next
    }

    private fun read() = PlayerSettings(
        theme = enumValue(KEY_THEME, PlayerTheme.MATERIAL_YOU),
        gaplessPlayback = preferences.getBoolean(KEY_GAPLESS, true),
        crossfadeSeconds = preferences.getInt(KEY_CROSSFADE, 0).coerceIn(0, 12),
        fadeInOutSeconds = preferences.getInt(KEY_FADE, 0).coerceIn(0, 10),
        replayGain = enumValue(KEY_REPLAY_GAIN, ReplayGainMode.OFF),
        miniPlayerSkipButtons = preferences.getBoolean(KEY_MINI_SKIP, true),
        playerBackButton = preferences.getBoolean(KEY_PLAYER_BACK, true),
        coverSizePercent = preferences.getInt(KEY_COVER_SIZE, 94).coerceIn(62, 100),
        showVolumeSlider = preferences.getBoolean(KEY_SHOW_VOLUME, false),
        showVideoArtwork = preferences.getBoolean(KEY_SHOW_VIDEO, true),
        spotifyCanvasEnabled = preferences.getBoolean(KEY_SPOTIFY_CANVAS, true),
        spotifySpDcCookie = SpotifyCookieVault.read(preferences, KEY_SPOTIFY_SP_DC),
        showSongData = preferences.getBoolean(KEY_SHOW_SONG_DATA, true),
        lyricsBlur = preferences.getBoolean("lyrics_blur", true),
        lyricsParagraphMode = preferences.getBoolean("lyrics_paragraph_mode", false),
        performanceMode = preferences.getBoolean("performance_mode", false),
        lyricsAlignment = preferences.getString(KEY_LYRICS_ALIGNMENT, "LEFT")?.takeIf { it in setOf("LEFT", "CENTER", "RIGHT") } ?: "LEFT",
    )

    private inline fun <reified T : Enum<T>> enumValue(key: String, default: T): T =
        preferences.getString(key, null)?.let { value -> runCatching { enumValueOf<T>(value) }.getOrNull() } ?: default

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_GAPLESS = "gapless"
        const val KEY_CROSSFADE = "crossfade_seconds"
        const val KEY_FADE = "fade_seconds"
        const val KEY_REPLAY_GAIN = "replay_gain"
        const val KEY_MINI_SKIP = "mini_player_skip_buttons"
        const val KEY_PLAYER_BACK = "player_back_button"
        const val KEY_COVER_SIZE = "cover_size_percent"
        const val KEY_SHOW_VOLUME = "show_volume_slider"
        const val KEY_SHOW_VIDEO = "show_video_artwork"
        const val KEY_SPOTIFY_CANVAS = "spotify_canvas_enabled"
        const val KEY_SPOTIFY_SP_DC = "spotify_sp_dc"
        const val KEY_SHOW_SONG_DATA = "show_song_data"
        const val KEY_LYRICS_ALIGNMENT = "lyrics_alignment"
    }
}

/** Keeps the Spotify session cookie encrypted with an Android Keystore AES-GCM key. */
private object SpotifyCookieVault {
    private const val ENCRYPTED_KEY = "spotify_sp_dc_encrypted_v1"
    private const val KEY_ALIAS = "beatlyd_spotify_cookie_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12

    fun read(preferences: android.content.SharedPreferences, legacyKey: String): String {
        val encrypted = preferences.getString(ENCRYPTED_KEY, null)
        if (!encrypted.isNullOrBlank()) {
            return runCatching { decrypt(encrypted) }.getOrNull().orEmpty()
        }

        // Migrate prior plaintext preference once and immediately remove the old entry.
        val legacy = preferences.getString(legacyKey, null).orEmpty()
        if (legacy.isBlank()) return ""
        val migrated = runCatching { encrypt(legacy) }.getOrNull()
        preferences.edit().remove(legacyKey).apply {
            if (migrated != null) putString(ENCRYPTED_KEY, migrated)
        }.commit()
        return if (migrated != null) legacy else ""
    }

    fun store(preferences: android.content.SharedPreferences, value: String): Boolean {
        if (value.isBlank()) {
            return preferences.edit().remove(ENCRYPTED_KEY).remove("spotify_sp_dc").commit()
        }
        val encrypted = runCatching { encrypt(value) }.getOrNull() ?: return false
        return preferences.edit().putString(ENCRYPTED_KEY, encrypted).remove("spotify_sp_dc").commit()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(ByteBuffer.allocate(iv.size + ciphertext.size).put(iv).put(ciphertext).array(), Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val payload = Base64.decode(encoded, Base64.NO_WRAP)
        require(payload.size > IV_BYTES)
        val iv = payload.copyOfRange(0, IV_BYTES)
        val ciphertext = payload.copyOfRange(IV_BYTES, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            generateKey()
        }
    }
}
