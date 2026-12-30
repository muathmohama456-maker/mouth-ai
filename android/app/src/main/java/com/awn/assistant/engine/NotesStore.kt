package com.awn.assistant.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class VoiceNote(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

class NotesStore(context: Context) {
    private val prefs = context.getSharedPreferences("awn_notes", Context.MODE_PRIVATE)
    private val key = "notes_json"

    fun getAll(): List<VoiceNote> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        VoiceNote(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            text = obj.optString("text", ""),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun add(text: String): VoiceNote {
        val cleaned = text.trim()
        val note = VoiceNote(text = cleaned)
        val updated = listOf(note) + getAll()
        save(updated)
        return note
    }

    fun delete(id: String) {
        save(getAll().filterNot { it.id == id })
    }

    fun clear() {
        prefs.edit().remove(key).apply()
    }

    private fun save(notes: List<VoiceNote>) {
        val array = JSONArray()
        notes.forEach { note ->
            array.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("text", note.text)
                    put("createdAt", note.createdAt)
                }
            )
        }
        prefs.edit().putString(key, array.toString()).apply()
    }
}
