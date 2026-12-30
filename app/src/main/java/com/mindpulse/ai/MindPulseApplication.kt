package com.mindpulse.ai

import android.app.Application
import android.content.Intent
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Custom Application installing a global crash guard so unexpected OEM/runtime errors
 * are recorded locally and presented in CrashRecoveryActivity instead of closing silently.
 */
class MindPulseApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val report = formatCrash(thread.name, throwable)
            runCatching {
                crashFile(this).writeText(report, Charsets.UTF_8)
            }
            val launched = runCatching {
                val intent = Intent(this, CrashRecoveryActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    )
                    putExtra(CrashRecoveryActivity.EXTRA_ERROR_TEXT, report)
                }
                startActivity(intent)
                true
            }.getOrDefault(false)

            if (launched) {
                android.os.Process.killProcess(android.os.Process.myPid())
            } else {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    private fun formatCrash(threadName: String, throwable: Throwable): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val time = SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.US).format(Date())
        return "Time: $time\nApp: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
            "Android: API ${android.os.Build.VERSION.SDK_INT} (${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL})\n" +
            "Thread: $threadName\n\n$sw"
    }

    companion object {
        private const val CRASH_FILE_NAME = "last_crash.txt"

        fun crashFile(context: android.content.Context): File =
            File(context.filesDir, CRASH_FILE_NAME)

        fun readLastCrash(context: android.content.Context): String? = runCatching {
            val f = crashFile(context)
            if (f.exists()) f.readText(Charsets.UTF_8).takeIf { it.isNotBlank() } else null
        }.getOrNull()

        fun clearLastCrash(context: android.content.Context) {
            runCatching { crashFile(context).delete() }
        }
    }
}
