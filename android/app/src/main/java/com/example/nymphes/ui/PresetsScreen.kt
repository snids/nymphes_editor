package com.example.nymphes.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nymphes.Editor
import com.example.nymphes.nymphes.Preset
import com.example.nymphes.nymphes.Slot
import com.example.nymphes.nymphes.Sysex
import com.example.nymphes.nymphes.SysexPreset

/** What a picked file turned out to hold. */
private sealed class Loaded {
    class One(val preset: Preset, val name: String) : Loaded()
    class Many(val presets: List<SysexPreset>, val name: String) : Loaded()
    class Failed(val message: String) : Loaded()
}

private fun readFile(ctx: Context, uri: Uri): Loaded {
    val name = displayName(ctx, uri) ?: "file"
    val bytes = try {
        ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return Loaded.Failed("Could not read $name")
    } catch (e: Exception) {
        return Loaded.Failed("Could not read $name: ${e.message}")
    }
    if (bytes.isNotEmpty() && bytes[0] == 0xF0.toByte()) {
        val presets = Sysex.splitFile(bytes).mapNotNull { Sysex.parse(it) }
        return when (presets.size) {
            0 -> Loaded.Failed("$name holds no Nymphes presets")
            1 -> Loaded.One(presets[0].preset, name)
            else -> Loaded.Many(presets, name)
        }
    }
    return try {
        Loaded.One(Preset.fromText(String(bytes, Charsets.UTF_8)), name)
    } catch (e: Exception) {
        Loaded.Failed("$name is not a Nymphes preset (.txt or .syx)")
    }
}

private fun displayName(ctx: Context, uri: Uri): String? = try {
    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
} catch (_: Exception) {
    null
}

private fun writeFile(ctx: Context, uri: Uri, bytes: ByteArray): Boolean = try {
    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } != null
} catch (_: Exception) {
    false
}

/** The 98 slots of the Nymphes, and files. Tap a slot to recall it. */
@Composable
fun PresetsScreen(editor: Editor, modifier: Modifier, close: () -> Unit) {
    val ctx = LocalContext.current
    var factory by remember { mutableStateOf(editor.slot?.factory ?: false) }
    var loaded by remember { mutableStateOf<Loaded?>(null) }

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val l = readFile(ctx, uri)
            if (l is Loaded.One) {
                editor.loadPreset(l.preset, l.name); close()
            } else loaded = l
        }
    }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && !writeFile(ctx, uri, editor.backupSyx())) loaded = Loaded.Failed("Could not write the backup")
    }

    Row(modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionBox("NYMPHES PRESET SLOTS", Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Segmented(listOf("USER", "FACTORY"), if (factory) 1 else 0, Modifier.width(320.dp)) { factory = it == 1 }
                SlotGrid(editor, factory, Modifier.weight(1f), highlight = editor.slot) { editor.recall(it); close() }
                Text(
                    if (editor.connected == null) "Not connected: tapping a slot shows its last read values, if any."
                    else "Tap a slot to load it on the Nymphes. A dot marks slots read from the Nymphes (${editor.slots.size}/98).",
                    color = Dim, fontSize = 12.sp,
                )
            }
        }
        SectionBox("FILES & MORE", Modifier.width(260.dp).fillMaxHeight()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("OPEN FILE (.txt / .syx)", Modifier.fillMaxWidth()) { open.launch(arrayOf("*/*")) }
                Btn("READ SLOTS FROM NYMPHES", Modifier.fillMaxWidth(), enabled = editor.connected != null) { editor.requestDump() }
                Btn("BACK UP SLOTS (.syx)", Modifier.fillMaxWidth(), enabled = editor.slots.isNotEmpty()) {
                    backup.launch("nymphes-backup.syx")
                }
                Btn("INIT PRESET", Modifier.fillMaxWidth()) { editor.initPreset(); close() }
                Spacer(Modifier.height(8.dp))
                Text(
                    ".txt files are the desktop Blue and Pink Synth Editor's format and load in either app. " +
                        "A .syx file with several presets lets you pick one, or write them all back to their slots.",
                    color = Dim, fontSize = 12.sp,
                )
            }
        }
    }

    when (val l = loaded) {
        is Loaded.Failed -> AlertDialog(
            onDismissRequest = { loaded = null },
            title = { Text("Can't open") }, text = { Text(l.message) },
            confirmButton = { TextButton(onClick = { loaded = null }) { Text("OK") } },
        )
        is Loaded.Many -> SyxPicker(editor, l, onDismiss = { loaded = null }) { loaded = null; close() }
        else -> {}
    }
}

