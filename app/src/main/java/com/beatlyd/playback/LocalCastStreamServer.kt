package com.beatlyd.playback

import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import androidx.media3.cast.DefaultMediaItemConverter
import androidx.media3.cast.MediaItemConverter
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata as CastMetadata
import com.google.android.gms.cast.MediaQueueItem
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.FileNotFoundException
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Serves app-readable content URIs to a Cast receiver over the user's local network. */
internal class LocalCastStreamServer private constructor(private val context: Context) {
    private val token = UUID.randomUUID().toString().replace("-", "")
    private val sources = ConcurrentHashMap<String, Uri>()
    private val running = AtomicBoolean(false)
    private val workers = Executors.newFixedThreadPool(3) { task -> Thread(task, "Beatlyd-Cast-Stream").apply { isDaemon = true } }
    @Volatile private var server: ServerSocket? = null
    @Volatile private var address: String? = null

    @Synchronized
    private fun prepare(): Boolean = running.get() || start() != null

    @Synchronized
    fun url(mediaId: String, source: Uri): String? {
        sources[mediaId] = source
        if (!running.get()) start() ?: return null
        val ip = address ?: return null
        val port = server?.localPort ?: return null
        return "http://$ip:$port/$token/${Uri.encode(mediaId)}"
    }

    /** Registers album artwork under a dedicated key so Cast receivers can fetch the cover image. */
    @Synchronized
    fun artworkUrl(key: String, source: Uri): String? {
        val artKey = "art-$key"
        sources[artKey] = source
        if (!running.get()) start() ?: return null
        val ip = address ?: return null
        val port = server?.localPort ?: return null
        return "http://$ip:$port/$token/${Uri.encode(artKey)}"
    }

    @Synchronized
    fun embeddedArtworkUrl(key: String, source: Uri): String? = artworkUrl("embedded-$key", source)

