package com.glassapp.overlay.notifications

import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.glassapp.overlay.data.ChatBubbleMessage

object GlassNotificationRepository {

    private val _chatBubbles = MutableStateFlow<List<ChatBubbleMessage>>(emptyList())
    val chatBubbles: StateFlow<List<ChatBubbleMessage>> = _chatBubbles.asStateFlow()

    fun upsertMessage(incoming: ChatBubbleMessage) {
        _chatBubbles.update { current ->
            val existing = current.find { it.key == incoming.key || (it.packageName == incoming.packageName && it.senderName == incoming.senderName) }
            val merged = if (existing != null) {
                incoming.copy(unreadCount = existing.unreadCount + 1)
            } else {
                incoming
            }
            val filtered = current.filterNot { it.key == incoming.key || (it.packageName == incoming.packageName && it.senderName == incoming.senderName) }
            (listOf(merged) + filtered).take(5)
        }
    }

    fun removeByKey(key: String) {
        _chatBubbles.update { list -> list.filterNot { it.key == key } }
    }

    fun clearAll() {
        _chatBubbles.value = emptyList()
    }

    fun sendQuickReply(context: Context, key: String, replyText: String): Boolean {
        val cleanText = replyText.trim()
        if (cleanText.isEmpty()) return false
        val target = _chatBubbles.value.find { it.key == key } ?: return false
        val pendingIntent = target.replyPendingIntent ?: return false
        val remoteInput = target.remoteInput ?: return false

        return try {
            val replyIntent = Intent()
            val bundle = Bundle().apply {
                putCharSequence(remoteInput.resultKey, cleanText)
            }
            RemoteInput.addResultsToIntent(arrayOf(remoteInput), replyIntent, bundle)
            pendingIntent.send(context, 0, replyIntent)
            removeByKey(key)
            true
        } catch (_: Exception) {
            false
        }
    }
}
