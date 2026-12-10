package com.openforge.workbench.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

data class Conversation(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messages: List<ChatMessage>,
)

/**
 * Persisted conversations (Claude-style history): one JSON file in the
 * app's private files, never exported, never sent anywhere. The drawer
 * lists them newest first; opening one restores its messages.
 */
class ChatStore(context: Context) {
    private val file = File(context.filesDir, "conversations.json")
    private val gson = Gson()

    fun load(): List<Conversation> {
        return try {
            if (!file.isFile) return emptyList()
            val type = object : TypeToken<List<Conversation>>() {}.type
            val loaded: List<Conversation> = gson.fromJson(file.readText(), type) ?: emptyList()
            loaded.sortedByDescending { it.updatedAt }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(conversations: List<Conversation>) {
        try {
            file.parentFile?.mkdirs()
            file.writeText(gson.toJson(conversations))
        } catch (e: Exception) {
            // History is a convenience, not the mission: a failed save
            // must never break a chat.
        }
    }
}
