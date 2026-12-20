package com.beatlyd.playback

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executors

@UnstableApi
class SystemArtworkLoader(context: Context) : BitmapLoader {
    private val source = DataSourceBitmapLoader(context.applicationContext)
    private val preferences = context.getSharedPreferences("player_settings", Context.MODE_PRIVATE)
    private val executor = Executors.newSingleThreadExecutor()
    override fun supportsMimeType(mimeType: String) = source.supportsMimeType(mimeType)
    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = transform(source.decodeBitmap(data))
    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = transform(source.loadBitmap(uri))
    private fun transform(future: ListenableFuture<Bitmap>): ListenableFuture<Bitmap> {
        return when (preferences.getString("system_artwork", "cover")) {
            "hidden" -> { future.cancel(false); Futures.immediateFailedFuture(IllegalStateException("Artwork disabled")) }
            "blur" -> Futures.transform(future, { bitmap ->
                val small = Bitmap.createScaledBitmap(bitmap!!, 12, 12, true)
                Bitmap.createScaledBitmap(small, 256, 256, true)
            }, executor)
            else -> future
        }
    }
    fun close() { executor.shutdownNow() }
}
