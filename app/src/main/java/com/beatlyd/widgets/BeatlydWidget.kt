package com.beatlyd.widgets

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.material3.ColorProviders
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.text.TextAlign
import androidx.glance.unit.ColorProvider
import androidx.datastore.preferences.core.*
import com.beatlyd.R
import com.beatlyd.MainActivity
import com.beatlyd.playback.BeatlydPlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

enum class BeatlydWidgetLayout { CLASSIC_3X2, CARD_3X1, MD5_2X2, TEXT_2X2, TEXT_IMAGE_2X2, MD2_3X2, MD4_3X2, MD3_2X3, PIXEL_2X2, PIXEL_3X2, PIXEL_4X2 }

private val SongTitle = stringPreferencesKey("widget_song_title")
private val ArtistName = stringPreferencesKey("widget_artist_name")
private val IsPlaying = booleanPreferencesKey("widget_is_playing")
private val IsFavorite = booleanPreferencesKey("widget_is_favorite")
private val ShuffleOn = booleanPreferencesKey("widget_shuffle")
private val RepeatMode = intPreferencesKey("widget_repeat")
private val Artwork = stringPreferencesKey("widget_artwork_uri")
internal val WidgetTheme = stringPreferencesKey("widget_theme")
internal val WidgetAccent = intPreferencesKey("widget_accent")
internal val WidgetShowArt = booleanPreferencesKey("widget_show_art")
internal val WidgetShowControls = booleanPreferencesKey("widget_show_controls")
internal val WidgetAction = ActionParameters.Key<String>("widget_action")

private data class WidgetColors(
    val background: ColorProvider, val foreground: ColorProvider, val muted: ColorProvider,
    val accent: ColorProvider, val tile: ColorProvider, val onAccent: ColorProvider, val onTile: ColorProvider,
)

