package com.example.nymphes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nymphes.ChordSet
import com.example.nymphes.Editor
import com.example.nymphes.nymphes.Chords
import com.example.nymphes.nymphes.Params

/**
 * The 8 chords of the preset. Each has 5 notes, in semitones from the key played. The CHD control (CC 16) picks
 * which chord plays; ACTIVATE moves it into that chord's range. Chord notes have no CC, so every edit goes to the
 * Nymphes as a preset SysEx (and is stored only when the preset is saved).
 */
@Composable
fun ChordsScreen(editor: Editor, modifier: Modifier) {
    @Suppress("UNUSED_VARIABLE") val v = editor.version
    var selected by remember { mutableIntStateOf(Params.chordForCc(editor.int(Params.CHORD))) }
    val playing = Params.chordForCc(editor.int(Params.CHORD))
    Row(modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.width(300.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionBox("CHORDS", Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (n in 0 until 8) ChordRow(editor, n, n == selected, n == playing) { selected = n }
                }
            }
            ChordSets(editor, Modifier.weight(1f).fillMaxWidth())
        }
        ChordDetail(editor, selected, selected == playing, Modifier.weight(1f).fillMaxHeight())
    }
}

private fun describe(notes: List<Int>): String = Chords.name(notes) ?: "Custom"

