# Tapeline

[![CI](https://github.com/jacob-peterson/tapeline/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/jacob-peterson/tapeline/actions/workflows/ci.yml)

Type and pick lengths the way people measure them, in Compose Multiplatform.

Tapeline is a Kotlin Multiplatform library for entering lengths like
`8' 3 5/8"`, `99.625"` or `2445 mm`. It has an exact length type, a parser
and formatter that round to the precision you choose (1/16" by default), a
measurement field and a fraction keypad, with imperial and metric units. A
ruler picker is on the way.

## Status

Early development. `tapeline-core` and the field and keypad in
`tapeline-compose` are built and tested; the ruler picker is next. Nothing is
published to Maven Central yet, and the API may change before 1.0. The first
release, 0.1.0, is planned for Maven Central once the ruler is done.

## Screenshots

| | Light | Dark |
| --- | --- | --- |
| Field | <img src="compose/screenshots/field-light.png" width="300" alt="A width field showing 3 21/32 with the hint ≈ 3 11/16, and a height field with 8' 2 mm underlined from mm"> | <img src="compose/screenshots/field-dark.png" width="300" alt="The same fields in the dark theme"> |
| Keypad | <img src="compose/screenshots/keypad-light.png" width="300" alt="A field showing 8' 3 5/8 above the keypad with digit, foot, inch and fraction keys"> | <img src="compose/screenshots/keypad-dark.png" width="300" alt="The same keypad in the dark theme"> |
| Metric | <img src="compose/screenshots/keypad-metric-light.png" width="300" alt="A field showing 2530 mm above the keypad with point, mm, cm and m keys"> | <img src="compose/screenshots/keypad-metric-dark.png" width="300" alt="The same metric keypad in the dark theme"> |

These are the Roborazzi images CI checks on every push. CI renders them on
Linux, so recording them on macOS or Windows gives different fonts. To run
the sample app, use `./gradlew :sample:run` for desktop or
`./gradlew :sample:wasmJsBrowserDevelopmentRun` for the web.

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
- **RulerPicker (planned):** a tape you drag, which settles on the nearest
  precision step.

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

## Roadmap

1. Core: the `Length` type, then the parser and formatter, with tests on
   every target.
2. Compose: `MeasurementField` and `FractionKeypad`, plus a desktop and web
   sample app.
3. `RulerPicker`, API docs and a live web demo.
4. 0.1.0 on Maven Central.

## Used in

[TrimLab](https://github.com/jacob-peterson/trimlab), a wall trim design app,
uses Tapeline for its measurements.
