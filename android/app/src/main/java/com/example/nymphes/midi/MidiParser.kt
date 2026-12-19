package com.example.nymphes.midi

import java.io.ByteArrayOutputStream

/** MIDI messages the editor cares about. Channels are 0..15. */
sealed class MidiMsg {
    data class Cc(val channel: Int, val cc: Int, val value: Int) : MidiMsg()
    data class Program(val channel: Int, val program: Int) : MidiMsg()
    /** SysEx data without F0 / F7. */
    class SysEx(val data: ByteArray) : MidiMsg()
    /** Anything else (notes, pitch bend, ...), as raw bytes. */
    class Other(val bytes: ByteArray) : MidiMsg()
}

/**
 * Turns a MIDI byte stream, arriving in arbitrary chunks, into messages. Handles running status, SysEx split over
 * several chunks, and real-time bytes in the middle of other messages (they are dropped).
 */
class MidiParser(private val onMessage: (MidiMsg) -> Unit) {
    private var status = 0
    private val data = IntArray(2)
    private var count = 0
    private var sysex: ByteArrayOutputStream? = null

    fun feed(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size) {
        for (i in offset until offset + length) byte(bytes[i].toInt() and 0xFF)
    }

    private fun byte(b: Int) {
        if (b >= 0xF8) return                       // real-time: clock, start, stop, active sensing ...
        if (b == 0xF0) {
            sysex = ByteArrayOutputStream(); status = 0; return
        }
        if (b == 0xF7) {
            sysex?.let { onMessage(MidiMsg.SysEx(it.toByteArray())) }
            sysex = null; return
        }
        if (b >= 0x80) {
            sysex = null                            // a status byte ends an unterminated SysEx
            status = if (b >= 0xF0) 0 else b         // system common messages cancel running status
            count = 0
            return
        }
        sysex?.let { it.write(b); return }
        if (status == 0) return
        data[count++] = b
        val needed = when (status and 0xF0) {
            0xC0, 0xD0 -> 1
            else -> 2
        }
        if (count < needed) return
        count = 0
        val ch = status and 0x0F
        when (status and 0xF0) {
            0xB0 -> onMessage(MidiMsg.Cc(ch, data[0], data[1]))
            0xC0 -> onMessage(MidiMsg.Program(ch, data[0]))
            else -> onMessage(
                MidiMsg.Other(
                    if (needed == 1) byteArrayOf(status.toByte(), data[0].toByte())
                    else byteArrayOf(status.toByte(), data[0].toByte(), data[1].toByte())
                )
            )
        }
    }
}