open class BeatlydWidget(private val layout: BeatlydWidgetLayout = BeatlydWidgetLayout.CLASSIC_3X2) : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(
        DpSize(110.dp, 110.dp), DpSize(140.dp, 140.dp), DpSize(110.dp, 175.dp),
        DpSize(175.dp, 65.dp), DpSize(175.dp, 110.dp),
        DpSize(250.dp, 110.dp), DpSize(250.dp, 175.dp),
        DpSize(320.dp, 110.dp), DpSize(320.dp, 175.dp), DpSize(175.dp, 250.dp),
    ))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val saved = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        val latest = context.getSharedPreferences("widget_playback", Context.MODE_PRIVATE)
        if (saved[SongTitle] == null && latest.contains("title")) {
            updateAppWidgetState(context, id) { state ->
                state[SongTitle] = latest.getString("title", "").orEmpty()
                state[ArtistName] = latest.getString("artist", "").orEmpty()
                state[IsPlaying] = latest.getBoolean("playing", false)
                state[IsFavorite] = latest.getBoolean("favorite", false)
                state[ShuffleOn] = latest.getBoolean("shuffle", false)
                state[RepeatMode] = latest.getInt("repeat", 0)
                latest.getString("art", null)?.let { state[Artwork] = it }
            }
        }
        val palette = if (android.os.Build.VERSION.SDK_INT >= 31) {
            ColorProviders(dynamicLightColorScheme(context), dynamicDarkColorScheme(context))
        } else ColorProviders(lightColorScheme(), darkColorScheme())
        provideContent {
            GlanceTheme(colors = palette) {
                val state = currentState<Preferences>()
                val theme = state[WidgetTheme] ?: when (layout) {
                    BeatlydWidgetLayout.TEXT_2X2, BeatlydWidgetLayout.TEXT_IMAGE_2X2 -> "transparent"
                    BeatlydWidgetLayout.MD5_2X2 -> "cover"
                    BeatlydWidgetLayout.CARD_3X1 -> "light"
                    BeatlydWidgetLayout.CLASSIC_3X2, BeatlydWidgetLayout.MD3_2X3, BeatlydWidgetLayout.MD4_3X2 -> "classic"
                    else -> "dynamic"
                }
                fun fixed(bg: Long, fg: Long, muted: Long, accent: Long, tile: Long, onAccent: Long, onTile: Long) =
                    WidgetColors(ColorProvider(Color(bg)), ColorProvider(Color(fg)), ColorProvider(Color(muted)),
                        ColorProvider(Color(accent)), ColorProvider(Color(tile)), ColorProvider(Color(onAccent)), ColorProvider(Color(onTile)))
                val colors = when (theme) {
                    "dynamic" -> WidgetColors(GlanceTheme.colors.surface, GlanceTheme.colors.onSurface,
                        GlanceTheme.colors.onSurfaceVariant, GlanceTheme.colors.primaryContainer,
                        GlanceTheme.colors.secondaryContainer, GlanceTheme.colors.onPrimaryContainer, GlanceTheme.colors.onSecondaryContainer)
                    "transparent" -> fixed(0x00000000, 0xFFFFFFFF, 0xFFE0E4EA, 0xFFFFFFFF, 0x33333333, 0xFF263240, 0xFFFFFFFF)
                    "cover" -> fixed(0xFF263240, 0xFFFFFFFF, 0xFFE0E4EA, 0xFFABC7FF, 0xFF485568, 0xFF102D59, 0xFFFFFFFF)
                    "light" -> fixed(0xFFF3F0EA, 0xFF24221F, 0xFF57534E, 0xFFBBD0FA, 0xFFE1E5EE, 0xFF102D59, 0xFF273246)
                    "custom" -> {
                        val accent = Color(state[WidgetAccent] ?: 0xFF4268BD.toInt())
                        WidgetColors(ColorProvider(Color(0xFF202124)), ColorProvider(Color.White),
                            ColorProvider(Color(0xFFCBCBD1)), ColorProvider(accent), ColorProvider(Color(0xFF383A42)),
                            ColorProvider(if (accent.red * .299f + accent.green * .587f + accent.blue * .114f > .55f) Color.Black else Color.White),
                            ColorProvider(Color.White))
                    }
                    else -> fixed(0xFF263240, 0xFFF1F3F7, 0xFFB9C3D1, 0xFFABC7FF, 0xFF415064, 0xFF102D59, 0xFFE1E9F6)
                }
                val title = state[SongTitle].orEmpty().ifBlank { "Beatlyd" }
                val artist = state[ArtistName].orEmpty().ifBlank { "Tu música local" }
                val playing = state[IsPlaying] ?: false
                val favorite = state[IsFavorite] ?: false
                val artUri = state[Artwork]
                val bitmap = remember(artUri) {
                    artUri?.let { BitmapFactory.decodeFile(artFile(context, it).absolutePath) }
                }
                val art = remember(bitmap) { bitmap?.let { ImageProvider(it) } }
                val cover = remember(bitmap, theme) {
                    if (theme == "cover" && bitmap != null) ImageProvider(coverBackground(bitmap)) else null
                }
                val showArt = state[WidgetShowArt] ?: true
                val showControls = state[WidgetShowControls] ?: (layout != BeatlydWidgetLayout.TEXT_2X2)
                val size = LocalSize.current
                val surface = GlanceModifier.fillMaxSize().appWidgetBackground()
                    .then(if (cover != null && (state[WidgetShowArt] ?: true)) GlanceModifier.background(cover)
                        else GlanceModifier.background(colors.background))
                    .then(if (theme == "transparent") GlanceModifier else GlanceModifier.cornerRadius(if (layout == BeatlydWidgetLayout.CARD_3X1) 16.dp else 26.dp))
                    .padding(if (size.width < 170.dp) 8.dp else 12.dp)
                val openPlayer = Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPEN_NOW_PLAYING, playing)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                Column(surface.clickable(actionStartActivity(openPlayer))) {
                    Box(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    when (layout) {
                    BeatlydWidgetLayout.PIXEL_2X2 -> Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Row(GlanceModifier.fillMaxWidth()) {
                            Box(GlanceModifier.defaultWeight().height((size.height - 24.dp) * .46f)
                                .cornerRadius(18.dp).background(colors.tile), contentAlignment = Alignment.Center) {
                                if (showArt) ArtworkImage(art, title, if (size.width < 150.dp) 34.dp else 52.dp)
                            }
                            Spacer(GlanceModifier.width(6.dp))
                            Box(GlanceModifier.defaultWeight().height((size.height - 24.dp) * .46f)
                                .cornerRadius(18.dp).background(colors.foreground)
                                .clickable(widgetAction("toggle")), contentAlignment = Alignment.Center) {
                                Image(ImageProvider(if (playing) R.drawable.widget_pause else R.drawable.widget_play),
                                    if (playing) "Pausar" else "Reproducir", GlanceModifier.size(36.dp), colorFilter = ColorFilter.tint(colors.background))
                            }
                        }
                        if (showControls) {
                            Spacer(GlanceModifier.height(6.dp))
                            Row(GlanceModifier.fillMaxWidth()) {
                                TileControl(R.drawable.widget_previous, "Anterior", "previous", colors, GlanceModifier.defaultWeight().height((size.height - 24.dp) * .46f))
                                Spacer(GlanceModifier.width(6.dp))
                                TileControl(R.drawable.widget_next, "Siguiente", "next", colors, GlanceModifier.defaultWeight().height((size.height - 24.dp) * .46f))
                            }
                        }
                    }
                    BeatlydWidgetLayout.PIXEL_3X2, BeatlydWidgetLayout.MD4_3X2, BeatlydWidgetLayout.CARD_3X1 -> {
                        Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                                if (showArt) {
                                    ArtworkImage(art, title, if (layout == BeatlydWidgetLayout.CARD_3X1) 40.dp else 46.dp)
                                    Spacer(GlanceModifier.width(8.dp))
                                }
                                Column(GlanceModifier.defaultWeight()) { TrackText(title, artist, colors) }
                                if (showControls) {
                                    if (layout == BeatlydWidgetLayout.MD4_3X2) {
                                        TileControl(if (favorite) R.drawable.widget_heart_filled else R.drawable.widget_heart,
                                            "Me gusta", "favorite", colors, GlanceModifier.size(40.dp), secondary = true)
                                        Spacer(GlanceModifier.width(4.dp))
                                        TileControl(if (playing) R.drawable.widget_pause else R.drawable.widget_play,
                                            if (playing) "Pausar" else "Reproducir", "toggle", colors, GlanceModifier.size(48.dp), primary = true)
                                    } else {
                                        SmallControls(playing, colors, inline = true)
                                    }
                                }
                            }
                        }
                    }
                    BeatlydWidgetLayout.MD5_2X2 -> Column(GlanceModifier.fillMaxSize(),
                        verticalAlignment = Alignment.Vertical.Bottom) {
                        Text(title, maxLines = 2, style = TextStyle(color = colors.foreground, fontSize = 16.sp, fontWeight = androidx.glance.text.FontWeight.Bold))
                        Text(artist, maxLines = 1, style = TextStyle(color = colors.muted, fontSize = 12.sp))
                        if (showControls) {
                            Spacer(GlanceModifier.height(6.dp))
                            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                                TileControl(if (playing) R.drawable.widget_pause else R.drawable.widget_play,
                                    if (playing) "Pausar" else "Reproducir", "toggle", colors,
                                    GlanceModifier.defaultWeight().height(34.dp), primary = true)
                                Spacer(GlanceModifier.width(6.dp))
                                TileControl(if (favorite) R.drawable.widget_heart_filled else R.drawable.widget_heart,
                                    "Me gusta", "favorite", colors, GlanceModifier.size(40.dp), secondary = true)
                            }
                        }
                    }
                    BeatlydWidgetLayout.TEXT_2X2, BeatlydWidgetLayout.TEXT_IMAGE_2X2, BeatlydWidgetLayout.MD3_2X3 -> Column(
                        GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                        verticalAlignment = Alignment.Vertical.CenterVertically) {
                        if (showArt && layout != BeatlydWidgetLayout.TEXT_2X2) {
                            val artSize = (size.height - if (layout == BeatlydWidgetLayout.TEXT_IMAGE_2X2) 100.dp else 98.dp)
                                .coerceAtMost(size.width - 20.dp)
                                .coerceAtMost(if (layout == BeatlydWidgetLayout.TEXT_IMAGE_2X2) 96.dp else 140.dp)
                                .coerceAtLeast(30.dp)
                            ArtworkImage(art, title, artSize, oval = layout == BeatlydWidgetLayout.MD3_2X3)
                            Spacer(GlanceModifier.height(6.dp))
                        }
                        Text(title, maxLines = if (size.height >= 175.dp) 2 else 1, style = TextStyle(color = colors.foreground, fontSize = 15.sp, fontWeight = androidx.glance.text.FontWeight.Bold, textAlign = TextAlign.Center))
                        Text(artist, maxLines = 1, style = TextStyle(color = colors.muted, fontSize = 12.sp, textAlign = TextAlign.Center))
                        if (showControls) {
                            Spacer(GlanceModifier.height(5.dp))
                            if (theme == "transparent") BareControls(playing, colors)
                            else SmallControls(playing, colors, large = size.height >= 175.dp)
                        }
                    }
                    BeatlydWidgetLayout.PIXEL_4X2 -> Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                            if (showArt) {
                                ArtworkImage(art, title, if (size.height >= 175.dp) 76.dp else 38.dp)
                                Spacer(GlanceModifier.width(12.dp))
                            }
                            Column(GlanceModifier.defaultWeight()) { TrackText(title, artist, colors) }
                        }
                        if (showControls) {
                            Spacer(GlanceModifier.height(8.dp))
                            ExtendedControls(playing, colors, state[ShuffleOn] ?: false, state[RepeatMode] ?: 0)
                        }
                    }
                    else -> Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                            if (showArt) {
                                ArtworkImage(art, title, if (size.width >= 250.dp) 48.dp else 36.dp)
                                Spacer(GlanceModifier.width(8.dp))
                            }
                            Column(GlanceModifier.defaultWeight()) { TrackText(title, artist, colors) }
                            if (showControls) {
                                TileControl(if (favorite) R.drawable.widget_heart_filled else R.drawable.widget_heart,
                                    "Me gusta", "favorite", colors, GlanceModifier.size(26.dp), secondary = true)
                            }
                        }
                        if (showControls) {
                            Spacer(GlanceModifier.height(6.dp))
                            LargeControls(playing, colors)
                        }
                    }
                    }
                    }
                }
            }
        }
    }

    @Composable
    private fun ArtworkImage(art: ImageProvider?, title: String, size: Dp, oval: Boolean = false) {
        Image(art ?: ImageProvider(R.drawable.ic_launcher), contentDescription = "Carátula de $title",
            modifier = GlanceModifier.size(size).cornerRadius(if (oval) 100.dp else 10.dp))
    }

    @Composable
    private fun TrackText(title: String, artist: String, colors: WidgetColors) {
        Text(title, maxLines = 1, style = TextStyle(color = colors.foreground, fontSize = 15.sp, fontWeight = androidx.glance.text.FontWeight.Bold))
        Text(artist, maxLines = 1, style = TextStyle(color = colors.muted, fontSize = 12.sp))
    }

    @Composable
    private fun BareControls(playing: Boolean, colors: WidgetColors) {
        Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically) {
            BareButton(R.drawable.widget_previous, "Anterior", "previous", colors, false)
            BareButton(if (playing) R.drawable.widget_pause else R.drawable.widget_play,
                if (playing) "Pausar" else "Reproducir", "toggle", colors, true)
            BareButton(R.drawable.widget_next, "Siguiente", "next", colors, false)
        }
    }

    @Composable
    private fun BareButton(icon: Int, label: String, action: String, colors: WidgetColors, primary: Boolean) {
        Box(GlanceModifier.size(42.dp).then(if (primary) GlanceModifier.cornerRadius(50.dp).background(colors.accent) else GlanceModifier)
            .clickable(widgetAction(action)), contentAlignment = Alignment.Center) {
            Image(ImageProvider(icon), label, GlanceModifier.size(35.dp),
                colorFilter = ColorFilter.tint(if (primary) colors.onAccent else colors.foreground))
        }
    }

    @Composable
    private fun LargeControls(playing: Boolean, colors: WidgetColors) {
        val height = (LocalSize.current.height * .36f).coerceAtMost(68.dp).coerceAtLeast(32.dp)
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
            TileControl(R.drawable.widget_previous, "Anterior", "previous", colors, GlanceModifier.defaultWeight().height(height))
            Spacer(GlanceModifier.width(5.dp))
            TileControl(if (playing) R.drawable.widget_pause else R.drawable.widget_play,
                if (playing) "Pausar" else "Reproducir", "toggle", colors, GlanceModifier.defaultWeight().height(height), primary = true)
            Spacer(GlanceModifier.width(5.dp))
            TileControl(R.drawable.widget_next, "Siguiente", "next", colors, GlanceModifier.defaultWeight().height(height))
        }
    }

    @Composable
    private fun ExtendedControls(playing: Boolean, colors: WidgetColors, shuffle: Boolean, repeat: Int) {
        Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically) {
            TileControl(R.drawable.widget_shuffle, "Aleatorio", "shuffle", colors, GlanceModifier.size(38.dp), primary = shuffle)
            Spacer(GlanceModifier.width(4.dp))
            TileControl(R.drawable.widget_previous, "Anterior", "previous", colors, GlanceModifier.size(38.dp))
            Spacer(GlanceModifier.width(4.dp))
            TileControl(if (playing) R.drawable.widget_pause else R.drawable.widget_play,
                if (playing) "Pausar" else "Reproducir", "toggle", colors, GlanceModifier.width(62.dp).height(42.dp), primary = true)
            Spacer(GlanceModifier.width(4.dp))
            TileControl(R.drawable.widget_next, "Siguiente", "next", colors, GlanceModifier.size(38.dp))
            Spacer(GlanceModifier.width(4.dp))
            TileControl(R.drawable.widget_repeat, if (repeat == 2) "Repetir pista" else "Repetir",
                "repeat", colors, GlanceModifier.size(38.dp), primary = repeat != 0)
        }
    }

    @Composable
    private fun TileControl(icon: Int, description: String, action: String, colors: WidgetColors,
        modifier: GlanceModifier, primary: Boolean = false, secondary: Boolean = false) {
        Box(modifier.cornerRadius(18.dp).background(if (primary) colors.accent else colors.tile)
            .clickable(widgetAction(action)), contentAlignment = Alignment.Center) {
            Image(ImageProvider(icon), contentDescription = description, modifier = GlanceModifier.size(35.dp),
                colorFilter = ColorFilter.tint(if (primary) colors.onAccent else colors.onTile))
        }
    }

    @Composable
    private fun SmallControls(playing: Boolean, colors: WidgetColors, large: Boolean = false, inline: Boolean = false) {
        val side = if (large) 54.dp else if (inline) 42.dp else 46.dp
        val middle = if (large) 74.dp else if (inline) 46.dp else 52.dp
        Row(if (inline) GlanceModifier else GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically) {
            TileControl(R.drawable.widget_previous, "Anterior", "previous", colors, GlanceModifier.size(side))
            Spacer(GlanceModifier.width(if (inline) 2.dp else 5.dp))
            TileControl(if (playing) R.drawable.widget_pause else R.drawable.widget_play,
                if (playing) "Pausar" else "Reproducir", "toggle", colors,
                GlanceModifier.width(middle).height(side), primary = true)
            Spacer(GlanceModifier.width(if (inline) 2.dp else 5.dp))
            TileControl(R.drawable.widget_next, "Siguiente", "next", colors, GlanceModifier.size(side))
        }
    }

    private fun widgetAction(action: String) =
        actionRunCallback<PlaybackWidgetAction>(actionParametersOf(WidgetAction to action))

    companion object {
        private val publishMutex = Mutex()
        suspend fun publish(context: Context, title: String, artist: String, playing: Boolean, artworkUri: String?, favorite: Boolean, shuffle: Boolean, repeat: Int) = publishMutex.withLock {
            withContext(Dispatchers.IO) { cacheArtwork(context, artworkUri) }
            context.getSharedPreferences("widget_playback", Context.MODE_PRIVATE).edit()
                .putString("title", title).putString("artist", artist).putBoolean("playing", playing)
                .putString("art", artworkUri).putBoolean("favorite", favorite).putBoolean("shuffle", shuffle).putInt("repeat", repeat).apply()
            val manager = GlanceAppWidgetManager(context)
            val widgets = allBeatlydWidgets()
            widgets.forEach { widget ->
                val ids = manager.getGlanceIds(widget.javaClass)
                ids.forEach { id ->
                    updateAppWidgetState(context, id) { state ->
                        state[SongTitle] = title
                        state[ArtistName] = artist
                        state[IsPlaying] = playing
                        state[IsFavorite] = favorite
                        state[ShuffleOn] = shuffle
                        state[RepeatMode] = repeat
                        if (artworkUri == null) state.remove(Artwork) else state[Artwork] = artworkUri
                    }
                    widget.update(context, id)
                }
            }
        }
    }
}

