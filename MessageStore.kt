
package com.smartwa.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class WaMessage(
    val id: Long,
    val sender: String,
    val text: String,
    val receivedAt: Long,
    val replied: Boolean = false
)

object MessageStore {

    private const val PREFS = "smart_wa_messages"
    private const val KEY = "items"

    @Synchronized
    fun all(context: Context): List<WaMessage> {
        val raw = context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        ).getString(KEY, "[]") ?: "[]"

        val array = JSONArray(raw)

        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)

            WaMessage(
                id = item.getLong("id"),
                sender = item.getString("sender"),
                text = item.getString("text"),
                receivedAt = item.getLong("receivedAt"),
                replied = item.optBoolean("replied", false)
            )
        }.sortedByDescending { it.receivedAt }
    }

    @Synchronized
    fun add(context: Context, sender: String, text: String) {
        if (text.isBlank()) return

        val messages = all(context).toMutableList()
        val now = System.currentTimeMillis()

        messages.add(
            WaMessage(
                id = now,
                sender = sender,
                text = text,
                receivedAt = now
            )
        )

        save(context, messages.takeLast(200))
    }

    @Synchronized
    fun markReplied(context: Context, id: Long) {
        val messages = all(context).map {
            if (it.id == id) it.copy(replied = true) else it
        }

        save(context, messages)
    }

    private fun save(context: Context, messages: List<WaMessage>) {
        val array = JSONArray()

        messages.forEach { message ->
            array.put(
                JSONObject()
                    .put("id", message.id)
                    .put("sender", message.sender)
                    .put("text", message.text)
                    .put("receivedAt", message.receivedAt)
                    .put("replied", message.replied)
            )
        }

        context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        ).edit().putString(KEY, array.toString()).apply()
    }
}
