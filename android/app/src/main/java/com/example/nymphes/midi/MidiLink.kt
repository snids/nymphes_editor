package com.example.nymphes.midi

import android.content.Context
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import android.util.Log

/** A MIDI device as the settings list shows it. */
data class MidiDev(val id: Int, val name: String, val canSend: Boolean, val canReceive: Boolean, val info: MidiDeviceInfo)

/**
 * The connection to the Nymphes through android.media.midi (USB MIDI needs no permission dialog). Keeps the list
 * of devices up to date and opens one of them. Every callback runs on the main thread.
 */
class MidiLink(context: Context, private val listener: Listener) {
    interface Listener {
        fun onDevicesChanged(devices: List<MidiDev>)
        fun onConnected(dev: MidiDev)
        fun onDisconnected(dev: MidiDev?, reason: String?)
        fun onMessage(msg: MidiMsg)
        /** Raw bytes as they arrived from the device, before parsing (for the monitor). */
        fun onRaw(bytes: ByteArray)
    }

    private val main = Handler(Looper.getMainLooper())
    private val manager: MidiManager? = context.getSystemService(MidiManager::class.java)

    var devices: List<MidiDev> = emptyList(); private set
    var current: MidiDev? = null; private set

    private var device: MidiDevice? = null
    private var input: MidiInputPort? = null      // we send into it
    private var output: MidiOutputPort? = null    // we receive from it
    private var opening: Int? = null
    private val parser = MidiParser { msg -> main.post { listener.onMessage(msg) } }

    private val receiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            // Binder thread. The parser keeps state, so keep it on this one thread; it posts results to main.
            val raw = msg.copyOfRange(offset, offset + count)
            main.post { listener.onRaw(raw) }
            synchronized(parser) { parser.feed(msg, offset, count) }
        }
    }

    private val callback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) = refresh()
        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            if (current?.id == device.id || opening == device.id) close("unplugged")
            refresh()
        }

        override fun onDeviceStatusChanged(status: android.media.midi.MidiDeviceStatus) {}
    }

    val available: Boolean get() = manager != null

    fun start() {
        val m = manager ?: return
        m.registerDeviceCallback(MidiManager.TRANSPORT_MIDI_BYTE_STREAM, { main.post(it) }, callback)
        refresh()
    }

    fun stop() {
        manager?.unregisterDeviceCallback(callback)
        close(null)
    }

    private fun refresh() {
        val m = manager ?: return
        devices = m.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
            .map { info ->
                val p = info.properties
                val name = p.getString(MidiDeviceInfo.PROPERTY_NAME)
                    ?: p.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                    ?: "MIDI device ${info.id}"
                MidiDev(info.id, name, info.inputPortCount > 0, info.outputPortCount > 0, info)
            }
            .sortedBy { it.name.lowercase() }
        listener.onDevicesChanged(devices)
    }

    fun connect(dev: MidiDev) {
        val m = manager ?: return
        if (current?.id == dev.id || opening == dev.id) return
        close(null)
        opening = dev.id
        m.openDevice(dev.info, { d ->
            if (opening != dev.id) {
                d?.close(); return@openDevice
            }
            opening = null
            if (d == null) {
                listener.onDisconnected(dev, "could not open ${dev.name}"); return@openDevice
            }
            device = d
            input = if (dev.canSend) d.openInputPort(0) else null
            output = if (dev.canReceive) d.openOutputPort(0) else null
            output?.connect(receiver)
            if (input == null) {
                close("${dev.name} has no MIDI input"); return@openDevice
            }
            current = dev
            listener.onConnected(dev)
        }, main)
    }

    fun disconnect() = close(null)

    private fun close(reason: String?) {
        val was = current
        opening = null
        try {
            output?.disconnect(receiver)
            output?.close()
            input?.close()
            device?.close()
        } catch (e: Exception) {
            Log.w(TAG, "close", e)
        }
        output = null; input = null; device = null; current = null
        if (was != null || reason != null) listener.onDisconnected(was, reason)
    }

    /** Sends raw MIDI bytes, split into pieces the port accepts (a preset SysEx is ~2.5 kB). */
    fun send(bytes: ByteArray) {
        val port = input ?: return
        val chunk = port.maxMessageSize.coerceIn(3, 512)
        try {
            var off = 0
            while (off < bytes.size) {
                val n = minOf(chunk, bytes.size - off)
                port.send(bytes, off, n)
                off += n
            }
        } catch (e: Exception) {
            Log.w(TAG, "send", e)
            close("send failed: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "MidiLink"
    }
}
