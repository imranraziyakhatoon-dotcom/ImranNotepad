package com.imranalam.notepad

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Note(
    val id: Long,
    val title: String,
    val content: String,
    val colorIndex: Int,
    val updated: Long
)

class NoteStore(context: Context) {
    private val prefs = context.getSharedPreferences("notes_store", Context.MODE_PRIVATE)

    fun load(): List<Note> {
        val raw = prefs.getString("notes", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Note(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    content = o.getString("content"),
                    colorIndex = o.getInt("color"),
                    updated = o.getLong("updated")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(notes: List<Note>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("content", n.content)
                    .put("color", n.colorIndex)
                    .put("updated", n.updated)
            )
        }
        prefs.edit().putString("notes", arr.toString()).apply()
    }
}
