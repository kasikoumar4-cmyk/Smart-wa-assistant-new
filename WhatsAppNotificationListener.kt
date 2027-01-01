
package com.smartwa.assistant

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class WhatsAppNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.whatsapp") return

        val extras = sbn.notification.extras

        val sender = extras.getCharSequence(
            Notification.EXTRA_TITLE
        )?.toString() ?: return

        val message = extras.getCharSequence(
            Notification.EXTRA_BIG_TEXT
        )?.toString()
            ?: extras.getCharSequence(
                Notification.EXTRA_TEXT
            )?.toString()
            ?: return

        if (sender.equals("WhatsApp", true)) return
        if (sender.equals("WhatsApp Business", true)) return
        if (message.isBlank()) return

        MessageStore.add(applicationContext, sender, message)

        val settings = getSharedPreferences(
            "smart_wa_settings", MODE_PRIVATE
        )

        if (!settings.getBoolean("auto_reply_enabled", false)) return

        val reply = ReplyRules.suggest(message) ?: return

        val previousNotification = settings.getString(
            "last_auto_notification", ""
        )

        val notificationId = sbn.key + ":" + sbn.postTime

        if (previousNotification == notificationId) return

        val senderKey = "last_reply_" + sender.lowercase().hashCode()
        val previousReply = settings.getLong(senderKey, 0L)
        val now = System.currentTimeMillis()

        // Avoid sending repeated automatic replies too frequently.
        if (now - previousReply < 15 * 60 * 1000L) return

        if (sendReplyToNotification(sbn, reply)) {
            settings.edit()
                .putString("last_auto_notification", notificationId)
                .putLong(senderKey, now)
                .apply()
        }
    }

    private fun sendReplyToNotification(
        sbn: StatusBarNotification,
        replyText: String
    ): Boolean {

        val actions = sbn.notification.actions ?: return false

        for (action in actions) {
            val inputs = action.remoteInputs ?: continue

            val input = inputs.firstOrNull {
                it.allowFreeFormInput
            } ?: continue

            val intent = Intent()

            val results = Bundle().apply {
                putCharSequence(input.resultKey, replyText)
            }

            RemoteInput.addResultsToIntent(
                inputs,
                intent,
                results
            )

            return try {
                action.actionIntent.send(this, 0, intent)
                true
            } catch (e: Exception) {
                false
            }
        }

        return false
    }

    companion object {
        @Volatile
        private var instance: WhatsAppNotificationListener? = null

        fun sendReply(sender: String, replyText: String): Boolean {
            val service = instance ?: return false

            val notifications = try {
                service.activeNotifications
            } catch (e: Exception) {
                return false
            } ?: return false

            val matching = notifications
                .filter { it.packageName == "com.whatsapp" }
                .filter {
                    it.notification.extras.getCharSequence(
                        Notification.EXTRA_TITLE
                    )?.toString() == sender
                }
                .sortedByDescending { it.postTime }

            for (notification in matching) {
                if (service.sendReplyToNotification(
                        notification, replyText
                    )
                ) {
                    return true
                }
            }

            return false
        }
    }
}

object ReplyRules {

    fun suggest(message: String): String? {
        if (message.isBlank() || message.length > 120) return null

        val clean = message.lowercase()
            .trim()
            .replace(Regex("[^a-z0-9\\s']"), "")
            .replace(Regex("\\s+"), " ")

        return when (clean) {

            "hi", "hii", "hiii", "hello", "hey",
            "heyy", "habari", "mambo", "vipi" ->
                "Hello! How are you?"

            "good morning", "morning",
            "habari za asubuhi" ->
                "Good morning! I hope you are doing well."

            "good afternoon", "afternoon",
            "habari za mchana" ->
                "Good afternoon! How are you?"

            "good evening", "evening",
            "habari za jioni" ->
                "Good evening! I hope you are well."

            "how are you", "how are you doing",
            "how r u", "ukoje", "habari yako" ->
                "I am doing well, thank you. How are you?"

            "thank you", "thanks", "thanks a lot",
            "thank u", "asante", "asante sana" ->
                "You are most welcome!"

            "ok", "okay", "alright", "sawa",
            "poa", "noted" ->
                "Alright, thank you!"

            "bye", "goodbye", "see you",
            "see you later", "take care",
            "tutaonana" ->
                "Take care! Talk to you later."

            "good night", "night", "lala salama" ->
                "Good night! Sleep well."

            "are you there", "are you around",
            "uko hapo" ->
                "Yes, I am here. How can I help?"

            "are you busy", "are you free" ->
                "I am available. What do you need?"

            "welcome", "you are welcome",
            "you're welcome", "karibu" ->
                "Thank you!"

            "sorry", "i am sorry", "i'm sorry",
            "samahani" ->
                "No problem. Thank you for letting me know."

            "please", "tafadhali" ->
                "Of course. How can I help?"

            else -> null
        }
    }
}
