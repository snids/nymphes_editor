package com.example.nymphes.nymphes

import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

/**
 * The protobuf schema of a Nymphes preset (preset.proto in nymphes-osc, proto2). Only what is needed to read and
 * write it: field numbers, names, wire kinds, and which fields are optional.
 */
internal object Schema {
    enum class Kind { FLOAT, VARINT, MESSAGE }

    class Field(val num: Int, val name: String, val kind: Kind, val optional: Boolean = false, val msg: Msg? = null)
    class Msg(val fields: List<Field>) {
        val byNum = fields.associateBy { it.num }
    }

    private fun floats(vararg names: String, from: Int = 1, optional: Boolean = false) =
        names.mapIndexed { i, n -> Field(from + i, n, Kind.FLOAT, optional) }

    val basic = Msg(
        floats(
            "wave", "lvl", "sub", "noise", "osc_lfo", "cut", "reson", "cut_eg", "a1", "d1", "s1", "r1",
            "lfo_rate", "lfo_wave", "pw", "glide", "dtune", "chord", "osc_eg", "hpf", "track", "cut_lfo",
            "a2", "d2", "s2", "r2", "lfo_delay", "lfo_fade",
        )
    )
    val reverb = Msg(floats("size", "decay", "filter", "mix"))
    val lfoSettings = Msg(
        listOf("lfo_1_speed_mode", "lfo_1_sync_mode", "lfo_2_speed_mode", "lfo_2_sync_mode")
            .mapIndexed { i, n -> Field(i + 1, n, Kind.VARINT) }
    )
    val chord = Msg(Params.chordFields.mapIndexed { i, n -> Field(i + 1, n, Kind.VARINT) })
    private val reverbMods = arrayOf("reverb_size", "reverb_decay", "reverb_filter", "reverb_mix")
    val extraLfo2 = Msg(
        floats(
            "lfo_1_rate", "lfo_1_wave", "lfo_1_delay", "lfo_1_fade",
            "lfo_2_rate", "lfo_2_wave", "lfo_2_delay", "lfo_2_fade",
        ) + floats(*reverbMods, from = 9, optional = true)
    )
    val extraMod = Msg(
        floats("lfo_2_rate", "lfo_2_wave", "lfo_2_delay", "lfo_2_fade") +
            floats(*reverbMods, from = 5, optional = true)
    )
    val preset = Msg(
        listOf(
            Field(1, "main", Kind.MESSAGE, msg = basic),
            Field(2, "reverb", Kind.MESSAGE, msg = reverb),
            Field(3, "lfo_2", Kind.MESSAGE, msg = basic),
            Field(4, "mod_w", Kind.MESSAGE, msg = basic),
            Field(5, "velo", Kind.MESSAGE, msg = basic),
            Field(6, "after", Kind.MESSAGE, msg = basic),
            Field(7, "lfo_settings", Kind.MESSAGE, msg = lfoSettings),
            Field(8, "legato", Kind.VARINT),
            Field(9, "voice_mode", Kind.VARINT),
        ) + (1..8).map { Field(9 + it, "chord_$it", Kind.MESSAGE, msg = chord) } + listOf(
            Field(18, "extra_lfo_2", Kind.MESSAGE, msg = extraLfo2),
            Field(19, "extra_mod_w", Kind.MESSAGE, msg = extraMod),
            Field(20, "extra_velo", Kind.MESSAGE, msg = extraMod),
            Field(21, "extra_after", Kind.MESSAGE, msg = extraMod),
            Field(22, "amp_level", Kind.FLOAT),
        )
    )
}

/** Where a preset sits in the Nymphes' memory: user or factory, bank A..G (0..6), preset 1..7. */
data class Slot(val factory: Boolean, val bank: Int, val number: Int) {
    init {
        require(bank in 0..6 && number in 1..7)
    }

    /** MIDI program number, 0..48. */
    val program: Int get() = bank * 7 + (number - 1)

    /** Position in the list of all 98 slots, user first. */
    val index: Int get() = (if (factory) 49 else 0) + program

    val label: String get() = (if (factory) "FACTORY " else "USER ") + BANKS[bank] + number
    val short: String get() = "${BANKS[bank]}$number"

