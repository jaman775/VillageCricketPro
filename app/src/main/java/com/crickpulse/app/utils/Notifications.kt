package com.crickpulse.app.utils

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import com.crickpulse.app.data.local.ThemeMode
import com.crickpulse.app.data.local.UiMirror
import java.util.Locale
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.crickpulse.app.MainActivity
import com.crickpulse.app.R

/** Single entry point for notifications; a future FirebaseMessagingService should call [show]. */
object Notifier {
    private const val CHANNEL = "match_updates"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL, context.getString(R.string.notifications), NotificationManager.IMPORTANCE_DEFAULT
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun allowed(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun show(context: Context, id: Int, title: String, body: String) {
        if (!allowed(context)) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission was revoked between the check and the post.
        }
    }

    /** Inexact reminder 15 minutes before start (or in 5 seconds if that has passed). */
    fun scheduleReminder(context: Context, id: Int, label: String, startMillis: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).putExtra("id", id).putExtra("label", label)
        val pending = PendingIntent.getBroadcast(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val time = maxOf(startMillis - 15 * 60_000, System.currentTimeMillis() + 5_000)
        context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC_WAKEUP, time, pending)
    }
}

/** A future FirebaseMessagingService passes its messages to an implementation of this. */
interface PushMessageHandler {
    fun onMessage(id: Int, title: String, body: String)
}

class LocalPushHandler(private val context: Context) : PushMessageHandler {
    override fun onMessage(id: Int, title: String, body: String) = Notifier.show(context, id, title, body)
}

/** Matches the system night mode (window, dialogs, splash) to the in-app theme. */
fun applyNightMode(theme: String) {
    val mode = when (theme) {
        ThemeMode.LIGHT.name -> AppCompatDelegate.MODE_NIGHT_NO
        ThemeMode.DARK.name -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }
    if (AppCompatDelegate.getDefaultNightMode() != mode) AppCompatDelegate.setDefaultNightMode(mode)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val mirror = UiMirror(context)
        if (!mirror.reminders) return
        // Receivers don't get the in-app language below Android 13, so apply it here.
        val config = Configuration(context.resources.configuration)
        mirror.language?.let { config.setLocale(Locale(it)) }
        val localized = context.createConfigurationContext(config)
        Notifier.show(
            context, intent.getIntExtra("id", 0),
            localized.getString(R.string.match_starting), intent.getStringExtra("label").orEmpty()
        )
    }
}
