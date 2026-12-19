# Notes

Open work and history for Nymphes Editor (Android). Move items to **Done** when they are fixed.

## Reminders for the user

Tell the user about these at the start of every session until they confirm each one is done, then move it to Done.

- **Does the app receive from the Nymphes? (0.6)** Settings → MIDI MONITOR → CLEAR, RAW on, then move a slider
  on the Nymphes. Does "Received from the device" count up, and do "← CC" lines appear? Then tap a preset slot:
  does "← SYSEX preset" come back and the editor show the preset's values? Screenshot either way.
- **Test 0.4 (2026-12-19).** Not run on hardware yet.
  1. The app fills the screen, with no status or navigation bar; a swipe from the edge shows them for a moment,
     and they hide again (also after the file picker or a dialog).
  2. CHORDS: tapping a chord on the left makes it play on the Nymphes (CHD) and opens it for editing; turning CHD
     on the Nymphes moves the selection too.
  3. Switch VOICE between UNI-A, UNI-B, TRI, DUO (and POLY/MONO): the note boxes and keyboard show 5, 3, 1, 2 (and 0)
     notes as played. Does that match what you hear, and are the played notes really the first ones (note 1
     first)? That order is my assumption.
  4. Leftover from 0.3, if not checked yet: shapes, key taps, +/−, typing a value, UNISON, chord sets.

## Nymphes menu: global settings (CC, Program Change) and MIDI channel

Confirmed on the user's Nymphes (2026-12-19). The manual's section 6 gets the flash speeds wrong; this is what works.

> **⚠️ TO SAVE AND EXIT: give MENU one SHORT push. Do NOT hold it.**
> Holding MENU for about a second is BACK / CANCEL: it leaves without saving, and the setting is lost.

**Global settings (CC In/Out, Program Change In/Out, pitch wheel, fine tune, sliders, load preview)**
1. Press **MENU** (it lights).
2. Turn the rotary to **7**.
3. **Hold SHIFT and press MENU.** MENU flashes **fast** = global settings.
4. Turn the rotary to the setting: **5 = CC**, **6 = Program Change** (1 pitch wheel, 2 fine tune, 3 sliders
   jump/catch, 4 load preview). Only touch sliders once the rotary is on the right number.
5. For 5 and 6: **LFO RATE slider up = In on**, **LFO WAVE slider up = Out on**. With both on, the **SHIFT and
   SAVE** buttons light up.
6. **Short push on MENU** to save and exit.

**MIDI channel (the user's Nymphes is on channel 4)**
1. Disconnect the app first (Settings → DISCONNECT): in this mode any MIDI message received sets the channel.
2. Press **MENU**, turn the rotary to **7**, press **MENU** again. MENU flashes **slow** = MIDI channel.
3. Turn the rotary to the channel (**4**), or play a key on a controller set to that channel.
4. **Short push on MENU** to save and exit. The rotary position when leaving becomes the channel.

**Global reset** (if all else fails): power off, hold SHIFT + MENU, power on, keep holding ~4 s. The Nymphes then
responds on all channels; redo CC, Program Change and the channel.

## Bugs

- **Nothing received from the Nymphes (open, 2026-12-19).** The 0.5 monitor showed no ← lines at all, not even a
  reply to the dump request; recall itself now works (it was Program Change IN off, see "Nymphes menu" above).
  Check with 0.6's received-bytes counter whether the Nymphes sends anything (CC/PC OUT should now be on).
  History: ◀ ▶ / PRESETS → slot send bank
  select (CC 0 = 0 user / 1 factory) and program change on the Nymphes channel, the same as nymphes-osc. Edits by
  CC do reach it. Suspect: MIDI Program Change IN off on the Nymphes. 0.5 adds a MIDI monitor (Settings) to see
  what is sent and what comes back. First monitor screenshot (0.5): app sends dump request, CC0 + PROGRAM on ch4
  correctly, but NOTHING is received (no ← lines, not even the dump reply). Receiving from the Nymphes has never
  been confirmed on hardware. 0.6 adds a received-bytes counter and RAW view to tell "Nymphes sends nothing"
  (OUT settings) from "app drops what arrives".

## Ideas

- MIDI pass-through: play the Nymphes from another MIDI device connected to the tablet, and forward the Nymphes'
  MIDI to it (the desktop editor does this, plus virtual ports for a DAW).
- A preset library in the app (folder of .txt files) instead of picking files one at a time.
- Names for the 98 slots (the Nymphes doesn't store names).
- Compare: hold a button to hear the stored slot against the edited values.
- Randomise / morph between two presets.
- On-screen keyboard for auditioning without a controller.

## Done

- Preset recall from the app works (2026-12-19): the Nymphes had Program Change IN off. Turned on via the global
  settings; it wasn't being kept because MENU was held (cancel) instead of short-pushed (save). Procedure above.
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
