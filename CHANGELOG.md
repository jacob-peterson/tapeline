# Changelog

All notable changes to Tapeline are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). Until 1.0, a
minor version may change the public API.

## [0.1.0] - 2026-12-20

The first version, published to Maven Central as
`io.github.jacob-peterson:tapeline-core` and
`io.github.jacob-peterson:tapeline-compose`.

### Added

#### tapeline-core

- `Length`, an exact length over whole ticks (8,128 to the inch), so 1/64"
  and 1 mm are both exact and imperial and metric values never drift.
- `Precision` for fractions from 1/2" to 1/64" and for whole millimetres, with
  rounding that ties up.
- `LengthParser`, which reads feet and inches, fractions, decimals, unit words,
  curly quotes and prime marks, and millimetres, centimetres and metres. It
  says when an entry was rounded, and gives the index of the character it
  can't read.
- `format()` with reduced fractions, carries that never print `11 16/16"`,
  feet and inches or decimal inches, and millimetres, centimetres or metres.
  The text is the same on every platform.
- `spoken()`, such as "8 feet 3 and 5 eighths inches", for TalkBack and
  VoiceOver.
- Targets: Android, iosArm64, iosSimulatorArm64, macosArm64, JVM, JS and Wasm.

#### tapeline-compose

- `MeasurementFieldState`, which parses as you type and exposes the value, the
  rounded hint and the error, and rewrites the text in canonical form on
  `commit()`.
- `MeasurementField`, with an "≈" hint for rounded entries, an underline from
  the error position, `onCommit` on Done and on focus loss, and the phone
  keyboard kept down while the keypad is in use.
- `FractionKeypad`, with digit, foot, inch, space, backspace and Done keys and
  a fraction row for the current precision, so `8' 3 5/8"` takes five taps.
  Every key has a spoken label.
- `UnitSwitch`, a ft-in and mm toggle that reformats the field, also built
  into the keypad.
- `RulerPicker`, a tape you drag or fling that settles on the nearest
  precision step, ticks on each whole inch, and steps with TalkBack and
  VoiceOver.
- Targets: Android, iosArm64, iosSimulatorArm64, JVM desktop and Wasm.

[0.1.0]: https://github.com/jacob-peterson/tapeline/releases/tag/v0.1.0
