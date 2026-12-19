package com.example.nymphes

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.nymphes.midi.MidiDev
import com.example.nymphes.midi.MidiLink
import com.example.nymphes.midi.MidiMsg
import com.example.nymphes.midi.MidiParser
import com.example.nymphes.nymphes.ModSource
import com.example.nymphes.nymphes.Param
import com.example.nymphes.nymphes.Params
import com.example.nymphes.nymphes.Preset
import com.example.nymphes.nymphes.Slot
import com.example.nymphes.nymphes.Sysex

/**
 * Everything the screens show and do. Lives for the whole process (see [App]); main thread only.
 *
 * How values reach the Nymphes (as nymphes-osc does it):
 * - a whole-number change of a parameter with a CC goes out as that CC (mod matrix amounts: CC 30 selects the mod
 *   source first);
 * - a fine (0.1) change, or a parameter without a CC (chord notes), sends the whole preset as a non-persistent
 *   SysEx, at most every 100 ms;
 * - recalling a slot sends bank select (0 user / 1 factory) and program change; the Nymphes answers with the
 *   preset as non-persistent SysEx, which replaces the editor's values;
 * - saving to a slot sends the preset as persistent SysEx for that slot.
 */
class Editor(private val ctx: Context) : MidiLink.Listener {
    private val main = Handler(Looper.getMainLooper())
    private val link = MidiLink(ctx, this)

    // ------------------------------------------------------------------ state the UI reads

    /** The values being edited. Mutated in place; [version] changes with every change, so read it to recompose. */
    var preset: Preset = Preset(); private set
    var version by mutableIntStateOf(0); private set

    var devices by mutableStateOf<List<MidiDev>>(emptyList()); private set
    var connected by mutableStateOf<MidiDev?>(null); private set
    var channel by mutableIntStateOf(Prefs.channel(ctx)); private set
    var autoConnect by mutableStateOf(Prefs.autoConnect(ctx)); private set

    /** Which value the grid cells edit: the parameter itself (null) or its amount from a mod source. */
    var modView by mutableStateOf<ModSource?>(null)
    var fine by mutableStateOf(false)

    /** Where the current values came from: a slot, a file name, or null (none yet / init). */
    var slot by mutableStateOf<Slot?>(null); private set
    var sourceName by mutableStateOf(Prefs.sourceName(ctx)); private set
    var unsaved by mutableStateOf(Prefs.unsaved(ctx)); private set

    /** Presets read from the Nymphes' slots by a dump. */
    val slots = mutableStateMapOf<Slot, Preset>()
    var dumpCount by mutableIntStateOf(0); private set

    var status by mutableStateOf("Connect the Nymphes over USB"); private set

    var modWheel by mutableIntStateOf(0); private set
    var aftertouch by mutableIntStateOf(0); private set
    var sustain by mutableStateOf(false); private set

    // ------------------------------------------------------------------ internal

    /** The mod source the Nymphes has selected (CC 30), to tell which mod amount an incoming CC sets. */
    private var nymphesModSource = ModSource.LFO2
    private var factoryBank = false              // from the last CC 0 the Nymphes sent
    private var ignoreCcUntil = 0L
    private var snapshotPending = false
    private var lastSnapshot = 0L

    init {
        Prefs.preset(ctx)?.let { text ->
            try {
                preset = Preset.fromText(text)
            } catch (_: Exception) {
            }
        }
        Prefs.slot(ctx)?.let { slot = Slot.fromIndex(it) }
    }

    fun start() = link.start()
    fun stop() = link.stop()

    val midiAvailable get() = link.available

    // ------------------------------------------------------------------ editing

    fun value(p: Param): Double = preset.value(p)
    fun int(p: Param): Int = preset.int(p)
    fun value(name: String) = preset.value(Params[name])
    fun int(name: String) = preset.int(Params[name])

