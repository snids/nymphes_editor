# Notes

Open work and history for Nymphes Editor (Android). Move items to **Done** when they are fixed.

## Reminders for the user

Tell the user about these at the start of every session until they confirm each one is done, then move it to Done.

- **Preset recall (0.5).** On the Nymphes, check MIDI Program Change IN and OUT are ON. Then tap a slot or ◀ ▶
  and look at Settings → MIDI MONITOR: you should see "→ bank select", "→ PROGRAM n", and from the Nymphes
  "← bank select", "← PROGRAM n", "← SYSEX preset, non-persistent". Send a screenshot of the monitor if it doesn't
  switch.
- **Test 0.4 (2026-12-19).** Not run on hardware yet.
  1. The app fills the screen, with no status or navigation bar; a swipe from the edge shows them for a moment,
     and they hide again (also after the file picker or a dialog).
  2. CHORDS: tapping a chord on the left makes it play on the Nymphes (CHD) and opens it for editing; turning CHD
     on the Nymphes moves the selection too.
  3. Switch VOICE between UNI-A, UNI-B, TRI, DUO (and POLY/MONO): the note boxes and keyboard show 5, 3, 1, 2 (and 0)
     notes as played. Does that match what you hear, and are the played notes really the first ones (note 1
     first)? That order is my assumption.
  4. Leftover from 0.3, if not checked yet: shapes, key taps, +/−, typing a value, UNISON, chord sets.

## Bugs

- **Recalling a slot doesn't switch the Nymphes (reported 2026-12-19; works once Program Change IN is on, see
  menu note below).** ◀ ▶ / PRESETS → slot send bank
  select (CC 0 = 0 user / 1 factory) and program change on the Nymphes channel, the same as nymphes-osc. Edits by
  CC do reach it. Suspect: MIDI Program Change IN off on the Nymphes. 0.5 adds a MIDI monitor (Settings) to see
  what is sent and what comes back. First monitor screenshot (0.5): app sends dump request, CC0 + PROGRAM on ch4
  correctly, but NOTHING is received (no ← lines, not even the dump reply). Receiving from the Nymphes has never
  been confirmed on hardware. 0.6 adds a received-bytes counter and RAW view to tell "Nymphes sends nothing"
  (OUT settings) from "app drops what arrives".
- Nymphes menu (user's unit, confirmed 2026-12-19): MENU → rotary 7 → SHIFT + MENU = fast flash = global settings
  (rotary 1–6: 5 = CC, 6 = Program Change; LFO RATE up = In on, LFO WAVE up = Out on; SHIFT and SAVE light up when
  both are on). MENU → rotary 7 → MENU = slow flash = MIDI channel (rotary 1–7 sets it; leaving saves the rotary
  position). The manual's section 6 has the flash speeds swapped. User's Nymphes is on channel 4. Open: Program
  Change works while in the menu but isn't kept after backing out with MENU; trying a short MENU tap (holding
  MENU 1 s = cancel per the menu map), or SAVE then MENU.

## Ideas

- MIDI pass-through: play the Nymphes from another MIDI device connected to the tablet, and forward the Nymphes'
  MIDI to it (the desktop editor does this, plus virtual ports for a DAW).
- A preset library in the app (folder of .txt files) instead of picking files one at a time.
- Names for the 98 slots (the Nymphes doesn't store names).
- Compare: hold a button to hear the stored slot against the edited values.
- Randomise / morph between two presets.
- On-screen keyboard for auditioning without a controller.

## Done

- 0.4 (2026-12-19): full screen (status and navigation bars hidden, swipe to show). Chords: the chord being edited
  is always the one playing; tapping one selects it on the Nymphes (no separate PLAY button). The note boxes and
  the keyboard show which notes the current voice mode plays: UNI-A 5, UNI-B 3, DUO 2, TRI 1, POLY/MONO none
  (voices per note minus the played key), taken from note 1 on.
- 0.3 (2026-12-19): chord editor reworked after the first try. Fixed: after a shape, +/− or a key, the chord list
  and the panel kept showing the old notes (Compose skipped them, as the notes live outside its state), so +/−
  seemed dead and the keyboard seemed random. The keyboard is now a plain toggle: R (the key you play, the root)
  is fixed, lit keys are the chord's notes, labelled with their interval; tap to add or remove. 0 is shown as an
  empty slot. Added a UNISON shape; spare notes default to empty. Chords numbered 1–8 (the desktop editor says 0–7).
- 0.2 (2026-12-19): chord editor. The CHORDS screen lists the 8 chords with their names (from the notes) and a
  PLAY button; the selected chord has its 5 notes (tap to pick, +/−, double-tap to type), a 3-octave keyboard to
  set notes, 26 shapes (triads, sevenths, ninths, sus, quartal, ...) with spare notes filled by octaves or by 0,
  transpose (±1, ±12), sort, copy/paste (also to all 8), clear. Chord sets: save all 8 chords under a name in the
  app and apply them to other presets.
- First hardware test of 0.1 passed (2026-12-19): connected, edited and saved a patch from the tablet to the
  Nymphes.
- 0.1 (2026-12-19): first version. Kotlin + Compose, talks to the Nymphes over USB MIDI (android.media.midi), no
  OSC server. All 235 parameters: oscillator, filter, amp, LFO1/2 (with type and sync), reverb, each with its four
  mod matrix amounts (LFO2 / WHEEL / VEL / AFT views); voice mode, legato, the 8 chords. Drag cells (whole steps as
  CC) or FINE mode (0.1 steps as SysEx); double-tap to type a value. Values follow the Nymphes' knobs and preset
  changes. Presets: recall any of the 98 slots, prev/next, revert, save to a slot, read all slots (dump), back up
  all slots to .syx and write a .syx back; open/save .txt files in the desktop editor's format, open/export .syx.
  Mod wheel, aftertouch, sustain. MIDI channel and device in Settings; values kept between sessions. SysEx encoder
  byte-exact with nymphes-osc (unit tests). Fixed on the way: nymphes-osc maps LFO2's wave/delay/fade to LFO1's
  fields, so those three never reached the Nymphes by SysEx; here they use LFO2's own fields.
