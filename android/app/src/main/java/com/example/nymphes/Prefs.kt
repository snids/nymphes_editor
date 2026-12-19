package com.example.nymphes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Settings and the editor's values, kept between sessions. */
object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("nymphes", Context.MODE_PRIVATE)

    fun channel(c: Context) = sp(c).getInt("channel", 1)
    fun setChannel(c: Context, v: Int) = sp(c).edit().putInt("channel", v).apply()

    fun autoConnect(c: Context) = sp(c).getBoolean("autoConnect", true)
    fun setAutoConnect(c: Context, v: Boolean) = sp(c).edit().putBoolean("autoConnect", v).apply()

    /** Name of the MIDI device chosen by hand, or null for automatic. */
    fun device(c: Context) = sp(c).getString("device", null)
    fun setDevice(c: Context, v: String?) = sp(c).edit().putString("device", v).apply()

    /** The editor's values, as a .txt preset. */
    fun preset(c: Context) = sp(c).getString("preset", null)
    fun setPreset(c: Context, v: String) = sp(c).edit().putString("preset", v).apply()

    fun slot(c: Context) = sp(c).getInt("slot", -1).takeIf { it >= 0 }
    fun setSlot(c: Context, v: Int?) = sp(c).edit().putInt("slot", v ?: -1).apply()

    fun sourceName(c: Context) = sp(c).getString("sourceName", null)
    fun setSourceName(c: Context, v: String?) = sp(c).edit().putString("sourceName", v).apply()

    fun unsaved(c: Context) = sp(c).getBoolean("unsaved", false)
    fun setUnsaved(c: Context, v: Boolean) = sp(c).edit().putBoolean("unsaved", v).apply()

    /** Saved chord sets, as JSON: [{"name": "...", "chords": [[5 ints] x 8]}]. */
    fun chordSets(c: Context): List<ChordSet> = try {
        val a = JSONArray(sp(c).getString("chordSets", "[]"))
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val ch = o.getJSONArray("chords")
            ChordSet(o.getString("name"), (0 until ch.length()).map { n ->
                val notes = ch.getJSONArray(n)
                (0 until notes.length()).map { notes.getInt(it) }
            })
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun setChordSets(c: Context, sets: List<ChordSet>) {
        val a = JSONArray()
        for (s in sets) a.put(JSONObject().put("name", s.name).put("chords", JSONArray(s.chords.map { JSONArray(it) })))
        sp(c).edit().putString("chordSets", a.toString()).apply()
    }
}

/** A named set of the 8 chords' notes. */
data class ChordSet(val name: String, val chords: List<List<Int>>)