internal fun allBeatlydWidgets(): List<BeatlydWidget> = listOf(
    BeatlydWidget(), BeatlydCardWidget(), BeatlydMd5Widget(), BeatlydTextImageWidget(),
    BeatlydMd4Widget(), BeatlydMd3Widget(), BeatlydTextWidget(),
    BeatlydPixelSmallWidget(), BeatlydPixelBarWidget(), BeatlydPixelWideWidget(),
)

private fun artFile(context: Context, uri: String) = File(context.cacheDir, "widget_art_hd2_${uri.hashCode().toUInt()}.png")

private fun cacheArtwork(context: Context, uri: String?) {
    if (uri.isNullOrBlank()) return
    val file = artFile(context, uri)
    if (file.exists()) return
    runCatching {
        val resolver = context.contentResolver
        val parsed = Uri.parse(uri)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, options) }
        if (options.outWidth <= 0 || options.outHeight <= 0) return
        var sample = 1
        while (maxOf(options.outWidth, options.outHeight) / sample > 512) sample *= 2
        options.inJustDecodeBounds = false
        options.inSampleSize = sample
        val bitmap = resolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        if (!temp.renameTo(file)) temp.delete()
    }
}

private fun coverBackground(source: android.graphics.Bitmap): android.graphics.Bitmap {
    val result = android.graphics.Bitmap.createBitmap(384, 384, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(result)
    val scale = maxOf(384f / source.width, 384f / source.height)
    val w = source.width * scale
    val h = source.height * scale
    canvas.drawBitmap(source, null, android.graphics.RectF((384f-w)/2, (384f-h)/2, (384f+w)/2, (384f+h)/2),
        android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    val paint = android.graphics.Paint().apply {
        shader = android.graphics.LinearGradient(0f, 82f, 0f, 384f, 0x00000000, 0xED10141A.toInt(), android.graphics.Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, 384f, 384f, paint)
    return result
}

class PlaybackWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val action = parameters[WidgetAction] ?: return
        val intent = Intent(context, BeatlydPlaybackService::class.java).apply {
            this.action = when (action) {
                "shuffle" -> BeatlydPlaybackService.ACTION_WIDGET_SHUFFLE
                "repeat" -> BeatlydPlaybackService.ACTION_WIDGET_REPEAT
                "favorite" -> BeatlydPlaybackService.ACTION_WIDGET_FAVORITE
                "previous" -> BeatlydPlaybackService.ACTION_WIDGET_PREVIOUS
                "next" -> BeatlydPlaybackService.ACTION_WIDGET_NEXT
                else -> BeatlydPlaybackService.ACTION_WIDGET_TOGGLE
            }
        }
        androidx.core.content.ContextCompat.startForegroundService(context, intent)
    }
}

class BeatlydWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BeatlydWidget()
}

