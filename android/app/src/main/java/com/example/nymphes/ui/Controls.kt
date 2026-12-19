package com.example.nymphes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nymphes.Editor
import com.example.nymphes.fmt
import com.example.nymphes.nymphes.Param
import com.example.nymphes.nymphes.Preset
import kotlin.math.roundToInt

/** A flat button; [on] lights it in [color]. */
@Composable
fun Btn(
    label: String,
    modifier: Modifier = Modifier,
    on: Boolean = false,
    color: Color = Blue,
    enabled: Boolean = true,
    small: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (on) color else Field)
            .border(1.dp, if (on) color else Edge, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (small) 8.dp else 12.dp, vertical = if (small) 6.dp else 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = when {
                !enabled -> Dim.copy(alpha = 0.5f)
                on -> Bg
                else -> Text
            },
            fontSize = if (small) 12.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** A titled panel. */
@Composable
fun SectionBox(title: String, modifier: Modifier = Modifier, titleColor: Color = Blue, content: @Composable () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Panel)
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp, top = 4.dp)
    ) {
        if (title.isNotEmpty())
            Text(title, color = titleColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
        content()
    }
}

/**
 * A value cell: drag up/right to raise, down/left to lower; double-tap to type a value. In fine mode a drag moves
 * in 0.1 steps (sent as SysEx), otherwise in whole steps (sent as MIDI CC where the parameter has one).
 * [param] null shows an empty cell (no such mod amount).
 */
@Composable
fun ValueCell(editor: Editor, title: String, param: Param?, modifier: Modifier = Modifier, accent: Color = Blue) {
    @Suppress("UNUSED_VARIABLE") val v = editor.version   // recompose on any change
    val shape = RoundedCornerShape(8.dp)
    var typing by remember { mutableStateOf(false) }
    val p by rememberUpdatedState(param)
    val fine by rememberUpdatedState(editor.fine)
    val density = LocalDensity.current

    Column(
        modifier
            .clip(shape)
            .background(Field)
            .pointerInput(Unit) {
                var acc = 0.0
                detectDragGestures(
                    onDragStart = { acc = p?.let { editor.value(it) } ?: 0.0 },
                ) { change, drag ->
                    val param = p ?: return@detectDragGestures
                    change.consume()
                    val dp = with(density) { (drag.x - drag.y).toDp().value }
                    acc = (acc + dp * unitsPerDp(param, fine)).coerceIn(param.min.toDouble(), param.max.toDouble())
                    if (fine && param.isFloat) editor.setFine(param, Preset.round1(acc))
                    else editor.setInt(param, acc.roundToInt())
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { if (p != null) typing = true })
            }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, color = if (param == null) Dim.copy(alpha = 0.4f) else accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (param == null) {
            Text("–", color = Dim.copy(alpha = 0.4f), fontSize = 20.sp)
            Spacer(Modifier.height(4.dp))
        } else {
            val value = editor.value(param)
            Text(value.fmt(param, editor.fine), color = Text, fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            val frac = ((value - param.min) / (param.max - param.min)).toFloat().coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Bg)) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(accent))
            }
        }
    }

    if (typing && param != null) {
        ValueDialog(param, editor.value(param), onDismiss = { typing = false }) { x ->
            if (param.isFloat && x != Math.floor(x)) editor.setFine(param, x) else editor.setInt(param, x.roundToInt())
            typing = false
        }
    }
}

/** How far a drag of 1 dp moves a value. */
private fun unitsPerDp(p: Param, fine: Boolean): Double {
    val span = (p.max - p.min).toDouble()
    return when {
        span <= 7 -> 1.0 / 40           // voice mode, LFO type: a step per 40 dp
        p.name.startsWith("chord_") -> 1.0 / 12   // semitones: a step per 12 dp
        fine && p.isFloat -> 12.7 / 400  // 0.1 steps over the drag
        else -> span / 400               // the full range over 400 dp
    }
}

@Composable
fun ValueDialog(p: Param, current: Double, onDismiss: () -> Unit, onSet: (Double) -> Unit) {
    var text by remember { mutableStateOf(current.fmt(p, true)) }
    val parsed = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= p.min && it <= p.max }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(p.name) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("${p.min} … ${p.max}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = parsed == null,
            )
        },
        confirmButton = { TextButton(enabled = parsed != null, onClick = { parsed?.let(onSet) }) { Text("Set") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** A yes/no question. */
@Composable
fun Confirm(title: String, text: String, yes: String, danger: Boolean = false, onDismiss: () -> Unit, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onYes(); onDismiss() }) { Text(yes, color = if (danger) Danger else Blue) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** A row of choices, one lit. */
@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, color: Color = Blue, onSelect: (Int) -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, o -> Btn(o, Modifier.weight(1f), on = i == selected, color = color, small = true) { onSelect(i) } }
    }
}