    /** A whole-number change: sent as a CC when the parameter has one. */
    fun setInt(p: Param, v: Int) {
        val value = v.coerceIn(p.min, p.max)
        if (!preset.setInt(p, value)) return
        changed("${p.name}: ${preset.value(p).fmt(p)}")
        val cc = p.cc
        if (cc == null) {
            snapshot(); return
        }
        val ccValue = if (p.name == Params.LEGATO) (if (value != 0) 127 else 0) else value
        val select = p.mod?.let { cc(30, it.cc30) } ?: ByteArray(0)
        send(select + cc(cc, ccValue))
    }

    /** A fine change (0.1 steps): sent as a whole-preset SysEx. */
    fun setFine(p: Param, v127: Double) {
        if (!p.isFloat) {
            setInt(p, Math.round(v127).toInt()); return
        }
        if (!preset.setFloat(p, v127)) return
        changed("${p.name}: ${preset.value(p).fmt(p)}")
        snapshot()
    }

    fun setVoiceMode(i: Int) = setInt(Params[Params.VOICE_MODE], i)
    fun setLegato(on: Boolean) = setInt(Params[Params.LEGATO], if (on) 1 else 0)

    /** Plays chord n (0..7) by moving the chord selector (CC 16) into its range. */
    fun activateChord(n: Int) = setInt(Params[Params.CHORD], Params.chordCcValue[n])

    /** The 5 notes of chord n (semitones from the played note). */
    fun chordNotes(n: Int): List<Int> = (1..5).map { preset.int(Params["chord_$n.semi_$it.value"]) }

    /** Sets the 5 notes of chord n; goes to the Nymphes as one preset SysEx. */
    fun setChordNotes(n: Int, notes: List<Int>) {
        notes.take(5).forEachIndexed { i, v -> setInt(Params["chord_$n.semi_${i + 1}.value"], v) }
    }

    /**
     * Adds or removes a note of chord n, as the keyboard does: a note already in the chord is removed (set to 0,
     * the played note, i.e. an empty slot); a new note goes into the first empty slot. False if the chord is full.
     */
    fun toggleChordNote(n: Int, semi: Int): Boolean {
        if (semi == 0) return true
        val notes = chordNotes(n).toMutableList()
        if (semi in notes) {
            for (i in notes.indices) if (notes[i] == semi) notes[i] = 0
        } else {
            val free = notes.indexOf(0)
            if (free < 0) {
                status = "Chord ${n + 1} is full (5 notes): tap a lit key to remove one first"
                return false
            }
            notes[free] = semi
        }
        setChordNotes(n, notes)
        return true
    }

    /** Copied chord notes, for paste. */
    var chordClipboard by mutableStateOf<List<Int>?>(null)

    /** Named sets of all 8 chords, kept in the app. */
    var chordSets by mutableStateOf(Prefs.chordSets(ctx)); private set

    fun saveChordSet(name: String) {
        val set = ChordSet(name, (0 until 8).map { chordNotes(it) })
        chordSets = (chordSets.filter { it.name != name } + set).sortedBy { it.name.lowercase() }
        Prefs.setChordSets(ctx, chordSets)
        status = "Saved chord set \"$name\""
    }

    fun applyChordSet(set: ChordSet) {
        set.chords.forEachIndexed { n, notes -> setChordNotes(n, notes) }
        status = "Applied chord set \"${set.name}\""
    }

    fun deleteChordSet(set: ChordSet) {
        chordSets = chordSets.filter { it.name != set.name }
        Prefs.setChordSets(ctx, chordSets)
    }

    fun sendModWheel(v: Int) {
        modWheel = v.coerceIn(0, 127); send(cc(1, modWheel))
    }

    fun sendAftertouch(v: Int) {
        aftertouch = v.coerceIn(0, 127)
        send(byteArrayOf((0xD0 or (channel - 1)).toByte(), aftertouch.toByte()))
    }

    fun sendSustain(on: Boolean) {
        sustain = on
        send(cc(64, if (on) 127 else 0))   // the Nymphes wants 127, not the 1 its manual mentions
    }

    private fun changed(msg: String) {
        version++
        status = msg
        if (!unsaved) {
            unsaved = true; Prefs.setUnsaved(ctx, true)
        }
        persistSoon()
    }

