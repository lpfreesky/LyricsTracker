package com.example.lyricstracker.playback

import android.content.ComponentName
import android.content.Context
import android.provider.Settings

class AndroidNotificationAccessChecker(
    private val context: Context
) : NotificationAccessChecker {
    override fun hasAccess(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val expected = ComponentName(context, PlaybackNotificationListenerService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }
}