    companion object {
        const val BANKS = "ABCDEFG"
        fun fromIndex(i: Int): Slot {
            val idx = Math.floorMod(i, 98)
            val p = idx % 49
            return Slot(idx >= 49, p / 7, p % 7 + 1)
        }

        fun fromProgram(factory: Boolean, program: Int) = Slot(factory, program / 7, program % 7 + 1)
        val all: List<Slot> = (0 until 98).map { fromIndex(it) }
    }
}

/**
 * A Nymphes preset: every value of the protobuf message, keyed by its path ("main.wave", "chord_3.semi_2").
 * Floats are kept exactly as the protobuf holds them (0..1, float32), so a preset read from the Nymphes and written
 * back is byte-for-byte the same. Optional fields that were never set stay absent, as in protobuf.
 */
class Preset private constructor(
    private val floats: HashMap<String, Float>,
    private val ints: HashMap<String, Int>,
) {
    constructor() : this(HashMap(), HashMap()) {
        setDefaults()
    }

    fun copy() = Preset(HashMap(floats), HashMap(ints))

    override fun equals(other: Any?) = other is Preset && other.floats == floats && other.ints == ints
    override fun hashCode() = floats.hashCode() * 31 + ints.hashCode()

    // ---------------------------------------------------------------- parameter values

    /** The value as the UI shows it: floats 0.0..127.0 rounded to 0.1, ints as they are. */
    fun value(p: Param): Double =
        if (p.isFloat) round1((floats[p.path] ?: 0f).toDouble() * 127.0) else int(p).toDouble()

    /** The value as a MIDI CC value / int: floats 0..127 rounded, ints as they are (voice mode in CC order). */
    fun int(p: Param): Int {
        if (p.isFloat) return ((floats[p.path] ?: 0f).toDouble() * 127.0).roundToInt()
        val v = ints[p.path] ?: 0
        return if (p.path == "voice_mode") swapVoiceMode(v) else v
    }

    /** Set from a MIDI CC value / int. Returns true if the value changed. */
    fun setInt(p: Param, value: Int): Boolean {
        if (p.isFloat) return setFloat(p, value.toDouble())
        var v = value.coerceIn(p.min, p.max)
        if (p.path == "legato") v = if (v != 0) 1 else 0
        if (p.path == "voice_mode") v = swapVoiceMode(v)
        if (ints[p.path] == v) return false
        ints[p.path] = v
        return true
    }

    /** Set a float parameter from 0.0..127.0 (or any parameter from an int-valued double). Returns true if changed. */
    fun setFloat(p: Param, value127: Double): Boolean {
        if (!p.isFloat) return setInt(p, value127.roundToInt())
        val v = value127.coerceIn(p.min.toDouble(), p.max.toDouble())
        val old = floats[p.path]
        if (old != null && round1(old * 127.0) == round1(v)) return false
        floats[p.path] = (v / 127.0).toFloat()
        return true
    }

    // ---------------------------------------------------------------- protobuf

    fun toProtobuf(): ByteArray = encode(Schema.preset, "")

    private fun encode(msg: Schema.Msg, prefix: String): ByteArray {
        val out = ByteArrayOutputStream()
        for (f in msg.fields) {
            val key = prefix + f.name
            when (f.kind) {
                Schema.Kind.FLOAT -> {
                    val v = floats[key]
                    if (v == null && f.optional) continue
                    writeVarint(out, (f.num shl 3 or 5).toLong())
                    val bits = java.lang.Float.floatToIntBits(v ?: 0f)
                    for (i in 0 until 4) out.write((bits ushr (8 * i)) and 0xFF)
                }
                Schema.Kind.VARINT -> {
                    writeVarint(out, (f.num shl 3).toLong())
                    writeVarint(out, (ints[key] ?: 0).toLong())   // negative int32: sign-extended, 10 bytes
                }
                Schema.Kind.MESSAGE -> {
                    val body = encode(f.msg!!, "$key.")
                    writeVarint(out, (f.num shl 3 or 2).toLong())
                    writeVarint(out, body.size.toLong())
                    out.write(body)
                }
            }
        }
        return out.toByteArray()
    }

    private fun decode(msg: Schema.Msg, prefix: String, data: ByteArray, start: Int, end: Int) {
        var pos = start
        fun varint(): Long {
            var result = 0L
            var shift = 0
            while (true) {
                if (pos >= end) throw IllegalArgumentException("truncated varint")
                val b = data[pos++].toInt() and 0xFF
                result = result or ((b and 0x7F).toLong() shl shift)
                if ((b and 0x80) == 0) return result
                shift += 7
                if (shift > 63) throw IllegalArgumentException("bad varint")
            }
        }
        while (pos < end) {
            val tag = varint().toInt()
            val num = tag ushr 3
            val wire = tag and 7
            val f = msg.byNum[num]
            when (wire) {
                0 -> {
                    val v = varint()
                    if (f?.kind == Schema.Kind.VARINT) ints[prefix + f.name] = v.toInt()
                }
                5 -> {
                    if (pos + 4 > end) throw IllegalArgumentException("truncated float")
                    var bits = 0
                    for (i in 0 until 4) bits = bits or ((data[pos + i].toInt() and 0xFF) shl (8 * i))
                    pos += 4
                    if (f?.kind == Schema.Kind.FLOAT) floats[prefix + f.name] = java.lang.Float.intBitsToFloat(bits)
                }
                2 -> {
                    val len = varint().toInt()
                    if (len < 0 || pos + len > end) throw IllegalArgumentException("truncated field")
                    if (f?.kind == Schema.Kind.MESSAGE) decode(f.msg!!, prefix + f.name + ".", data, pos, pos + len)
                    pos += len
                }
                1 -> pos += 8
                else -> throw IllegalArgumentException("unsupported wire type $wire")
            }
        }
    }

    // ---------------------------------------------------------------- .txt preset files

    /** The preset as a .txt file in the format of the desktop editor (v2.0.0), loadable there. */
    fun toText(): String = buildString {
        append(TEXT_HEADER_V2).append('\n')
        for (p in Params.all) {
            append(p.name).append(", ")
            if (p.isFloat) append(value(p).toString()) else append(int(p))
            append('\n')
        }
    }

    private fun setDefaults() {
        // Same as nymphes-osc's default preset.
        for (f in Schema.preset.fields) if (f.kind == Schema.Kind.MESSAGE) fill(f.msg!!, f.name + ".")
        floats["main.wave"] = 0.3453f
        floats["main.lvl"] = 1f
        floats["main.cut"] = 1f
        floats["main.s2"] = 1f
        floats["amp_level"] = 1f
        ints["lfo_settings.lfo_1_speed_mode"] = 1
        ints["lfo_settings.lfo_2_speed_mode"] = 1
        ints["legato"] = 0
        ints["voice_mode"] = 0
    }

    private fun fill(msg: Schema.Msg, prefix: String) {
        for (f in msg.fields) when (f.kind) {
            Schema.Kind.FLOAT -> if (!f.optional) floats[prefix + f.name] = 0f
            Schema.Kind.VARINT -> ints[prefix + f.name] = 0
            Schema.Kind.MESSAGE -> fill(f.msg!!, prefix + f.name + ".")
        }
    }

    companion object {
        const val TEXT_HEADER_V1 = "nymphes-midi preset v1.0.0"
        const val TEXT_HEADER_V2 = "Blue and Pink Synth Editor Preset v2.0.0"

        fun fromProtobuf(data: ByteArray): Preset {
            val p = Preset()
            p.decode(Schema.preset, "", data, 0, data.size)
            return p
        }

        /** Reads a .txt preset file (v1.0.0 or v2.0.0). Unknown lines are ignored; missing values keep defaults. */
        fun fromText(text: String): Preset {
            val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            val header = lines.firstOrNull()?.split(',')?.first()?.trim()
            require(header == TEXT_HEADER_V1 || header == TEXT_HEADER_V2) { "Not a Nymphes preset file" }
            val p = Preset()
            for (line in lines.drop(1)) {
                val parts = line.split(',')
                if (parts.size != 2) continue
                val param = Params.byName[parts[0].trim()] ?: continue
                val s = parts[1].trim()
                if (s == "None") continue
                if (param.isFloat) {
                    val v = s.toDoubleOrNull() ?: continue
                    p.floats[param.path] = (v.coerceIn(0.0, 127.0) / 127.0).toFloat()
                } else {
                    val v = s.toDoubleOrNull()?.roundToInt() ?: continue
                    p.setInt(param, v)
                }
            }
            return p
        }

        /** Python's round(x, 1), which the desktop editor uses for values and files. */
        fun round1(x: Double): Double = BigDecimal(x).setScale(1, RoundingMode.HALF_EVEN).toDouble()

        /** The protobuf's voice_mode enum has 3 and 4 the other way round from CC 17 and the front panel. */
        private fun swapVoiceMode(v: Int) = when (v) {
            3 -> 4; 4 -> 3; else -> v
        }

        private fun writeVarint(out: ByteArrayOutputStream, value: Long) {
            var v = value
            while (true) {
                if ((v and 0x7FL.inv()) == 0L) {
                    out.write(v.toInt()); return
                }
                out.write(((v and 0x7F) or 0x80).toInt())
                v = v ushr 7
            }
        }
    }
}