@Composable
private fun ChordRow(editor: Editor, n: Int, selected: Boolean, playing: Boolean, onSelect: () -> Unit) {
    val notes = editor.chordNotes(n)
    val shape = RoundedCornerShape(6.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (selected) Edge else Field)
            .border(1.dp, if (selected) Blue else Edge, shape).clickable(onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("$n  ${describe(notes)}", color = if (playing) Pink else Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(notes.joinToString(" ") { if (it > 0) "+$it" else "$it" }, color = Dim, fontSize = 11.sp, maxLines = 1)
        }
        Btn(if (playing) "PLAYING" else "PLAY", on = playing, color = Pink, small = true) { editor.activateChord(n) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordDetail(editor: Editor, n: Int, playing: Boolean, modifier: Modifier) {
    val notes = editor.chordNotes(n)
    var slot by remember(n) { mutableIntStateOf(0) }
    var octaves by remember { mutableStateOf(true) }
    var typing by remember { mutableStateOf<Int?>(null) }

    SectionBox("CHORD $n  ·  ${describe(notes)}  ·  CHD ${Params.chordRange(n)}", modifier, titleColor = if (playing) Pink else Blue) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The 5 notes: tap to pick which one the keyboard sets, double-tap to type it.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                notes.forEachIndexed { i, semi ->
                    val on = i == slot
                    val shape = RoundedCornerShape(8.dp)
                    Column(
                        Modifier.weight(1f).clip(shape).background(if (on) Pink.copy(alpha = 0.25f) else Field)
                            .border(if (on) 2.dp else 1.dp, if (on) Pink else Edge, shape)
                            .pointerInput(n, i) { detectTapGestures(onTap = { slot = i }, onDoubleTap = { typing = i }) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("NOTE ${i + 1}", color = if (on) Pink else Dim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(if (semi > 0) "+$semi" else "$semi", color = Text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        Text("${Chords.noteName(semi)} · ${Chords.intervalName(semi)}", color = Dim, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                            Btn("−", small = true) { editor.setChordNotes(n, notes.toMutableList().also { it[i] = (semi - 1).coerceAtLeast(-127) }) }
                            Btn("+", small = true) { editor.setChordNotes(n, notes.toMutableList().also { it[i] = (semi + 1).coerceAtMost(127) }) }
                        }
                    }
                }
            }

            Text("Tap a key to set NOTE ${slot + 1} (then the next note is picked). The blue key is the note you play.", color = Dim, fontSize = 12.sp)
            Keyboard(notes, slot, Modifier.fillMaxWidth().height(120.dp)) { semi ->
                editor.setChordNotes(n, notes.toMutableList().also { it[slot] = semi })
                slot = (slot + 1) % 5
            }
            Row(Modifier.fillMaxWidth()) {
                // 7 white keys per octave, plus the top C
                for ((label, wt) in listOf("−1 OCT" to 7f, "PLAYED NOTE ↑" to 7f, "+1 OCT" to 7f, "+2" to 1f))
                    Text(label, color = Dim, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(wt))
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Label("SHAPES")
                Spacer(Modifier.width(8.dp))
                Text("fill spare notes with", color = Dim, fontSize = 12.sp)
                Btn("OCTAVES", on = octaves, small = true) { octaves = true }
                Btn("PLAYED NOTE (0)", on = !octaves, small = true) { octaves = false }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (s in Chords.shapes) {
                    val voiced = Chords.voice(s.intervals, octaves)
                    Btn(s.name, on = voiced == notes, small = true) { editor.setChordNotes(n, voiced) }
                }
            }

            Label("TOOLS")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Btn("ALL −12", small = true) { editor.setChordNotes(n, notes.map { (it - 12).coerceAtLeast(-127) }) }
                Btn("ALL −1", small = true) { editor.setChordNotes(n, notes.map { (it - 1).coerceAtLeast(-127) }) }
                Btn("ALL +1", small = true) { editor.setChordNotes(n, notes.map { (it + 1).coerceAtMost(127) }) }
                Btn("ALL +12", small = true) { editor.setChordNotes(n, notes.map { (it + 12).coerceAtMost(127) }) }
                Btn("SORT", small = true) { editor.setChordNotes(n, notes.sorted()) }
                Btn("COPY", small = true) { editor.chordClipboard = notes }
                Btn("PASTE", small = true, enabled = editor.chordClipboard != null) { editor.chordClipboard?.let { editor.setChordNotes(n, it) } }
                Btn("CLEAR", small = true) { editor.setChordNotes(n, listOf(0, 0, 0, 0, 0)) }
                Btn("PASTE TO ALL 8", small = true, enabled = editor.chordClipboard != null) {
                    editor.chordClipboard?.let { c -> for (k in 0 until 8) editor.setChordNotes(k, c) }
                }
            }
            Text(
                "Each chord also has a ROOT value; the desktop editor's manual says it does nothing, so it is left alone here. " +
                    "Edits play at once but are kept on the Nymphes only when you SAVE the preset.",
                color = Dim, fontSize = 12.sp,
            )
        }
    }

    typing?.let { i ->
        val p = Params["chord_$n.semi_${i + 1}.value"]
        ValueDialog(p, editor.value(p), onDismiss = { typing = null }) { x ->
            editor.setInt(p, Math.round(x).toInt()); typing = null
        }
    }
}

/** Three octaves around the played note (C = the key you play). Tap a key to choose its offset. */
@Composable
private fun Keyboard(notes: List<Int>, slot: Int, modifier: Modifier, onKey: (Int) -> Unit) {
    val lo = -12
    val hi = 24
    val whites = (lo..hi).filter { !isBlack(it) }
    val blackKeys = (lo..hi).filter { isBlack(it) }
    val active = notes[slot]
    val tap by rememberUpdatedState(onKey)
    Canvas(
        modifier.clip(RoundedCornerShape(6.dp)).pointerInput(Unit) {
            detectTapGestures { pos ->
                val w = size.width.toFloat() / whites.size
                val bh = size.height * 0.6f
                val hit = if (pos.y < bh) blackKeys.firstOrNull { b ->
                    val x = blackX(b, whites, w)
                    pos.x >= x && pos.x <= x + w * 0.6f
                } else null
                tap(hit ?: whites[(pos.x / w).toInt().coerceIn(0, whites.size - 1)])
            }
        }
    ) {
        val w = size.width / whites.size
        val bh = size.height * 0.6f
        fun fill(semi: Int, black: Boolean): Color = when {
            semi == active -> Pink
            semi in notes -> Pink.copy(alpha = 0.6f)
            semi == 0 -> Blue
            black -> Color(0xFF151A26)
            else -> Color(0xFFE9ECF3)
        }
        whites.forEachIndexed { i, semi ->
            drawRoundRect(fill(semi, false), Offset(i * w + 1, 0f), Size(w - 2, size.height), CornerRadius(4f, 4f))
            if (Math.floorMod(semi, 12) == 0)
                drawLine(Edge, Offset(i * w, size.height - 6), Offset(i * w + w, size.height - 6), strokeWidth = 4f)
        }
        for (b in blackKeys) {
            val x = blackX(b, whites, w)
            drawRoundRect(fill(b, true), Offset(x, 0f), Size(w * 0.6f, bh), CornerRadius(3f, 3f))
            drawRoundRect(Color(0xFF0B0E16), Offset(x, 0f), Size(w * 0.6f, bh), CornerRadius(3f, 3f), style = Stroke(1.5f))
        }
    }
}

private fun isBlack(semi: Int) = Math.floorMod(semi, 12) in setOf(1, 3, 6, 8, 10)

/** Left edge of a black key: straddling the line after the white key just below it. */
private fun blackX(semi: Int, whites: List<Int>, w: Float): Float {
    val below = whites.indexOf(semi - 1)
    return (below + 1) * w - w * 0.3f
}

/** Saved sets of all 8 chords, to reuse across presets. */
@Composable
private fun ChordSets(editor: Editor, modifier: Modifier) {
    var naming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<ChordSet?>(null) }
    SectionBox("CHORD SETS", modifier) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Btn("SAVE THESE 8 CHORDS AS A SET", Modifier.fillMaxWidth(), small = true) { naming = true }
            if (editor.chordSets.isEmpty())
                Text("Save the chords of a preset here to apply them to other presets.", color = Dim, fontSize = 12.sp)
            for (s in editor.chordSets) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.name, color = Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Btn("APPLY", small = true) { editor.applyChordSet(s) }
                    Btn("✕", small = true) { deleting = s }
                }
            }
        }
    }
    if (naming) NameDialog("Save chord set", editor.slot?.label ?: editor.sourceName ?: "", onDismiss = { naming = false }) {
        editor.saveChordSet(it); naming = false
    }
    deleting?.let { s ->
        Confirm("Delete \"${s.name}\"?", "The chord set is removed from the app. Presets that use these chords keep them.", "Delete",
            danger = true, onDismiss = { deleting = null }) { editor.deleteChordSet(s) }
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true, label = { Text("Name") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        },
        confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { onSave(text.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
