package com.example.nymphes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nymphes.BuildConfig
import com.example.nymphes.Editor

@Composable
fun SettingsScreen(editor: Editor, modifier: Modifier) {
    Row(modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionBox("MIDI", Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Label("NYMPHES MIDI CHANNEL")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("−", small = true, enabled = editor.channel > 1) { editor.updateChannel(editor.channel - 1) }
                    Text("${editor.channel}", color = Text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(40.dp))
                    Btn("+", small = true, enabled = editor.channel < 16) { editor.updateChannel(editor.channel + 1) }
                }
                Label("DEVICE")
                Btn(
                    "CONNECT THE NYMPHES AUTOMATICALLY", on = editor.autoConnect, small = true,
                ) { editor.updateAutoConnect(!editor.autoConnect) }
                if (!editor.midiAvailable) Text("This device has no MIDI support.", color = Danger)
                if (editor.devices.isEmpty()) Text("No MIDI devices. Connect the Nymphes with a USB cable (this tablet acts as USB host).", color = Dim, fontSize = 13.sp)
                for (d in editor.devices) {
                    val here = editor.connected?.id == d.id
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(d.name, color = Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (here) Btn("DISCONNECT", small = true) { editor.disconnect() }
                        else Btn("CONNECT", small = true, enabled = d.canSend) { editor.connect(d) }
                    }
                }
                Label("NYMPHES")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("READ SLOTS FROM NYMPHES", small = true, enabled = editor.connected != null) { editor.requestDump() }
                    Btn("SEND EDITOR VALUES TO NYMPHES", small = true, enabled = editor.connected != null) { editor.sendCurrent() }
                }
            }
        }
        SectionBox("MIDI MONITOR", Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn(if (editor.monitorOn) "ON" else "OFF", on = editor.monitorOn, small = true) { editor.monitorOn = !editor.monitorOn }
                    Btn("CLEAR", small = true) { editor.clearMonitor() }
                    Btn("RAW", on = editor.monitorRaw, small = true) { editor.monitorRaw = !editor.monitorRaw }
                }
                Text(
                    "Received from the device: ${editor.bytesIn} bytes",
                    color = if (editor.connected != null && editor.bytesIn == 0) Warn else Text, fontSize = 13.sp,
                )
                Text("→ sent to the Nymphes   ← received from it", color = Dim, fontSize = 12.sp)
                val list = rememberLazyListState()
                LaunchedEffect(editor.monitor.size) { if (editor.monitor.isNotEmpty()) list.scrollToItem(editor.monitor.size - 1) }
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list) {
                    items(editor.monitor) { line ->
                        Text(line, color = if ("→" in line) Blue else Text, fontSize = 12.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                    }
                }
            }
        }
        SectionBox("NYMPHES SETUP", Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (line in listOf(
                    "• Firmware v2.1 on the Nymphes.",
                    "• MIDI CC IN and OUT both ON.",
                    "• MIDI Program Change IN and OUT both ON.",
                    "• The Nymphes' MIDI channel matches the one set here.",
                    "• Connect with a USB cable; the tablet powers the USB link as host (use a USB-C OTG adapter if needed).",
                )) Text(line, color = Text, fontSize = 14.sp)
                Label("HOW EDITS ARE SENT")
                Text(
                    "Whole-number changes go out as MIDI CC, like turning a knob. In FINE mode values move in 0.1 steps " +
                        "and the whole preset is sent as SysEx, which gives the Nymphes its full resolution. Chord notes " +
                        "have no CC and are always sent as SysEx. Nothing is stored on the Nymphes until you SAVE to a slot.",
                    color = Dim, fontSize = 13.sp,
                )
                Label("ABOUT")
                Text(
                    "Nymphes Editor ${BuildConfig.VERSION_NAME}. An Android port of Blue and Pink Synth Editor and " +
                        "nymphes-osc by Scott Lumsden (MIT licence). Dreadbox and Nymphes are trademarks of Dreadbox; " +
                        "this app is not affiliated with Dreadbox.",
                    color = Dim, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
    }
}
