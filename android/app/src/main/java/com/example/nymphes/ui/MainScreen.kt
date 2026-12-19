package com.example.nymphes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nymphes.Editor
import com.example.nymphes.nymphes.Layout
import com.example.nymphes.nymphes.ModSource
import com.example.nymphes.nymphes.Params
import com.example.nymphes.nymphes.Section

enum class Screen { MAIN, CHORDS, PRESETS, SETTINGS }

@Composable
fun AppRoot(editor: Editor) {
    var screen by remember { mutableStateOf(Screen.MAIN) }
    var saveAs by remember { mutableStateOf(false) }
    var confirmSave by remember { mutableStateOf(false) }
    BackHandler(enabled = screen != Screen.MAIN) { screen = Screen.MAIN }

    Column(Modifier.fillMaxSize().background(Bg).systemBarsPadding().padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TopBar(
            editor, screen,
            go = { screen = if (screen == it) Screen.MAIN else it },
            save = { if (editor.slot != null && editor.connected != null) confirmSave = true else saveAs = true },
            saveAs = { saveAs = true },
        )
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            when (screen) {
                Screen.MAIN, Screen.CHORDS -> {
                    LeftBar(editor, screen) { screen = if (screen == Screen.CHORDS) Screen.MAIN else Screen.CHORDS }
                    if (screen == Screen.MAIN) EditorGrid(editor, Modifier.weight(1f)) else ChordsScreen(editor, Modifier.weight(1f))
                }
                Screen.PRESETS -> PresetsScreen(editor, Modifier.weight(1f)) { screen = Screen.MAIN }
                Screen.SETTINGS -> SettingsScreen(editor, Modifier.weight(1f))
            }
        }
        BottomBar(editor)
    }

    if (saveAs) SaveDialog(editor) { saveAs = false }
    if (confirmSave) editor.slot?.let { s ->
        Confirm(
            "Save to ${s.label}?", "This overwrites ${s.label} on the Nymphes with the current values.", "Save",
            danger = true, onDismiss = { confirmSave = false },
        ) { editor.saveToSlot(s) }
    }
}

@Composable
private fun TopBar(editor: Editor, screen: Screen, go: (Screen) -> Unit, save: () -> Unit, saveAs: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Panel).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Btn("◀", small = true) { editor.recallNext(-1) }
        Box(
            Modifier.width(220.dp).clip(RoundedCornerShape(6.dp)).background(Field).clickable { go(Screen.PRESETS) }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            val name = editor.slot?.label ?: editor.sourceName ?: "SELECT A PRESET"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = Text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (editor.unsaved) Text(" EDITED", color = Warn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Btn("▶", small = true) { editor.recallNext(1) }
        Btn("PRESETS", on = screen == Screen.PRESETS) { go(Screen.PRESETS) }
        Btn("SAVE", enabled = editor.unsaved || editor.slot == null) { save() }
        Btn("SAVE AS") { saveAs() }
        Btn("REVERT", enabled = editor.slot != null && editor.unsaved && editor.connected != null) { editor.revert() }
        Spacer(Modifier.weight(1f))
        ConnectionChip(editor) { go(Screen.SETTINGS) }
        Btn("SETTINGS", on = screen == Screen.SETTINGS) { go(Screen.SETTINGS) }
    }
}

