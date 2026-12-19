# Notes

Open work and history for Nymphes Editor (Android). Move items to **Done** when they are fixed.

## Reminders for the user

Tell the user about these at the start of every session until they confirm each one is done, then move it to Done.

- **First install and test of 0.1 (2026-12-19).** Open `android/` in Android Studio, install on a tablet, connect
  the Nymphes by USB. None of this has run on hardware yet. Check:
  1. Does the chip top right go green with the Nymphes' name by itself? (Settings lists every MIDI device; CONNECT
     by hand if not.) A few seconds later the status line should say "Read N presets from the Nymphes" and the
     PRESETS grid should show dots on the slots.
  2. PRESETS → tap a slot: does the Nymphes change preset and do the editor values follow? Change preset on the
     Nymphes' panel: does the editor follow?
  3. Drag a few cells (cutoff, resonance, envelopes): does the sound follow? Turn a knob on the Nymphes: does the
     cell follow? Try the mod views (LFO2 / WHEEL / VEL / AFT) both ways too.
  4. FINE on: drag cutoff slowly. Smooth, or stepping/clicks? (Fine edits resend the whole preset every 100 ms.)
  5. Voice modes, LEGATO, LFO TYPE/SYNC, CHORDS (edit a note of the playing chord, ACTIVATE another chord).
  6. SAVE AS → a user slot you don't need, then recall it. SAVE AS text file, open it again; if you have the desktop
     editor, open the file there too.
  7. Mod wheel / aftertouch / sustain in the bottom bar.
  Send screenshots of anything that looks wrong.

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

- 0.1 (2026-12-19): first version. Kotlin + Compose, talks to the Nymphes over USB MIDI (android.media.midi), no
  OSC server. All 235 parameters: oscillator, filter, amp, LFO1/2 (with type and sync), reverb, each with its four
  mod matrix amounts (LFO2 / WHEEL / VEL / AFT views); voice mode, legato, the 8 chords. Drag cells (whole steps as
  CC) or FINE mode (0.1 steps as SysEx); double-tap to type a value. Values follow the Nymphes' knobs and preset
  changes. Presets: recall any of the 98 slots, prev/next, revert, save to a slot, read all slots (dump), back up
  all slots to .syx and write a .syx back; open/save .txt files in the desktop editor's format, open/export .syx.
  Mod wheel, aftertouch, sustain. MIDI channel and device in Settings; values kept between sessions. SysEx encoder
  byte-exact with nymphes-osc (unit tests). Fixed on the way: nymphes-osc maps LFO2's wave/delay/fade to LFO1's
  fields, so those three never reached the Nymphes by SysEx; here they use LFO2's own fields.