    // ------------------------------------------------------------------ presets

    /** Asks the Nymphes to load a slot; its values arrive by SysEx. */
    fun recall(s: Slot) {
        slot = s
        sourceName = null
        Prefs.setSlot(ctx, s.index); Prefs.setSourceName(ctx, null)
        markUnsaved(false)
        if (connected == null) {
            // Offline: show what the last dump read, if anything.
            slots[s]?.let { replacePreset(it.copy()) }
            status = "${s.label} (not connected)"
            return
        }
        status = "Loading ${s.label}…"
        send(cc(0, if (s.factory) 1 else 0) + byteArrayOf((0xC0 or (channel - 1)).toByte(), s.program.toByte()))
    }

    fun recallNext(step: Int) = recall(Slot.fromIndex((slot?.index ?: -step) + step))

    /** Reloads the current slot, dropping changes. */
    fun revert() {
        slot?.let { recall(it) }
    }

    /** Overwrites a slot of the Nymphes with the current values. */
    fun saveToSlot(s: Slot) {
        if (connected == null) {
            status = "Not connected: nothing saved"; return
        }
        send(Sysex.frame(Sysex.build(preset, persistent = true, slot = s)))
        slots[s] = preset.copy()
        slot = s
        sourceName = null
        Prefs.setSlot(ctx, s.index); Prefs.setSourceName(ctx, null)
        markUnsaved(false)
        status = "Saved to ${s.label}"
    }

    /** Loads values from a file (or a preset read from a .syx file) and plays them on the Nymphes. */
    fun loadPreset(p: Preset, name: String) {
        replacePreset(p)
        slot = null
        sourceName = name
        Prefs.setSlot(ctx, null); Prefs.setSourceName(ctx, name)
        markUnsaved(false)
        sendCurrent()
        status = "Loaded $name"
    }

    fun initPreset() = loadPreset(Preset(), "INIT")

    /** Notes a save to file. */
    fun savedToFile(name: String) {
        sourceName = name
        slot = null
        Prefs.setSlot(ctx, null); Prefs.setSourceName(ctx, name)
        markUnsaved(false)
        status = "Saved $name"
    }

    /** Sends the editor's values to the Nymphes now (non-persistent SysEx). */
    fun sendCurrent() {
        if (connected == null) return
        send(Sysex.frame(Sysex.build(preset, persistent = false)))
        lastSnapshot = SystemClock.uptimeMillis()
    }

    fun requestDump() {
        if (connected == null) {
            status = "Not connected"; return
        }
        dumpCount = 0
        status = "Reading presets from the Nymphes…"
        send(Sysex.frame(Sysex.DUMP_REQUEST))
    }

