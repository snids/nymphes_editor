# Notes

Open work and history for Nymphes Editor (Android). Move items to **Done** when they are fixed.

## Reminders for the user

Tell the user about these at the start of every session until they confirm each one is done, then move it to Done.

- **Test the reworked chord editor (0.3, 2026-12-19).** Open CHORDS in the left bar:
  1. Tap a shape: do the list on the left, the keyboard and the 5 note boxes all change at once?
  2. Tap keys while holding a note on your controller: each tap adds or removes that note? With 5 notes set, does
     a 6th tap say the chord is full?
  3. +/− in the note boxes, and double-tap a box to type a value.
  4. UNISON, and spare notes EMPTY vs DOUBLE IN OCTAVES.
  5. PLAY on another chord; SAVE to a slot and recall it; chord sets SAVE / APPLY.

## Bugs

(none known yet)

## Ideas

- MIDI pass-through: play the Nymphes from another MIDI device connected to the tablet, and forward the Nymphes'
  MIDI to it (the desktop editor does this, plus virtual ports for a DAW).
- A preset library in the app (folder of .txt files) instead of picking files one at a time.
- Names for the 98 slots (the Nymphes doesn't store names).
- Compare: hold a button to hear the stored slot against the edited values.
- Randomise / morph between two presets.
- On-screen keyboard for auditioning without a controller.

## Done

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