    @Synchronized
    private fun start(): ServerSocket? {
        val localAddress = findLocalAddress() ?: return null
        return runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress("0.0.0.0", 0))
                server = this
                address = localAddress
                running.set(true)
                Thread({ acceptLoop(this) }, "Beatlyd-Cast-Acceptor").apply { isDaemon = true; start() }
            }
        }.getOrNull()
    }

    private fun findLocalAddress(): String? {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val active = if (Build.VERSION.SDK_INT >= 23) connectivity?.activeNetwork else null
        if (active != null) {
            val fromRoute = connectivity?.getLinkProperties(active)?.linkAddresses
                ?.asSequence()?.map { it.address }?.filterIsInstance<Inet4Address>()
                ?.firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
            if (fromRoute != null) return fromRoute.hostAddress
        }
        return runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .asSequence().filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList().asSequence() }
                .filterIsInstance<Inet4Address>().firstOrNull { it.isSiteLocalAddress }?.hostAddress
        }.getOrNull()
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running.get() && !socket.isClosed) {
            val client = runCatching { socket.accept() }.getOrNull() ?: break
            runCatching {
                workers.execute {
                    // Receivers may cancel artwork or range requests during a track change.
                    // Keep those I/O failures from reaching Android's process exception handler.
                    runCatching { serve(client) }.onFailure { runCatching { client.close() } }
                }
            }.onFailure { runCatching { client.close() } }
        }
    }

    private fun serve(client: Socket) {
        client.use { socket ->
            socket.soTimeout = 20_000
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())
            val request = readLine(input) ?: return
            val parts = request.split(' ')
            val method = parts.getOrNull(0).orEmpty()
            val path = parts.getOrNull(1).orEmpty().substringBefore('?')
            val headers = HashMap<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val separator = line.indexOf(':')
                if (separator > 0) headers[line.substring(0, separator).trim().lowercase()] = line.substring(separator + 1).trim()
            }
            val pieces = path.removePrefix("/").split('/', limit = 2)
            val sourceKey = if (pieces.size == 2 && pieces[0] == token) URLDecoder.decode(pieces[1], StandardCharsets.UTF_8.name()) else null
            val source = sourceKey?.let(sources::get)
            if (source == null || (method != "GET" && method != "HEAD")) {
                writeHeaders(output, "404 Not Found", "text/plain", 0L, emptyMap())
                output.flush()
                return
            }
            if (sourceKey?.startsWith("art-embedded-") == true) {
                val retriever = android.media.MediaMetadataRetriever()
                val image = try {
                    retriever.setDataSource(context, source)
                    retriever.embeddedPicture
                } catch (_: Exception) { null } finally { runCatching { retriever.release() } }
                if (image == null) {
                    writeHeaders(output, "404 Not Found", "text/plain", 0L, emptyMap())
                } else {
                    val type = if (image.size > 3 && image[0] == 0x89.toByte() && image[1] == 0x50.toByte()) "image/png" else "image/jpeg"
                    writeHeaders(output, "200 OK", type, image.size.toLong(), emptyMap())
                    if (method == "GET") output.write(image)
                }
                output.flush()
                return
            }
            val size = runCatching { context.contentResolver.openAssetFileDescriptor(source, "r")?.use { it.length } ?: -1L }.getOrDefault(-1L)
            val range = if (size > 0L) headers["range"]?.let(::parseRange) else null
            if (range != null && size > 0L && range.first >= size) {
                writeHeaders(output, "416 Range Not Satisfiable", "audio/mpeg", 0L, mapOf("Content-Range" to "bytes */$size"))
                output.flush()
                return
            }
            val start = range?.first ?: 0L
            val end = if (range != null && size > 0L) minOf(range.second, size - 1L) else size - 1L
            val length = if (size > 0L) (end - start + 1L).coerceAtLeast(0L) else -1L
            val resolverType = runCatching { context.contentResolver.getType(source) }.getOrNull()
            val mime = resolverType?.takeIf { it.startsWith("audio/") || it.startsWith("image/") }
                ?: when (source.lastPathSegment?.substringAfterLast('.', "").orEmpty().lowercase()) {
                    "flac" -> "audio/flac"; "m4a", "mp4", "alac" -> "audio/mp4"; "aac" -> "audio/aac"; "ogg", "oga" -> "audio/ogg"; "opus" -> "audio/opus"; "wav" -> "audio/wav"
                    "aif", "aiff" -> "audio/aiff"; "wma" -> "audio/x-ms-wma"
                    "jpg", "jpeg", "jpe" -> "image/jpeg"; "png" -> "image/png"; "webp" -> "image/webp"; "gif" -> "image/gif"; "bmp" -> "image/bmp"
                    else -> "audio/mpeg"
                }
            val extra = buildMap {
                put("Accept-Ranges", "bytes")
                if (range != null && size > 0L) put("Content-Range", "bytes $start-$end/$size")
            }
            writeHeaders(output, if (range == null) "200 OK" else "206 Partial Content", mime, length, extra)
            if (method == "HEAD") { output.flush(); return }
            context.contentResolver.openInputStream(source)?.use { stream ->
                var skipped = 0L
                while (skipped < start) {
                    val count = stream.skip(start - skipped)
                    if (count <= 0L) { if (stream.read() < 0) break else skipped++ } else skipped += count
                }
                val buffer = ByteArray(32 * 1024)
                var remaining = length
                while (remaining != 0L) {
                    val limit = if (remaining < 0L) buffer.size else minOf(buffer.size.toLong(), remaining).toInt()
                    val count = stream.read(buffer, 0, limit)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    if (remaining > 0L) remaining -= count
                }
            } ?: throw FileNotFoundException(source.toString())
            output.flush()
        }
    }

    private fun parseRange(value: String): Pair<Long, Long>? {
        if (!value.startsWith("bytes=")) return null
        val bounds = value.removePrefix("bytes=").substringBefore(',').split('-', limit = 2)
        val start = bounds.getOrNull(0)?.toLongOrNull() ?: return null
        val end = bounds.getOrNull(1)?.toLongOrNull() ?: Long.MAX_VALUE
        if (start < 0L || end < start) return null
        return start to end
    }

    private fun writeHeaders(output: BufferedOutputStream, status: String, mime: String, length: Long, extra: Map<String, String>) {
        output.write("HTTP/1.1 $status\r\n".toByteArray())
        output.write("Content-Type: $mime\r\n".toByteArray())
        if (length >= 0L) output.write("Content-Length: $length\r\n".toByteArray())
        output.write("Connection: close\r\nAccess-Control-Allow-Origin: *\r\n".toByteArray())
        extra.forEach { (key, value) -> output.write("$key: $value\r\n".toByteArray()) }
        output.write("\r\n".toByteArray())
    }

    private fun readLine(input: BufferedInputStream): String? {
        val bytes = ArrayList<Byte>(128)
        while (bytes.size < 8192) {
            val next = input.read()
            if (next < 0) return if (bytes.isEmpty()) null else String(bytes.toByteArray(), StandardCharsets.ISO_8859_1)
            if (next == '\n'.code) break
            if (next != '\r'.code) bytes += next.toByte()
        }
        return String(bytes.toByteArray(), StandardCharsets.ISO_8859_1)
    }

    companion object {
        @Volatile private var instance: LocalCastStreamServer? = null
        fun prepare(context: Context): Boolean {
            val server = synchronized(this) {
                instance ?: LocalCastStreamServer(context.applicationContext).also { instance = it }
            }
            return runCatching { server.prepare() }.getOrDefault(false)
        }
        fun url(context: Context, mediaId: String, source: Uri): String? = synchronized(this) {
            (instance ?: LocalCastStreamServer(context.applicationContext).also { instance = it }).url(mediaId, source)
        }
        fun embeddedArtworkUrl(context: Context, key: String, source: Uri): String? = synchronized(this) {
            (instance ?: LocalCastStreamServer(context.applicationContext).also { instance = it }).embeddedArtworkUrl(key, source)
        }
        fun artworkUrl(context: Context, key: String, source: Uri): String? = synchronized(this) {
            (instance ?: LocalCastStreamServer(context.applicationContext).also { instance = it }).artworkUrl(key, source)
        }
    }
}

