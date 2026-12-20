# Beatlyd ProGuard / R8 rules

# --- Kotlin / Coroutines ---
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlin.coroutines.** { *; }

# Jaudiotagger has optional desktop artwork helpers that reference AWT/ImageIO.
# Those methods are not available on Android; the Android audio-tag paths do not use them.
-dontwarn java.awt.image.BufferedImage
-dontwarn javax.imageio.ImageIO
-dontwarn javax.imageio.stream.ImageInputStream

# --- Room ---
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-keep class * extends androidx.room.Dao { *; }
-dontwarn androidx.room.paging.**

# --- Media3 / ExoPlayer / Cast ---
-dontwarn androidx.media3.**
-keep class androidx.media3.** { *; }
-keep class com.beatlyd.playback.BeatlydCastOptionsProvider { *; }
-keep class com.beatlyd.playback.BeatlydCastMediaItemConverter { *; }
-keep class com.beatlyd.playback.LocalCastStreamServer* { *; }
-keep class com.google.android.gms.cast.** { *; }
-keep class com.google.android.gms.common.images.WebImage { *; }
-dontwarn com.google.android.gms.**

# --- Glance Widgets ---
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class com.beatlyd.widgets.** { *; }

# --- Coil ---
-dontwarn coil.**

# --- Network models (MusicBrainz, LRCLIB, Deezer, Last.fm) ---
-keepclassmembers class com.beatlyd.data.metadata.** { *; }
-keep class org.json.** { *; }

# --- Compose ---
-dontwarn androidx.compose.**

# --- Keep enum values ---
-keepclassmembers enum * { public static **[] values(); public static ** valueOf(java.lang.String); }
