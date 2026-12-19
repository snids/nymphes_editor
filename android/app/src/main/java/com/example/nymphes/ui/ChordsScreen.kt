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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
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
 * The 8 chords of the preset. A chord is the key you play (its root) plus 5 more notes, set as intervals in
 * semitones from that key: 6 voices in all. A note of 0 is the played key again, i.e. an empty slot. The CHD
 * control (CC 16) picks which chord plays; PLAY moves it into that chord's range. Chord notes have no CC, so every
 * edit goes to the Nymphes as a preset SysEx (and is stored there only when the preset is saved).
 *
 * Every composable here that reads chord notes also reads editor.version: the notes live in the preset object,
 * which Compose doesn't observe, and a composable whose parameters haven't changed is otherwise skipped.
 */
@Composable
fun ChordsScreen(editor: Editor, modifier: Modifier) {
    @Suppress("UNUSED_VARIABLE") val v = editor.version
    var selected by remember { mutableIntStateOf(Params.chordForCc(editor.int(Params.CHORD))) }
    val playing = Params.chordForCc(editor.int(Params.CHORD))
    Row(modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.width(300.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionBox("8 CHORDS", Modifier.fillMaxWidth()) {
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

/** "+4 +7" for the notes that are set; "root only" if none. */
private fun intervals(notes: List<Int>): String =
    notes.filter { it != 0 }.sorted().joinToString(" ") { if (it > 0) "+$it" else "$it" }.ifEmpty { "root only" }

@Composable
private fun ChordRow(editor: Editor, n: Int, selected: Boolean, playing: Boolean, onSelect: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val v = editor.version
    val notes = editor.chordNotes(n)
    val shape = RoundedCornerShape(6.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (selected) Edge else Field)
            .border(if (selected) 2.dp else 1.dp, if (selected) Blue else Edge, shape).clickable(onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("CHORD ${n + 1}  ${describe(notes)}", color = if (playing) Pink else Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(intervals(notes), color = Dim, fontSize = 11.sp, maxLines = 1)
        }
        Btn(if (playing) "PLAYING" else "PLAY", on = playing, color = Pink, small = true) { editor.activateChord(n) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordDetail(editor: Editor, n: Int, playing: Boolean, modifier: Modifier) {
    @Suppress("UNUSED_VARIABLE") val v = editor.version
    val notes = editor.chordNotes(n)
    var octaves by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf<Int?>(null) }

    SectionBox("CHORD ${n + 1}  ·  ${describe(notes)}", modifier, titleColor = if (playing) Pink else Blue) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Tap keys to add or remove notes. R is the key you play (the root); the chord adds up to 5 notes to it.",
                color = Dim, fontSize = 12.sp,
            )
            Keyboard(notes, Modifier.fillMaxWidth().height(130.dp)) { semi -> editor.toggleChordNote(n, semi) }
            Row(Modifier.fillMaxWidth()) {
                // 7 white keys per octave, plus the top C
                for ((label, wt) in listOf("OCTAVE BELOW" to 7f, "R = KEY YOU PLAY" to 7f, "OCTAVE ABOVE" to 7f, "" to 1f))
                    Text(label, color = Dim, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(wt))
            }

            // The 5 notes as numbers: +/- moves one, double-tap types it.
            Label("THE 5 NOTES (SEMITONES FROM THE ROOT, 0 = EMPTY)")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                notes.forEachIndexed { i, semi ->
                    val shape = RoundedCornerShape(8.dp)
                    Column(
                        Modifier.weight(1f).clip(shape).background(Field).border(1.dp, Edge, shape)
                            .pointerInput(n, i) { detectTapGestures(onDoubleTap = { typing = i }) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (semi == 0) {
                            Text("empty", color = Dim, fontSize = 20.sp)
                            Text(" ", fontSize = 11.sp)
                        } else {
                            Text(if (semi > 0) "+$semi" else "$semi", color = Text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                            Text("${Chords.intervalName(semi)} · ${Chords.noteName(semi)}", color = Dim, fontSize = 11.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                            Btn("−", small = true) { editor.setChordNotes(n, notes.toMutableList().also { it[i] = (semi - 1).coerceAtLeast(-127) }) }
                            Btn("+", small = true) { editor.setChordNotes(n, notes.toMutableList().also { it[i] = (semi + 1).coerceAtMost(127) }) }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Label("SHAPES")
                Spacer(Modifier.width(8.dp))
                Text("spare notes:", color = Dim, fontSize = 12.sp)
                Btn("EMPTY", on = !octaves, small = true) { octaves = false }
                Btn("DOUBLE IN OCTAVES", on = octaves, small = true) { octaves = true }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (s in Chords.shapes) {
                    val voiced = Chords.voice(s.intervals, octaves)
                    Btn(s.name, on = voiced == notes, color = Pink, small = true) { editor.setChordNotes(n, voiced) }
                }
            }

            Label("TOOLS")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                fun shift(d: Int) = editor.setChordNotes(n, notes.map { if (it == 0) 0 else (it + d).coerceIn(-127, 127) })
                Btn("ALL −12", small = true) { shift(-12) }
                Btn("ALL −1", small = true) { shift(-1) }
                Btn("ALL +1", small = true) { shift(1) }
                Btn("ALL +12", small = true) { shift(12) }
                Btn("COPY", small = true) { editor.chordClipboard = notes }
                Btn("PASTE", small = true, enabled = editor.chordClipboard != null) { editor.chordClipboard?.let { editor.setChordNotes(n, it) } }
                Btn("PASTE TO ALL 8", small = true, enabled = editor.chordClipboard != null) {
                    editor.chordClipboard?.let { c -> for (k in 0 until 8) editor.setChordNotes(k, c) }
                }
                Btn("CLEAR", small = true) { editor.setChordNotes(n, listOf(0, 0, 0, 0, 0)) }
            }
            Text("Edits play at once; they are kept on the Nymphes only when you SAVE the preset.", color = Dim, fontSize = 12.sp)
        }
    }

    typing?.let { i ->
        val p = Params["chord_$n.semi_${i + 1}.value"]
        ValueDialog(p, editor.value(p), onDismiss = { typing = null }) { x ->
            editor.setInt(p, Math.round(x).toInt()); typing = null
        }
    }
}

/**
 * Three octaves around the played key, which is drawn as the C in the middle and labelled R. Chord notes are lit
 * and labelled with their interval. Tapping a key adds or removes it.
 */
@Composable
private fun Keyboard(notes: List<Int>, modifier: Modifier, onKey: (Int) -> Unit) {
    val lo = -12
    val hi = 24
    val whites = (lo..hi).filter { !isBlack(it) }
    val blackKeys = (lo..hi).filter { isBlack(it) }
    val tap by rememberUpdatedState(onKey)
    val measurer = rememberTextMeasurer()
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
        fun label(text: String, cx: Float, y: Float, color: Color) {
            val layout = measurer.measure(text, TextStyle(color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold))
            drawText(layout, topLeft = Offset(cx - layout.size.width / 2f, y - layout.size.height))
        }
        whites.forEachIndexed { i, semi ->
            val lit = semi in notes && semi != 0
            val c = when {
                semi == 0 -> Blue
                lit -> Pink
                else -> Color(0xFFE9ECF3)
            }
            drawRoundRect(c, Offset(i * w + 1, 0f), Size(w - 2, size.height), CornerRadius(4f, 4f))
            if (semi == 0) label("R", i * w + w / 2, size.height - 6, Color.White)
            else if (lit) label(Chords.intervalName(semi), i * w + w / 2, size.height - 6, Bg)
        }
        for (b in blackKeys) {
            val x = blackX(b, whites, w)
            val lit = b in notes
            drawRoundRect(if (lit) Pink else Color(0xFF151A26), Offset(x, 0f), Size(w * 0.6f, bh), CornerRadius(3f, 3f))
            drawRoundRect(Color(0xFF0B0E16), Offset(x, 0f), Size(w * 0.6f, bh), CornerRadius(3f, 3f), style = Stroke(1.5f))
            if (lit) label(Chords.intervalName(b), x + w * 0.3f, bh - 4, Bg)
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