@androidx.media3.common.util.UnstableApi
internal class BeatlydCastMediaItemConverter(context: Context) : MediaItemConverter {
    private val appContext = context.applicationContext
    private val defaultConverter = DefaultMediaItemConverter()
    // Keep local identities when the receiver returns its queue representation.
    private val localItems = java.util.concurrent.ConcurrentHashMap<String, MediaItem>()
    private val castIds = java.util.concurrent.ConcurrentHashMap<String, String>()

    override fun toMediaQueueItem(mediaItem: MediaItem): MediaQueueItem {
        localItems[mediaItem.mediaId] = mediaItem
        val source = mediaItem.localConfiguration?.uri ?: mediaItem.requestMetadata.mediaUri
        val deliverySource = source?.let { CastAudioPreparation.cached(appContext, it) ?: it }
        val usingAacCopy = deliverySource != source
        val castUri = if (deliverySource?.scheme == "content" || deliverySource?.scheme == "file") {
            LocalCastStreamServer.url(appContext, mediaItem.mediaId, deliverySource)
                ?: return defaultConverter.toMediaQueueItem(mediaItem)
        } else source?.toString()
        if (castUri.isNullOrBlank()) return defaultConverter.toMediaQueueItem(mediaItem)
        castIds[castUri] = mediaItem.mediaId
        val metadata = mediaItem.mediaMetadata
        val castMetadata = CastMetadata(CastMetadata.MEDIA_TYPE_MUSIC_TRACK).apply {
            putString(CastMetadata.KEY_TITLE, metadata.title?.toString().orEmpty())
            putString(CastMetadata.KEY_ARTIST, metadata.artist?.toString().orEmpty())
            putString(CastMetadata.KEY_ALBUM_TITLE, metadata.albumTitle?.toString().orEmpty())
            metadata.albumArtist?.toString()?.takeIf(String::isNotBlank)?.let { putString(CastMetadata.KEY_ALBUM_ARTIST, it) }
            // Release date is optional. Some Cast SDK versions reject year-only values.
            // Album artwork: serve app-only content/file URIs through the local stream server so the
            // Cast receiver can fetch the cover alongside the track.
            metadata.artworkUri?.let { artwork ->
                val artUrl = when (artwork.scheme) {
                    "http", "https" -> artwork.toString()
                    "content", "file" -> LocalCastStreamServer.artworkUrl(appContext, mediaItem.mediaId, artwork)
                    else -> null
                }
                if (!artUrl.isNullOrBlank()) addImage(com.google.android.gms.common.images.WebImage(Uri.parse(artUrl)))
            }
            if (metadata.artworkUri == null && source != null && (source.scheme == "content" || source.scheme == "file")) {
                LocalCastStreamServer.embeddedArtworkUrl(appContext, mediaItem.mediaId, source)?.let {
                    addImage(com.google.android.gms.common.images.WebImage(Uri.parse(it)))
                }
            }
        }
        val contentType = if (usingAacCopy) {
            if (deliverySource?.lastPathSegment?.endsWith(".wav", ignoreCase = true) == true) "audio/wav" else "audio/mp4"
        } else beatlydAudioMime(
            mediaItem.localConfiguration?.mimeType ?: source?.let { runCatching { appContext.contentResolver.getType(it) }.getOrNull() },
            source?.toString(),
        ) ?: "audio/mpeg"

        val mediaInfo = MediaInfo.Builder(castUri)
            .setContentUrl(castUri)
            .setCustomData(org.json.JSONObject().put("beatlydMediaId", mediaItem.mediaId))
            .setContentType(contentType)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setMetadata(castMetadata)
            .apply { mediaItem.mediaMetadata.durationMs?.takeIf { it > 0L }?.let { setStreamDuration(it) } }
            .build()
        return MediaQueueItem.Builder(mediaInfo)
            .setCustomData(org.json.JSONObject().put("beatlydMediaId", mediaItem.mediaId))
            .build()
    }

    override fun toMediaItem(mediaQueueItem: MediaQueueItem): MediaItem {
        val id = mediaQueueItem.customData?.optString("beatlydMediaId")?.takeIf(String::isNotBlank)
            ?: mediaQueueItem.media?.customData?.optString("beatlydMediaId")?.takeIf(String::isNotBlank)
            ?: mediaQueueItem.media?.contentId?.let(castIds::get)
        if (id != null) localItems[id]?.let { return it }
        val converted = defaultConverter.toMediaItem(mediaQueueItem)
        return if (id != null) converted.buildUpon().setMediaId(id).build() else converted
    }
}