/** 7 banks × 7 presets. */
@Composable
fun SlotGrid(editor: Editor, factory: Boolean, modifier: Modifier, highlight: Slot?, onPick: (Slot) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        for (bank in 0 until 7) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (num in 1..7) {
                    val s = Slot(factory, bank, num)
                    val here = s == highlight
                    val shape = RoundedCornerShape(6.dp)
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(shape).background(if (here) Blue else Field)
                            .border(1.dp, if (here) Blue else Edge, shape).clickable { onPick(s) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(s.short, color = if (here) Bg else Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        if (editor.slots.containsKey(s))
                            Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(6.dp).clip(CircleShape).background(if (here) Bg else Pink))
                    }
                }
            }
        }
    }
}

/** A .syx with several presets: load one, or write all to their slots. */
@Composable
private fun SyxPicker(editor: Editor, l: Loaded.Many, onDismiss: () -> Unit, done: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${l.name}: ${l.presets.size} presets") },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(l.presets) { sp ->
                    Row(
                        Modifier.fillMaxWidth().clickable { editor.loadPreset(sp.preset.copy(), "${l.name} · ${sp.slot.label}"); done() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(sp.slot.label, color = Text, modifier = Modifier.weight(1f))
                        Text("LOAD", color = Blue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = editor.connected != null, onClick = { confirm = true }) { Text("Write all to their slots", color = Danger) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
    if (confirm) Confirm(
        "Overwrite ${l.presets.size} slots?",
        "Each preset in the file is written to the slot it came from, replacing what is there on the Nymphes.",
        "Write", danger = true, onDismiss = { confirm = false },
    ) {
        editor.restoreSlots(l.presets.map { it.slot to it.preset })
        done()
    }
}

/** Save the current values to a slot of the Nymphes, or to a file. */
@Composable
fun SaveDialog(editor: Editor, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var factory by remember { mutableStateOf(editor.slot?.factory ?: false) }
    var target by remember { mutableStateOf<Slot?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val saveTxt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            if (writeFile(ctx, uri, editor.preset.toText().toByteArray())) {
                editor.savedToFile(displayName(ctx, uri) ?: "file"); onDismiss()
            } else error = "Could not write the file"
        }
    }
    val saveSyx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            if (writeFile(ctx, uri, Sysex.frame(Sysex.build(editor.preset, persistent = false)))) onDismiss()
            else error = "Could not write the file"
        }
    }
    val baseName = (editor.slot?.label ?: editor.sourceName ?: "preset").substringBeforeLast('.').replace(' ', '_')

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save") },
        text = {
            Column(Modifier.width(520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("To a slot on the Nymphes", color = Dim, fontSize = 13.sp)
                Segmented(listOf("USER", "FACTORY"), if (factory) 1 else 0, Modifier.width(260.dp)) { factory = it == 1 }
                SlotGrid(editor, factory, Modifier.height(260.dp), highlight = target) { target = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("SAVE AS TEXT FILE (.txt)") { saveTxt.launch("$baseName.txt") }
                    Btn("EXPORT SYSEX (.syx)") { saveSyx.launch("$baseName.syx") }
                }
                error?.let { Text(it, color = Danger) }
            }
        },
        confirmButton = {
            val t = target
            TextButton(enabled = t != null && editor.connected != null, onClick = { if (t != null) { editor.saveToSlot(t); onDismiss() } }) {
                Text(if (t == null) "Pick a slot" else "Overwrite ${t.label}", color = if (t == null) Dim else Danger)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
