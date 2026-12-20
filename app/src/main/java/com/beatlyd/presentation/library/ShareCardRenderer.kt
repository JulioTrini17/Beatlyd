package com.beatlyd.presentation.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.core.content.FileProvider
import com.beatlyd.domain.model.Song
import com.beatlyd.data.local.relation.WrappedSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ShareCardContent { SONG, LYRICS, ARTIST, ALBUM }
enum class ShareCardAspect { SQUARE, PHONE }

object ShareCardRenderer {
    suspend fun renderWrapped(context: Context, data: WrappedSnapshot, periodLabel: String, backgroundColor: Int): Bitmap? = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1920
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.shader = android.graphics.LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), intArrayOf(backgroundColor, android.graphics.Color.rgb(28, 42, 68), android.graphics.Color.rgb(86, 54, 94)), null, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        paint.color = android.graphics.Color.argb(38, 255, 255, 255)
        canvas.drawRoundRect(RectF(34f, 34f, 1046f, 1886f), 58f, 58f, paint)
        paint.color = android.graphics.Color.WHITE
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        paint.textSize = 34f
        canvas.drawText("BEATLYD  ·  TU WRAPPED", 82f, 118f, paint)
        paint.textSize = 27f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        canvas.drawText(periodLabel.uppercase(), 82f, 166f, paint)

        val artist = data.artists.firstOrNull()
        val topTrack = data.songs.firstOrNull()
        val artistPhoto = artist?.artworkUri?.let { loadArtworkUri(context, it) }
        val photoRect = RectF(82f, 220f, 998f, 760f)
        if (artistPhoto != null) {
            drawCenterCrop(canvas, artistPhoto, photoRect, paint)
            artistPhoto.recycle()
        } else {
            paint.color = android.graphics.Color.argb(48, 255, 255, 255)
            canvas.drawRoundRect(photoRect, 42f, 42f, paint)
        }
        paint.color = android.graphics.Color.argb(138, 0, 0, 0)
        canvas.drawRoundRect(RectF(82f, 595f, 998f, 760f), 30f, 30f, paint)
        paint.color = android.graphics.Color.WHITE
        paint.textSize = 28f
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        canvas.drawText("ARTISTA PRINCIPAL", 120f, 654f, paint)
        paint.textSize = 58f
        canvas.drawText(android.text.TextUtils.ellipsize(artist?.label ?: "Tu música", android.text.TextPaint(paint), 820f, android.text.TextUtils.TruncateAt.END).toString(), 120f, 718f, paint)

        paint.color = android.graphics.Color.WHITE
        paint.textSize = 27f
        canvas.drawText("TIEMPO DE ESCUCHA", 82f, 830f, paint)
        paint.textSize = 58f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        canvas.drawText(formatShareListeningTime(data.totals.listenedMillis), 82f, 900f, paint)
        canvas.drawText("${data.totals.totalPlays} reproducciones · ${data.totals.uniqueSongs} canciones", 82f, 954f, paint)

        val trackArt = topTrack?.artworkUri?.let { loadArtworkUri(context, it) }
        if (trackArt != null) {
            val rect = RectF(82f, 1010f, 330f, 1258f)
            drawCenterCrop(canvas, trackArt, rect, paint)
            trackArt.recycle()
        }
        paint.color = android.graphics.Color.WHITE
        paint.textSize = 26f
        canvas.drawText("TU CANCIÓN NÚMERO UNO", 365f, 1057f, paint)
        paint.textSize = 42f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        canvas.drawText(android.text.TextUtils.ellipsize(topTrack?.title ?: "Sigue escuchando", android.text.TextPaint(paint), 620f, android.text.TextUtils.TruncateAt.END).toString(), 365f, 1125f, paint)
        paint.textSize = 31f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        canvas.drawText(android.text.TextUtils.ellipsize(topTrack?.artistDisplay ?: "", android.text.TextPaint(paint), 620f, android.text.TextUtils.TruncateAt.END).toString(), 365f, 1173f, paint)
        canvas.drawText("${topTrack?.plays ?: 0} reproducciones", 365f, 1222f, paint)

        paint.color = android.graphics.Color.WHITE
        paint.textSize = 32f
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        canvas.drawText("TUS 5 CANCIONES", 82f, 1345f, paint)
        data.songs.take(5).forEachIndexed { index, track ->
            val y = 1412f + index * 82f
            paint.textSize = 30f
            canvas.drawText("${index + 1}.", 86f, y, paint)
            paint.textSize = 27f
            paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
            val title = android.text.TextUtils.ellipsize("${track.title} · ${track.artistDisplay}", android.text.TextPaint(paint), 690f, android.text.TextUtils.TruncateAt.END).toString()
            canvas.drawText(title, 146f, y, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(track.plays.toString(), 974f, y, paint)
            paint.textAlign = Paint.Align.LEFT
            paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        }
        paint.textSize = 25f
        paint.color = android.graphics.Color.argb(210, 255, 255, 255)
        canvas.drawText("Hecho con Beatlyd · Tu música, a tu manera", 82f, 1850f, paint)
        output
    }

    private fun formatShareListeningTime(millis: Long): String {
        val minutes = millis.coerceAtLeast(0L) / 60_000L
        val hours = minutes / 60L
        return if (hours > 0L) "${hours} h ${minutes % 60L} min" else "$minutes min"
    }

    suspend fun render(
        context: Context,
        song: Song,
        lyrics: String?,
        content: ShareCardContent,
        backgroundColor: Int,
        blurredArtwork: Boolean,
        aspect: ShareCardAspect = ShareCardAspect.PHONE,
        includeArtistPhoto: Boolean = false,
        artistArtworkUri: String? = null,
        lyricAlignment: String = "CENTER",
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cover = loadArtwork(context, song) ?: Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawColor(backgroundColor)
        }
        val width = 1080
        val height = if (aspect == ShareCardAspect.SQUARE) 1080 else 1920
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (blurredArtwork) {
            val soft = ArtworkBackgroundBlur.transform(cover, coil.size.Size(96, 96))
            canvas.drawBitmap(soft, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), paint)
            if (soft !== cover) soft.recycle()
            paint.color = android.graphics.Color.argb(150, 8, 10, 14)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.color = backgroundColor
            paint.alpha = 42
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.alpha = 255
        } else {
            canvas.drawColor(backgroundColor)
        }

        // Editorial frame and soft, high contrast veil keep text legible over every cover.
        paint.color = android.graphics.Color.argb(76, 0, 0, 0)
        canvas.drawRoundRect(RectF(38f, 38f, width - 38f, height - 38f), 54f, 54f, paint)
        paint.color = android.graphics.Color.WHITE
        paint.textSize = 30f
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        canvas.drawText("BEATLYD  /  MÚSICA QUE TE MUEVE", 86f, 112f, paint)

        val coverSize = if (aspect == ShareCardAspect.SQUARE && content == ShareCardContent.LYRICS) 460f else if (aspect == ShareCardAspect.SQUARE) 580f else 860f
        val coverTop = if (aspect == ShareCardAspect.SQUARE) 145f else 220f
        val coverRect = RectF((width - coverSize) / 2f, coverTop, (width + coverSize) / 2f, coverTop + coverSize)
        paint.color = android.graphics.Color.WHITE
        canvas.drawRoundRect(coverRect, 34f, 34f, paint)
        val save = canvas.save()
        val path = android.graphics.Path().apply { addRoundRect(coverRect, 34f, 34f, android.graphics.Path.Direction.CW) }
        canvas.clipPath(path)
        drawCenterCrop(canvas, cover, coverRect, paint)
        canvas.restoreToCount(save)

        if (includeArtistPhoto && !artistArtworkUri.isNullOrBlank()) {
            val artistPhoto = loadArtworkUri(context, artistArtworkUri)
            if (artistPhoto != null) {
                val diameter = if (aspect == ShareCardAspect.SQUARE) 190f else 210f
                val photoRect = RectF(coverRect.right - diameter * .78f, coverRect.bottom - diameter * .82f, coverRect.right + diameter * .22f, coverRect.bottom + diameter * .18f)
                paint.color = android.graphics.Color.WHITE
                canvas.drawCircle(photoRect.centerX(), photoRect.centerY(), diameter * .56f, paint)
                val photoSave = canvas.save()
                val photoPath = android.graphics.Path().apply { addCircle(photoRect.centerX(), photoRect.centerY(), diameter * .5f, android.graphics.Path.Direction.CW) }
                canvas.clipPath(photoPath)
                drawCenterCrop(canvas, artistPhoto, photoRect, paint)
                canvas.restoreToCount(photoSave)
                artistPhoto.recycle()
            }
        }

        paint.color = android.graphics.Color.WHITE
        paint.textSize = 68f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        val headline = when (content) {
            ShareCardContent.ARTIST -> song.artistDisplay
            ShareCardContent.ALBUM -> song.albumTitle?.takeIf(String::isNotBlank) ?: song.title
            else -> song.title
        }.take(48)
        val titleY = coverRect.bottom + if (aspect == ShareCardAspect.SQUARE && content == ShareCardContent.LYRICS) 76f else if (aspect == ShareCardAspect.SQUARE) 88f else 102f
        drawEllipsized(canvas, headline, 88f, titleY, 900f, paint)

        paint.textSize = 42f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        val subtitle = when (content) {
            ShareCardContent.ARTIST -> "Artista · Beatlyd"
            ShareCardContent.ALBUM -> song.albumArtistDisplay?.takeIf(String::isNotBlank) ?: song.artistDisplay
            ShareCardContent.LYRICS, ShareCardContent.SONG -> song.artistDisplay
        }.take(72)
        drawEllipsized(canvas, subtitle, 90f, titleY + 58f, 890f, paint)

        if (content == ShareCardContent.LYRICS && !lyrics.isNullOrBlank()) {
            paint.textSize = if (aspect == ShareCardAspect.SQUARE) 38f else 48f
            paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
            paint.textAlign = when (lyricAlignment) { "LEFT" -> Paint.Align.LEFT; "RIGHT" -> Paint.Align.RIGHT; else -> Paint.Align.CENTER }
            val lyricLines = LyricExcerpts.parse(lyrics).map { it.text }.take(5)
            val lyricY = titleY + if (aspect == ShareCardAspect.SQUARE) 96f else 124f
            val lineHeight = if (aspect == ShareCardAspect.SQUARE) 48f else 60f
            val anchorX = when (lyricAlignment) { "LEFT" -> 90f; "RIGHT" -> 990f; else -> width / 2f }
            var row = 0
            lyricLines.forEach { line ->
                if (row >= if (aspect == ShareCardAspect.SQUARE) 5 else 8) return@forEach
                row += drawWrappedLine(canvas, line, anchorX, lyricY + row * lineHeight, 900f, lineHeight, paint, if (aspect == ShareCardAspect.SQUARE) 2 else 3)
            }
            paint.textAlign = Paint.Align.LEFT
        }
        cover.recycle()
        output
    }

    fun createShareUri(context: Context, bitmap: Bitmap): Uri? = runCatching {
        val directory = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val file = File(directory, "beatlyd-${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { output -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, output) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    private fun loadArtwork(context: Context, song: Song): Bitmap? {
        song.artworkUri?.let { raw ->
            loadArtworkUri(context, raw)?.let { return it }
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(song.contentUri))
            retriever.embeddedPicture?.let { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }?.let(::fitBitmap)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun loadArtworkUri(context: Context, raw: String): Bitmap? =
        runCatching { context.contentResolver.openInputStream(Uri.parse(raw))?.use(BitmapFactory::decodeStream) }
            .getOrNull()?.let(::fitBitmap)

    private fun fitBitmap(source: Bitmap): Bitmap {
        if (source.width <= 2048 && source.height <= 2048) return source
        val ratio = minOf(2048f / source.width, 2048f / source.height)
        return Bitmap.createScaledBitmap(source, (source.width * ratio).toInt(), (source.height * ratio).toInt(), true).also { source.recycle() }
    }

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, target: RectF, paint: Paint) {
        val targetRatio = target.width() / target.height()
        val sourceWidth: Float
        val sourceHeight: Float
        if (bitmap.width.toFloat() / bitmap.height > targetRatio) {
            sourceHeight = bitmap.height.toFloat()
            sourceWidth = sourceHeight * targetRatio
        } else {
            sourceWidth = bitmap.width.toFloat()
            sourceHeight = sourceWidth / targetRatio
        }
        val sourceRect = android.graphics.Rect(
            ((bitmap.width - sourceWidth) / 2f).toInt(),
            ((bitmap.height - sourceHeight) / 2f).toInt(),
            ((bitmap.width + sourceWidth) / 2f).toInt(),
            ((bitmap.height + sourceHeight) / 2f).toInt(),
        )
        canvas.drawBitmap(bitmap, sourceRect, target, paint)
    }

    private fun drawEllipsized(canvas: Canvas, text: String, x: Float, y: Float, maxWidth: Float, paint: Paint) {
        val safe = android.text.TextUtils.ellipsize(text, android.text.TextPaint(paint), maxWidth, android.text.TextUtils.TruncateAt.END)
        canvas.drawText(safe.toString(), x, y, paint)
    }

    private fun drawWrappedLine(canvas: Canvas, text: String, anchorX: Float, firstBaseline: Float, maxWidth: Float, lineHeight: Float, paint: Paint, maxRows: Int): Int {
        val words = text.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        if (words.isEmpty()) return 0
        val rows = mutableListOf<String>()
        var current = ""
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (current.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                rows += current
                current = word
            } else current = candidate
        }
        if (current.isNotEmpty()) rows += current
        rows.take(maxRows).forEachIndexed { index, line -> canvas.drawText(line, anchorX, firstBaseline + index * lineHeight, paint) }
        return rows.size.coerceAtMost(maxRows)
    }
}