/** A preset as the Nymphes sends or receives it over SysEx. */
class SysexPreset(val preset: Preset, val persistent: Boolean, val slot: Slot)

/** Nymphes SysEx: preset dumps and the dump request. Data here excludes the F0 / F7 framing bytes. */
object Sysex {
    private val HEADER = byteArrayOf(0x00, 0x21, 0x35, 0x00, 0x06)   // Dreadbox, device id, Nymphes

    /** Asks the Nymphes to send every saved preset slot (persistent dumps), one SysEx message each. */
    val DUMP_REQUEST: ByteArray = HEADER + byteArrayOf(0x02)

    /**
     * A preset message. Non-persistent: the Nymphes plays it now and stores nothing (slot is ignored; nymphes-osc
     * sends user A1). Persistent: written into [slot], overwriting it.
     */
    fun build(preset: Preset, persistent: Boolean, slot: Slot = Slot(false, 0, 1)): ByteArray {
        val pb = preset.toProtobuf()
        val crc = crc8(pb)
        val out = ByteArray(11 + pb.size * 2)
        HEADER.copyInto(out)
        out[5] = if (persistent) 1 else 0
        out[6] = if (slot.factory) 1 else 0
        out[7] = (slot.bank + 1).toByte()
        out[8] = slot.number.toByte()
        out[9] = (crc and 0x0F).toByte()
        out[10] = (crc ushr 4).toByte()
        for (i in pb.indices) {
            val b = pb[i].toInt() and 0xFF
            out[11 + 2 * i] = (b and 0x0F).toByte()
            out[12 + 2 * i] = (b ushr 4).toByte()
        }
        return out
    }

