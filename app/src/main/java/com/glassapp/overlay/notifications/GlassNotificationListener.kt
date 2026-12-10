package com.glassapp.overlay.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.glassapp.overlay.data.ChatBubbleMessage

class GlassNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        if (sbn.packageName == packageName) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val actions = notification.actions ?: return
        val replyAction = actions.firstOrNull { action ->
            action.remoteInputs?.isNotEmpty() == true && action.actionIntent != null
        } ?: return

        val remoteInput = replyAction.remoteInputs?.firstOrNull() ?: return
        val extras = notification.extras
        val sender = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)
            ?: return
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: ""

        val appLabel = runCatching {
            val appInfo = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(sbn.packageName)

        GlassNotificationRepository.upsertMessage(
            ChatBubbleMessage(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appLabel,
                senderName = sender.toString(),
                messageText = body.toString(),
                unreadCount = 1,
                timestampMs = sbn.postTime,
                replyPendingIntent = replyAction.actionIntent,
                remoteInput = remoteInput
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.key?.let { GlassNotificationRepository.removeByKey(it) }
    }
}
