package com.beatlyd.diagnostics

import android.content.Context
import java.io.PrintWriter
import java.io.StringWriter

/** Saves fatal crash details locally so the next launch can offer an opt-in report. */
internal object CrashReportStore {
    private const val PREFS = "beatlyd_diagnostics"
    private const val PENDING = "pending_crash_report"

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }
                    .toString().takeLast(18_000)
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(PENDING, "Thread: ${thread.name}\n$trace").commit()
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun pending(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(PENDING, null)

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(PENDING).apply()
    }
}
