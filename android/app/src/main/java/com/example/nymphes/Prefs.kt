package com.example.nymphes

import android.content.Context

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
}
