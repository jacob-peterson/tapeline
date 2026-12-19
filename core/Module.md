# Module tapeline-core

Exact lengths, and the parser and formatter for what people type on a job site.

A `Length` is a whole number of ticks, where 1 inch is 8,128 ticks, so 1/64" and 1 mm are both exact.
`LengthParser` reads input like `8' 3 5/8"`, `99.625"` or `2445 mm` and rounds it to a `Precision`.
`format()` and `spoken()` turn a length back into text for the screen and for TalkBack and VoiceOver.

# Package io.github.jacobpeterson.tapeline

The `Length` type, precisions, parsing, formatting and spoken text.