    /** A .syx file of every slot read so far, as persistent presets: loading it into the Nymphes restores them. */
    fun backupSyx(): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        for (s in Slot.all) slots[s]?.let { out.write(Sysex.frame(Sysex.build(it, true, s))) }
        return out.toByteArray()
    }

    /** Writes presets from a .syx file into their slots on the Nymphes. */
    fun restoreSlots(presets: List<Pair<Slot, Preset>>) {
        if (connected == null) {
            status = "Not connected: nothing written"; return
        }
        presets.forEachIndexed { i, (s, p) ->
            // Space the messages out a little; the Nymphes has to write each one to flash.
            main.postDelayed({
                send(Sysex.frame(Sysex.build(p, true, s)))
                slots[s] = p.copy()
            }, i * 150L)
        }
        status = "Writing ${presets.size} presets to the Nymphes…"
    }

    private fun markUnsaved(v: Boolean) {
        unsaved = v; Prefs.setUnsaved(ctx, v); persistSoon()
    }

    private fun replacePreset(p: Preset) {
        preset = p
        version++
        persistSoon()
    }

    // ------------------------------------------------------------------ settings

    fun updateChannel(c: Int) {
        channel = c.coerceIn(1, 16); Prefs.setChannel(ctx, channel)
    }

    fun updateAutoConnect(v: Boolean) {
        autoConnect = v; Prefs.setAutoConnect(ctx, v)
        if (v) autoConnectNow()
    }

    fun connect(d: MidiDev) {
        Prefs.setDevice(ctx, d.name)
        link.connect(d)
    }

    fun disconnect() {
        Prefs.setDevice(ctx, null)
        link.disconnect()
    }

    private fun autoConnectNow() {
        if (connected != null) return
        val wanted = Prefs.device(ctx)
        val d = devices.firstOrNull { wanted != null && it.name == wanted && it.canSend }
            ?: if (autoConnect) devices.firstOrNull { it.canSend && it.name.contains("nymphes", ignoreCase = true) } else null
        d?.let { link.connect(it) }
    }

    // ------------------------------------------------------------------ MIDI out

    private fun cc(cc: Int, v: Int) = byteArrayOf((0xB0 or (channel - 1)).toByte(), cc.toByte(), v.toByte())

    private fun send(bytes: ByteArray) {
        if (connected == null) return
        if (monitorOn) outParser.feed(bytes)
        link.send(bytes)
    }

    // ------------------------------------------------------------------ MIDI monitor

    /** Recent MIDI messages, newest last ("→" sent to the Nymphes, "←" received). */
    val monitor = mutableStateListOf<String>()
    var monitorOn by mutableStateOf(true)
    private val outParser = MidiParser { log("→", it) }
    private var monitorStart = SystemClock.uptimeMillis()

    /** Also list raw received bytes, before parsing. */
    var monitorRaw by mutableStateOf(false)
    /** Bytes received from the device since connecting (or CLEAR). */
    var bytesIn by mutableIntStateOf(0); private set

    fun clearMonitor() {
        monitor.clear(); monitorStart = SystemClock.uptimeMillis(); bytesIn = 0
    }

    override fun onRaw(bytes: ByteArray) {
        bytesIn += bytes.size
        if (monitorOn && monitorRaw) {
            val t = (SystemClock.uptimeMillis() - monitorStart) / 1000.0
            val hex = bytes.take(24).joinToString(" ") { String.format("%02X", it) } + if (bytes.size > 24) " …" else ""
            monitor.add(String.format(java.util.Locale.US, "%6.1f ← raw %d: %s", t, bytes.size, hex))
            if (monitor.size > 300) monitor.removeRange(0, monitor.size - 300)
        }
    }

    private fun log(dir: String, msg: MidiMsg) {
        val t = (SystemClock.uptimeMillis() - monitorStart) / 1000.0
        monitor.add(String.format(java.util.Locale.US, "%6.1f %s %s", t, dir, describe(msg)))
        if (monitor.size > 300) monitor.removeRange(0, monitor.size - 300)
    }

    private fun describe(msg: MidiMsg): String = when (msg) {
        is MidiMsg.Cc -> {
            val name = when (msg.cc) {
                0 -> if (msg.value == 1) "factory bank" else if (msg.value == 0) "user bank" else "bank ?"
                1 -> "mod wheel"
                30 -> "mod source ${ModSource.fromCc30(msg.value)?.label ?: "?"}"
                64 -> "sustain"
                else -> Params.byCc[msg.cc]?.let { ps -> if (ps.size == 1) ps[0].name else ps[0].base + ".<mod>" } ?: "?"
            }
            "ch${msg.channel + 1} CC${msg.cc}=${msg.value} $name"
        }
        is MidiMsg.Program -> "ch${msg.channel + 1} PROGRAM ${msg.program}" +
            (if (msg.program < 49) " = ${Slot.BANKS[msg.program / 7]}${msg.program % 7 + 1}" else " (out of range)")
        is MidiMsg.SysEx -> {
            val sp = Sysex.parse(msg.data)
            when {
                sp != null -> "SYSEX preset, ${if (sp.persistent) "persistent ${sp.slot.label}" else "non-persistent (plays now)"}, ${msg.data.size + 2} bytes"
                msg.data.contentEquals(Sysex.DUMP_REQUEST) -> "SYSEX dump request"
                else -> "SYSEX ${msg.data.size + 2} bytes (not a Nymphes preset)"
            }
        }
        is MidiMsg.Other -> "ch${(msg.bytes[0].toInt() and 0x0F) + 1}  " + msg.bytes.joinToString(" ") { String.format("%02X", it) }
    }

    /** Sends the whole preset soon, at most every 100 ms. */
    private fun snapshot() {
        if (snapshotPending) return
        snapshotPending = true
        val wait = (lastSnapshot + 100 - SystemClock.uptimeMillis()).coerceAtLeast(0)
        main.postDelayed({
            snapshotPending = false
            sendCurrent()
        }, wait)
    }

    private var persistPending = false
    private fun persistSoon() {
        if (persistPending) return
        persistPending = true
        main.postDelayed({
            persistPending = false
            Prefs.setPreset(ctx, preset.toText())
        }, 1000)
    }

    // ------------------------------------------------------------------ MidiLink.Listener

    override fun onDevicesChanged(devices: List<MidiDev>) {
        this.devices = devices
        autoConnectNow()
    }

    override fun onConnected(dev: MidiDev) {
        connected = dev
        bytesIn = 0
        slots.clear()
        status = "Connected to ${dev.name}"
        // Give the Nymphes a moment, then read its saved presets for the browser.
        main.postDelayed({ if (connected?.id == dev.id) requestDump() }, 800)
    }

    override fun onDisconnected(dev: MidiDev?, reason: String?) {
        connected = null
        status = if (reason != null) "Disconnected: $reason" else "Disconnected"
    }

    override fun onMessage(msg: MidiMsg) {
        if (monitorOn) log("←", msg)
        when (msg) {
            is MidiMsg.SysEx -> onSysex(msg.data)
            is MidiMsg.Program -> if (msg.channel == channel - 1 && msg.program < 49) {
                val s = Slot.fromProgram(factoryBank, msg.program)
                slot = s
                sourceName = null
                Prefs.setSlot(ctx, s.index); Prefs.setSourceName(ctx, null)
                markUnsaved(false)
                status = "Nymphes loaded ${s.label}"   // its values follow as SysEx
            }
            is MidiMsg.Cc -> if (msg.channel == channel - 1) onCc(msg.cc, msg.value)
            is MidiMsg.Other -> {}
        }
    }

    private fun onSysex(data: ByteArray) {
        val sp = Sysex.parse(data) ?: return
        if (sp.persistent) {
            // A slot, from a dump: doesn't change the sound.
            slots[sp.slot] = sp.preset
            dumpCount++
            status = "Read ${slots.size} presets from the Nymphes"
        } else {
            // The sound the Nymphes is playing now, e.g. after a preset change on its panel.
            replacePreset(sp.preset)
            markUnsaved(false)
            // The SysEx carries finer values than the CCs that follow it, so drop those for a moment.
            ignoreCcUntil = SystemClock.uptimeMillis() + 500
            status = slot?.let { "${it.label} loaded" } ?: "Preset received from the Nymphes"
        }
    }

    private fun onCc(cc: Int, v: Int) {
        when (cc) {
            0 -> factoryBank = v == 1
            30 -> ModSource.fromCc30(v)?.let { nymphesModSource = it }
            1 -> modWheel = v
            64 -> sustain = v >= 64
            else -> {
                if (SystemClock.uptimeMillis() < ignoreCcUntil) return
                val params = Params.byCc[cc] ?: return
                val p = if (params.size == 1) params[0] else params.firstOrNull { it.mod == nymphesModSource } ?: return
                val value = if (p.name == Params.LEGATO) (if (v >= 64) 1 else 0) else v
                if (value < p.min || value > p.max) return
                if (preset.setInt(p, value)) changed("${p.name}: ${preset.value(p).fmt(p)}  (from Nymphes)")
            }
        }
    }
}

/** A value as the UI shows it: floats with one decimal in fine mode, otherwise whole numbers. */
fun Double.fmt(p: Param, fine: Boolean = true): String =
    if (p.isFloat && fine) String.format(java.util.Locale.US, "%.1f", this)
    else Math.round(this).toString()