@Composable
private fun ConnectionChip(editor: Editor, onClick: () -> Unit) {
    val dev = editor.connected
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(Field).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (dev != null) Go else Danger))
        Spacer(Modifier.width(8.dp))
        Text(dev?.name ?: "NOT CONNECTED", color = Text, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun LeftBar(editor: Editor, screen: Screen, toggleChords: () -> Unit) {
    Column(
        Modifier.width(118.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Panel)
            .verticalScroll(rememberScrollState()).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Label("EDIT")
        Btn("VALUE", Modifier.fillMaxWidth(), on = editor.modView == null, small = true) { editor.modView = null }
        for (m in ModSource.entries)
            Btn(m.label, Modifier.fillMaxWidth(), on = editor.modView == m, color = Pink, small = true) { editor.modView = m }
        Spacer(Modifier.height(4.dp))
        Label("VOICE")
        @Suppress("UNUSED_VARIABLE") val v = editor.version
        val vm = editor.int(Params.VOICE_MODE)
        Params.voiceModes.forEachIndexed { i, name ->
            Btn(name, Modifier.fillMaxWidth(), on = vm == i, small = true) { editor.setVoiceMode(i) }
        }
        val legato = editor.int(Params.LEGATO) != 0
        Btn("LEGATO", Modifier.fillMaxWidth(), on = legato, small = true) { editor.setLegato(!legato) }
        Spacer(Modifier.height(4.dp))
        Btn("FINE", Modifier.fillMaxWidth(), on = editor.fine, color = Warn, small = true) { editor.fine = !editor.fine }
        Btn(if (screen == Screen.CHORDS) "BACK" else "CHORDS", Modifier.fillMaxWidth(), on = screen == Screen.CHORDS, small = true) { toggleChords() }
    }
}

@Composable
fun Label(text: String) = Text(text, color = Dim, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))

@Composable
private fun EditorGrid(editor: Editor, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.weight(2f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionPanel(editor, Layout.oscillator, Modifier.weight(1f))
            SectionPanel(editor, Layout.filter, Modifier.weight(1f))
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionPanel(editor, Layout.amp, Modifier.weight(1f))
            SectionPanel(editor, Layout.lfo1, Modifier.weight(1f))
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionPanel(editor, Layout.reverb, Modifier.weight(1f))
            SectionPanel(editor, Layout.lfo2, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SectionPanel(editor: Editor, section: Section, modifier: Modifier) {
    val mod = editor.modView
    val title = if (mod == null) section.title else "${section.title}  ·  ${mod.label} AMOUNT"
    SectionBox(title, modifier.fillMaxHeight(), titleColor = if (mod == null) Blue else Pink) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in section.rows) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (cell in row) {
                        ValueCell(
                            editor, cell.title, Params.of(cell.base, mod),
                            Modifier.weight(1f).fillMaxHeight(),
                            accent = if (mod == null) Blue else Pink,
                        )
                    }
                    // Reverb has 4 cells; keep its columns the width of the others.
                    if (section.lfo == 0 && row.size == 4) Spacer(Modifier.weight(1f))
                    if (section.lfo != 0) LfoConfig(editor, section.lfo, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

/** LFO type (BPM / LOW / HIGH / TRACK) and key sync. Tap to step through. */
@Composable
private fun LfoConfig(editor: Editor, lfo: Int, modifier: Modifier) {
    @Suppress("UNUSED_VARIABLE") val v = editor.version
    val typeP = Params[if (lfo == 1) Params.LFO1_TYPE else Params.LFO2_TYPE]
    val syncP = Params[if (lfo == 1) Params.LFO1_SYNC else Params.LFO2_SYNC]
    val type = editor.int(typeP).coerceIn(0, 3)
    val sync = editor.int(syncP).coerceIn(0, 1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Btn("TYPE ${Params.lfoTypes[type]}", Modifier.fillMaxWidth().weight(1f), small = true) { editor.setInt(typeP, (type + 1) % 4) }
        Btn("SYNC ${Params.lfoSync[sync]}", Modifier.fillMaxWidth().weight(1f), on = sync == 1, small = true) { editor.setInt(syncP, 1 - sync) }
    }
}

@Composable
private fun BottomBar(editor: Editor) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Panel).padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("WHEEL", color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = editor.modWheel.toFloat(), onValueChange = { editor.sendModWheel(it.toInt()) },
            valueRange = 0f..127f, modifier = Modifier.width(180.dp),
            colors = SliderDefaults.colors(thumbColor = Pink, activeTrackColor = Pink),
        )
        Text("AFT", color = Dim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = editor.aftertouch.toFloat(), onValueChange = { editor.sendAftertouch(it.toInt()) },
            onValueChangeFinished = { editor.sendAftertouch(0) },
            valueRange = 0f..127f, modifier = Modifier.width(180.dp),
            colors = SliderDefaults.colors(thumbColor = Pink, activeTrackColor = Pink),
        )
        Btn("SUSTAIN", on = editor.sustain, small = true) { editor.sendSustain(!editor.sustain) }
        Text(editor.status, color = Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}
