# Accompanist Lyrics (vendored)

`lyrics/core` is Accompanist Lyrics Core 0.5.0 and `lyrics/ui` is Accompanist Lyrics UI 2.0.0-rc.2,
by Simon Scholz (https://github.com/6xingyv) and contributors, from https://mocharealm.com/open-source,
used under the Apache License, Version 2.0 (see LICENSE-Apache-2.0.txt in this directory).

The sources are copied into `commonMain` and are excluded from ktlint. One change was made: `LyricsLineItem.kt` clips its
ripple with `RoundedCornerShape(8.dp)` instead of the `com.mocharealm.gaze` continuous-corner shape, so no extra library is needed.

The platform functions the library declares as `expect`
are implemented in `jvmSharedMain` (Android and desktop, with `java.text.BreakIterator` in place of ICU4J) and
`iosMain` (plain Kotlin), because the published artifacts carry no iOS simulator target.
