package com.beatlyd.playback

import android.content.Context
import com.google.android.gms.cast.framework.CastOptions
import com.google.android.gms.cast.framework.OptionsProvider
import com.google.android.gms.cast.framework.SessionProvider

/**
 * Enables the Cast framework so androidx.media3.cast.CastPlayer can obtain a CastContext.
 *
 * Registered in the manifest via the `com.google.android.gms.cast.OPTIONS_PROVIDER_CLASS_NAME`
 * meta-data. Without it, CastContext.getSharedInstance() throws and the service falls back to
 * local playback only, so the receiver never receives artwork or metadata.
 */
class BeatlydCastOptionsProvider : OptionsProvider {
    override fun getCastOptions(context: Context): CastOptions =
        CastOptions.Builder()
            .setReceiverApplicationId(receiverApplicationId(context))
            .setStopReceiverApplicationWhenEndingSession(false)
            .build()

    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider> = emptyList()

    companion object {
        // Default Cast media receiver; matches the receiver media3-cast launches by default.
        const val RECEIVER_APPLICATION_ID = "CC1AD845"
        private const val PREFS = "cast_receiver"
        fun receiverApplicationId(context: Context): String =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("application_id", RECEIVER_APPLICATION_ID) ?: RECEIVER_APPLICATION_ID

        fun saveReceiverApplicationId(context: Context, id: String) {
            val normalized = id.trim().uppercase(java.util.Locale.ROOT)
            require(normalized.matches(Regex("[0-9A-F]{8}")))
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("application_id", normalized).apply()
        }
    }
}