    /** Null if [data] is not a Nymphes preset message (or its CRC fails). */
    fun parse(data: ByteArray): SysexPreset? {
        var d = data
        if (d.isNotEmpty() && d[0] == 0xF0.toByte()) d = d.copyOfRange(1, d.size)
        if (d.isNotEmpty() && d[d.size - 1] == 0xF7.toByte()) d = d.copyOfRange(0, d.size - 1)
        if (d.size < 11 || d[0].toInt() != 0x00 || d[1].toInt() != 0x21 || d[2].toInt() != 0x35 || d[4].toInt() != 0x06)
            return null
        if ((d.size - 11) % 2 != 0) return null
        val pb = ByteArray((d.size - 11) / 2) { i -> ((d[11 + 2 * i].toInt() and 0x0F) or ((d[12 + 2 * i].toInt() and 0x0F) shl 4)).toByte() }
        val crc = crc8(pb)
        if ((crc and 0x0F) != d[9].toInt() || (crc ushr 4) != d[10].toInt()) return null
        val bank = d[7] - 1
        val num = d[8].toInt()
        if (bank !in 0..6 || num !in 1..7) return null
        val preset = try {
            Preset.fromProtobuf(pb)
        } catch (e: IllegalArgumentException) {
            return null
        }
        return SysexPreset(preset, d[5].toInt() == 1, Slot(d[6].toInt() != 0, bank, num))
    }

    /** Splits the contents of a .syx file into messages (without F0/F7). */
    fun splitFile(bytes: ByteArray): List<ByteArray> {
        val out = mutableListOf<ByteArray>()
        var start = -1
        for (i in bytes.indices) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0xF0) start = i + 1
            else if (b == 0xF7 && start >= 0) {
                out.add(bytes.copyOfRange(start, i)); start = -1
            }
        }
        return out
    }

    fun frame(data: ByteArray): ByteArray = byteArrayOf(0xF0.toByte()) + data + byteArrayOf(0xF7.toByte())

    /** CRC-8, polynomial 0x31, initial 0, no reflection (as nymphes-osc's table). */
    fun crc8(data: ByteArray): Int {
        var crc = 0
        for (b in data) {
            crc = crc xor (b.toInt() and 0xFF)
            for (i in 0 until 8) crc = if ((crc and 0x80) != 0) ((crc shl 1) xor 0x31) and 0xFF else (crc shl 1) and 0xFF
        }
        return crc
    }
}
