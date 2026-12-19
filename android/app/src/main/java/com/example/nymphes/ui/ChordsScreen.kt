package com.example.nymphes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nymphes.Editor
import com.example.nymphes.nymphes.Params

/**
 * The 8 chords of the preset: a root and 5 notes each, in semitones. The CHD control (CC 16) picks the chord that
 * plays; ACTIVATE moves it into that chord's range. Chord notes have no CC, so edits go out as a preset SysEx.
 */
@Composable
fun ChordsScreen(editor: Editor, modifier: Modifier) {
    @Suppress("UNUSED_VARIABLE") val v = editor.version
    val active = Params.chordForCc(editor.int(Params.CHORD))
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (r in 0 until 4) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0 until 2) {
                    val n = r * 2 + c
                    ChordPanel(editor, n, n == active, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun ChordPanel(editor: Editor, n: Int, active: Boolean, modifier: Modifier) {
    SectionBox("", modifier, titleColor = Blue) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "CHORD $n  (${Params.chordRange(n)})", color = if (active) Pink else Blue, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                )
                Btn(if (active) "PLAYING" else "ACTIVATE", on = active, color = Pink, small = true) { editor.activateChord(n) }
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Params.chordFields.forEachIndexed { i, f ->
                    ValueCell(
                        editor, Params.chordFieldLabels[i], Params.byName["chord_$n.$f.value"],
                        Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}
