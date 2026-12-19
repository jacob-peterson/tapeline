# Tapeline

[![CI](https://github.com/jacob-peterson/tapeline/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/jacob-peterson/tapeline/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/kotlin-2.5.0-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/platform-android-3DDC84)
![iOS](https://img.shields.io/badge/platform-ios-000000)
![Desktop](https://img.shields.io/badge/platform-jvm-DB413D)
![Web](https://img.shields.io/badge/platform-wasm-654FF0)
[![Licence](https://img.shields.io/badge/licence-Apache--2.0-blue)](LICENSE)

Type and pick lengths the way people measure them, in Compose Multiplatform.

<img src="docs/media/tapeline.gif" width="360" alt="Typing 8' 3 5/8 on the fraction keypad in five taps, then dragging the ruler, which settles on 8' 5 3/16 and updates the field and its spoken text">

Tapeline is a Kotlin Multiplatform library for entering lengths like
`8' 3 5/8"`, `99.625"` or `2445 mm`. It has an exact length type, a parser
and formatter that round to the precision you choose (1/16" by default), a
measurement field, a fraction keypad and a ruler picker, with imperial and
metric units.

## Status

`tapeline-core` and `tapeline-compose` are built and tested on every target.
0.1.0 is not on Maven Central yet; its release is planned once publishing is
set up. The API may change in any minor version before 1.0.

## Installation

Once 0.1.0 is on Maven Central, add it to `commonMain` in a Compose
Multiplatform project:

```kotlin
implementation("io.github.jacob-peterson:tapeline-compose:0.1.0")
```

For parsing and formatting with no UI, `tapeline-core` alone has no
dependencies beyond the Kotlin standard library:

```kotlin
implementation("io.github.jacob-peterson:tapeline-core:0.1.0")
```

## Quick start

Everything is in the `io.github.jacobpeterson.tapeline` package, and the
Compose UI in `io.github.jacobpeterson.tapeline.compose`. A field with its
keypad and a ruler:

```kotlin
@Composable
fun WallWidth(onWidth: (Length?) -> Unit) {
    val state = rememberMeasurementFieldState(initial = Length.feetAndInches(8, 3, 5, 8))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MeasurementField(state, label = { Text("Wall width") }, onCommit = onWidth)
        FractionKeypad(state)
        RulerPicker(
            value = state.value ?: Length.Zero,
            onValueChange = state::setValue,
            range = Length.Zero..Length.feetAndInches(20),
            format = state.format,
        )
    }
}
```

Parsing and formatting with no UI:

```kotlin
val width = (LengthParser.parse("99.625\"") as ParseResult.Valid).length
println(width.format())  // 8' 3 5/8"
```

## Screenshots

| | Light | Dark |
| --- | --- | --- |
| Field | <img src="compose/screenshots/field-light.png" width="300" alt="A width field showing 3 21/32 with the hint ≈ 3 11/16, and a height field with 8' 2 mm underlined from mm"> | <img src="compose/screenshots/field-dark.png" width="300" alt="The same fields in the dark theme"> |
| Keypad | <img src="compose/screenshots/keypad-light.png" width="300" alt="A field showing 8' 3 5/8 above the keypad with digit, foot, inch and fraction keys"> | <img src="compose/screenshots/keypad-dark.png" width="300" alt="The same keypad in the dark theme"> |
| Metric | <img src="compose/screenshots/keypad-metric-light.png" width="300" alt="A field showing 2530 mm above the keypad with point, mm, cm and m keys"> | <img src="compose/screenshots/keypad-metric-dark.png" width="300" alt="The same metric keypad in the dark theme"> |
| Ruler | <img src="compose/screenshots/ruler-light.png" width="300" alt="An inch ruler at 32 3/8 with sixteenth ticks, above a centimetre ruler at 81.2 cm with millimetre ticks"> | <img src="compose/screenshots/ruler-dark.png" width="300" alt="The same rulers in the dark theme"> |

These are the Roborazzi images CI checks on every push. CI renders them on
Linux, so recording them on macOS or Windows gives different fonts.

## Features

- **Exact lengths:** a `Length` value class over a whole number of ticks,
  where 1 inch is 8,128 ticks. That makes 1/64" exactly 127 ticks and 1 mm
  exactly 320 ticks, so imperial and metric values add and divide with no
  floating-point drift.
- **Parsing:** reads what people type on a job site (feet and inches,
  fractions, decimals, unit words, prime marks, metric), rounds to the chosen
  precision, and reports the index of the character it can't read.
- **Formatting:** reduced fractions, carries (never `11 16/16"`), and the same
  text on every platform, since digits come from integer math.
- **Spoken text:** `8 feet 3 and 5 eighths inches`, for TalkBack and VoiceOver.
- **MeasurementField:** a text field that parses as you type, shows a hint
  when an entry was rounded, and underlines from the error position.
- **FractionKeypad:** digit, foot, inch and fraction keys, so `8' 3 5/8"`
  takes five taps, with a switch to metric.
- **RulerPicker:** a tape you drag or fling, which settles on the nearest
  precision step, ticks on each whole inch, and steps with TalkBack and
  VoiceOver.

## Modules

| Artifact | Contents | Targets |
| --- | --- | --- |
| `tapeline-core` | `Length`, `Precision`, `LengthParser`, formatter, spoken text. Kotlin standard library only. | Android, iOS, macOS, JVM, JS, Wasm |
| `tapeline-compose` | `MeasurementField`, `FractionKeypad`, `RulerPicker`. Uses Compose foundation and Material 3. | Android, iOS, JVM desktop, Wasm |

Both modules use explicit API mode, and CI checks the public API for
accidental breaking changes.

## Installation (not available yet)

Once 0.1.0 is on Maven Central, a Compose Multiplatform project will add:

```kotlin
// build.gradle.kts, in commonMain dependencies
implementation("io.github.jacob-peterson:tapeline-compose:<version>")

// or, for parsing and formatting with no UI
implementation("io.github.jacob-peterson:tapeline-core:<version>")
```

## Quick start

Everything is in the `io.github.jacobpeterson.tapeline` package, and the
Compose UI in `io.github.jacobpeterson.tapeline.compose`. A field with its
keypad:

```kotlin
@Composable
fun WallWidth(onWidth: (Length?) -> Unit) {
    val state = rememberMeasurementFieldState(initial = Length.feetAndInches(8, 3, 5, 8))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MeasurementField(
            state = state,
            label = { Text("Wall width") },
            onCommit = onWidth,
        )
        FractionKeypad(state)
    }
}
```

Parsing and formatting with no UI:

```kotlin
val width = (LengthParser.parse("99.625\"") as ParseResult.Valid).length
println(width.format())  // 8' 3 5/8"
```

## Parsing rules

These are the inputs the parser accepts, shown rounded to 1/16".

| Input | Result | Rule |
| --- | --- | --- |
| `8' 3 5/8"` | `8' 3 5/8"` | Feet, then inches with a fraction after a space |
| `8'3-5/8"` | `8' 3 5/8"` | Hyphen between whole and fraction, spaces optional |
| `99.625"` | `8' 3 5/8"` | Decimal inches |
| `99 5/8` | `8' 3 5/8"` | A bare number means inches by default |
| `8 ft 3 in`, `8′ 3″` | `8' 3"` | Unit words, curly quotes and prime marks |
| `8.5'` | `8' 6"` | Decimal feet |
| `8' 14"` | `9' 2"` | Inches of 12 or more carry into feet |
| `13/8"` | `1 5/8"` | Improper fractions reduce |
| `3 21/32"` | `3 11/16"` | Rounds to the nearest 1/16, ties up |
| `2445 mm`, `244.5 cm`, `2,445 m` | `2445 mm` | Metric; a comma is a decimal point |
| `5/0"` | Error at index 2 | Zero denominator |
| `8' 2 mm` | Error at index 5 | Imperial and metric mixed in one entry |
| `-3"` | Error at index 0 | Negative, unless negatives are allowed |
| `8 3` | Error at index 2 | Two bare numbers with no fraction bar |

## Formatting rules

- Fractions reduce: `10/16` prints as `5/8`.
- Rounding carries up: `11 31/32"` at 1/16 prints as `1'`.
- Zero parts drop: `96"` prints as `8'`, and anything under a foot prints in
  inches only.
- Decimal inches print up to three places with trailing zeros trimmed, like
  `99.625"`.
- Metric prints whole millimetres by default, one decimal in centimetres and
  three in metres.
- Any value already on the precision grid survives a round trip: parsing its
  formatted text gives it back exactly.

## Sample app and API docs

The sample is one screen with the field, keypad and ruler, and switches for
units, precision and style:

```bash
./gradlew :sample:run                          # desktop
./gradlew :sample:wasmJsBrowserDevelopmentRun  # web
```

The API docs for both modules build into `build/dokka/html`:

```bash
./gradlew :dokkaGenerate
```

A live web demo and the API docs will be on GitHub Pages from the first
release. The GIF above comes from `./gradlew :sample:readmeGif`, which needs
ffmpeg.

## Used in

[TrimLab](https://github.com/jacob-peterson/trimlab), a wall trim design app,
uses Tapeline for its measurements.
