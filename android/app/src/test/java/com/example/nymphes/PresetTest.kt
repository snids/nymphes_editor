package com.example.nymphes

import com.example.nymphes.midi.MidiMsg
import com.example.nymphes.midi.MidiParser
import com.example.nymphes.nymphes.ModSource
import com.example.nymphes.nymphes.Params
import com.example.nymphes.nymphes.Preset
import com.example.nymphes.nymphes.Slot
import com.example.nymphes.nymphes.Sysex
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reference files in src/test/resources were made with nymphes-osc's own NymphesPreset (Python):
 * default.syxhex — the default preset as non-persistent SysEx (user A1);
 * varied.syxhex — a preset with every value set, as persistent SysEx for factory C5;
 * varied.txt — the same preset saved as a .txt file.
 */
class PresetTest {
    private fun res(name: String) = javaClass.classLoader!!.getResource(name)!!.readText()
    private fun hex(name: String): ByteArray = res(name).trim().chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test
    fun crcMatchesPythonTable() {
        assertEquals(res("crc.txt").trim().toInt(), Sysex.crc8("123456789".toByteArray()))
    }

    @Test
    fun paramTable() {
        assertEquals(235, Params.all.size)
        assertEquals(235, Params.byName.size)
        assertEquals(235, Params.all.map { it.path }.toSet().size)   // every value has its own field
        assertEquals(4, Params.byCc[31]!!.size)
        assertEquals("lfo_2.lfo_wave", Params["lfo2.wave.value"].path)
    }

    @Test
    fun defaultPresetIsByteExact() {
        assertArrayEquals(hex("default.syxhex"), Sysex.build(Preset(), persistent = false))
    }

    @Test
    fun variedPresetRoundTripsByteExact() {
        val data = hex("varied.syxhex")
        val sp = Sysex.parse(data)
        assertNotNull(sp)
        sp!!
        assertTrue(sp.persistent)
        assertEquals(Slot(true, 2, 5), sp.slot)
        assertArrayEquals(data, Sysex.build(sp.preset, persistent = true, slot = sp.slot))
        // framed form parses too
        assertNotNull(Sysex.parse(Sysex.frame(data)))
    }

    @Test
    fun badCrcIsRejected() {
        val data = hex("varied.syxhex")
        data[20] = (data[20].toInt() xor 1).toByte()
        assertNull(Sysex.parse(data))
    }

    @Test
    fun variedPresetValuesMatchTextFile() {
        val p = Sysex.parse(hex("varied.syxhex"))!!.preset
        val lines = res("varied.txt").lines().drop(1).filter { it.isNotBlank() }
        assertEquals(235, lines.size)
        // nymphes-osc writes LFO1's values for these three (see Params); everything else must match exactly.
        val skip = setOf("lfo2.wave.value", "lfo2.delay.value", "lfo2.fade.value")
        val ours = p.toText().lines().drop(1).filter { it.isNotBlank() }
        for ((i, line) in lines.withIndex()) {
            val name = line.substringBefore(',')
            if (name in skip) continue
            assertEquals(line, ours[i])
        }
        assertEquals(4, p.int(Params[Params.VOICE_MODE]))   // DUO: protobuf 3, CC 4
        assertEquals(1, p.int(Params[Params.LEGATO]))
        assertEquals(-5, p.int(Params["chord_0.root.value"]))
        assertEquals(-12, p.int(Params["chord_3.semi_3.value"]))
    }

    @Test
    fun textRoundTrip() {
        val p = Sysex.parse(hex("varied.syxhex"))!!.preset
        val q = Preset.fromText(p.toText())
        assertEquals(p.toText(), q.toText())
        // The desktop editor's own file loads, and gives the same values for what it wrote correctly.
        val r = Preset.fromText(res("varied.txt"))
        assertEquals(p.value(Params["lpf.cutoff.value"]), r.value(Params["lpf.cutoff.value"]), 0.0)
        assertEquals(p.value(Params["reverb.mix.aftertouch"]), r.value(Params["reverb.mix.aftertouch"]), 0.0)
    }

    @Test
    fun setValues() {
        val p = Preset()
        val cut = Params["lpf.cutoff.value"]
        assertTrue(p.setInt(cut, 64))
        assertEquals(64, p.int(cut))
        assertTrue(p.setFloat(cut, 64.3))
        assertEquals(64.3, p.value(cut), 0.0)
        assertEquals(false, p.setFloat(cut, 64.31))     // same at 0.1 resolution
        val vm = Params[Params.VOICE_MODE]
        p.setInt(vm, 3)
        assertEquals(3, p.int(vm))
        assertEquals(Params["lpf.cutoff.velocity"], Params.of("lpf.cutoff", ModSource.VELOCITY))
    }

    @Test
    fun slots() {
        for (i in 0 until 98) assertEquals(i, Slot.fromIndex(i).index)
        assertEquals(Slot(false, 0, 1), Slot.fromIndex(98))
        assertEquals(Slot(true, 6, 7), Slot.fromIndex(-1))
        assertEquals(48, Slot(true, 6, 7).program)
        assertEquals("FACTORY C5", Slot(true, 2, 5).label)
    }

    @Test
    fun parserHandlesRunningStatusSplitSysexAndRealtime() {
        val got = mutableListOf<MidiMsg>()
        val parser = MidiParser { got += it }
        parser.feed(byteArrayOf(0xB0.toByte(), 74, 10, 71, 20))                    // running status
        parser.feed(byteArrayOf(0xF0.toByte(), 0x00, 0x21, 0xF8.toByte(), 0x35))  // clock inside SysEx
        parser.feed(byteArrayOf(0x00, 0x06, 0xF7.toByte(), 0xC1.toByte(), 5))
        assertEquals(MidiMsg.Cc(0, 74, 10), got[0])
        assertEquals(MidiMsg.Cc(0, 71, 20), got[1])
        assertArrayEquals(byteArrayOf(0x00, 0x21, 0x35, 0x00, 0x06), (got[2] as MidiMsg.SysEx).data)
        assertEquals(MidiMsg.Program(1, 5), got[3])
    }

    @Test
    fun syxFileSplit() {
        val a = Sysex.build(Preset(), false)
        val file = Sysex.frame(a) + Sysex.frame(Sysex.DUMP_REQUEST)
        val parts = Sysex.splitFile(file)
        assertEquals(2, parts.size)
        assertArrayEquals(a, parts[0])
    }
}
