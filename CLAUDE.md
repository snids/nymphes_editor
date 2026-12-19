# CLAUDE.md

This repository is a fork of Blue and Pink Synth Editor (Python/Kivy desktop editor for the Dreadbox Nymphes, by
Scott Lumsden, MIT). The Android app lives in `android/`; the Python code at the root is upstream's and is kept as
the reference for behaviour.

Check `NOTES.md` for open work (Bugs, Ideas). When something is fixed, move it to the Done section of `NOTES.md`.

At the start of a session, tell the user about any items under "Reminders for the user" in `NOTES.md`.

Workflow (from the user): write the code and push it to GitHub (`main`, no other branches); the user pulls it into
Android Studio (open the `android/` folder) and installs from there on the tablets (Galaxy Tab S10 FE and
Galaxy Tab A11+) for testing.

- `.github/workflows/android.yml` builds the debug APK and runs the unit tests on every push: check its result
  (`gh api repos/snids/nymphes_editor/actions/runs`, and the check run's annotations for compile errors) before
  telling the user a push is ready.
- A cloud session can build locally if dl.google.com is reachable: `sdkmanager "platforms;android-37.0"
  platform-tools` into `/opt/android-sdk`, `android/local.properties` with `sdk.dir=/opt/android-sdk`, then
  `cd android && ./gradlew assembleDebug testDebugUnitTest`. Without the SDK, the protocol code
  (`nymphes/`, `midi/MidiParser.kt`) and `PresetTest` can be checked in a plain Kotlin/JVM Gradle project.
- The MIDI protocol follows nymphes-osc (github.com/jtpack/nymphes-osc, `src/nymphes_midi/`): parameter table
  (`NymphesPreset._preset_params_map`, generated into `android/.../nymphes/Params.kt`), SysEx preset format
  (protobuf `preset.proto`, nibblized, CRC-8), and the CC / program change / dump-request handling in
  `NymphesMIDI.py`. The test vectors in `android/app/src/test/resources` were made with nymphes-osc's
  `NymphesPreset`; the encoder must stay byte-exact with them.
