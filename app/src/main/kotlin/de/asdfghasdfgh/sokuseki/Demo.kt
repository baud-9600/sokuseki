package de.asdfghasdfgh.sokuseki

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Invented data for screenshots of the -Pdemo build. Nothing in here reads the
 * location, opens a socket or starts a service; the screens only render this.
 */
object Demo {
    val enabled: Boolean get() = BuildConfig.DEMO

    private const val LAT = 52.5200
    private const val LON = 13.4050
    private const val MINUTE = 60_000L

    fun status(now: Long = System.currentTimeMillis()): RunStatus {
        val fixAt = now - 2 * MINUTE
        return RunStatus(
            running = true,
            lastFixAt = fixAt,
            lastFixLat = LAT,
            lastFixLon = LON,
            lastFixAcc = 12f,
            lastAttemptAt = fixAt + 1_000,
            lastSentAt = fixAt + 1_000,
            pending = 2,
            lastCode = 200,
            lastError = "",
            lastBody = "",
            logs = listOf(
                logLine(now - 9 * MINUTE, "Service started."),
                logLine(
                    now - 4 * MINUTE,
                    "Sent: %.5f, %.5f ±9 m via https://example.invalid/owntracks (HTTP 200)"
                        .format(Locale.US, LAT, LON),
                ),
                logLine(
                    fixAt,
                    "Sent: %.5f, %.5f ±12 m via https://example.invalid/owntracks (HTTP 200)"
                        .format(Locale.US, LAT, LON),
                ),
            ),
        )
    }

    private fun logLine(millis: Long, message: String): String {
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(millis))
        return "$stamp  $message"
    }
}