class BeatlydCardWidget : BeatlydWidget(BeatlydWidgetLayout.CARD_3X1)
class BeatlydMd5Widget : BeatlydWidget(BeatlydWidgetLayout.MD5_2X2)
class BeatlydTextImageWidget : BeatlydWidget(BeatlydWidgetLayout.TEXT_IMAGE_2X2)
class BeatlydMd2Widget : BeatlydWidget(BeatlydWidgetLayout.MD2_3X2)
class BeatlydMd4Widget : BeatlydWidget(BeatlydWidgetLayout.MD4_3X2)
class BeatlydMd3Widget : BeatlydWidget(BeatlydWidgetLayout.MD3_2X3)

class BeatlydCardWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydCardWidget() }
class BeatlydMd5WidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydMd5Widget() }
class BeatlydTextImageWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydTextImageWidget() }
class BeatlydMd2WidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydWidget() }
class BeatlydMd4WidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydMd4Widget() }
class BeatlydMd3WidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydMd3Widget() }

class BeatlydTextWidget : BeatlydWidget(BeatlydWidgetLayout.TEXT_2X2)
class BeatlydPixelSmallWidget : BeatlydWidget(BeatlydWidgetLayout.PIXEL_2X2)
class BeatlydPixelBarWidget : BeatlydWidget(BeatlydWidgetLayout.PIXEL_3X2)
class BeatlydPixelWideWidget : BeatlydWidget(BeatlydWidgetLayout.PIXEL_4X2)
class BeatlydTextWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydTextWidget() }
class BeatlydPixelSmallReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydPixelSmallWidget() }
class BeatlydPixelBarReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydPixelBarWidget() }
class BeatlydPixelWideReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BeatlydPixelWideWidget() }

