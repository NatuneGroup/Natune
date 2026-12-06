# Notice

Natune (Multiplatform) builds on [Metrolist](https://github.com/MetrolistGroup/Metrolist) as its Kotlin Multiplatform base and incorporates code, designs, and artwork from the following GPL-3.0 projects:

- **Metrolist** by Mostafa Alagamy and Metrolist contributors (https://github.com/MetrolistGroup/Metrolist) — Cross-platform base, YouTube Music streaming/InnerTubeX integration, library, sync, Listen Together, Device Connect, and desktop/iOS targets.
- **Mochy Music** by realidkroo (https://github.com/realidkroo/mochy-music) and [NatuneGroup/Mochy](https://github.com/NatuneGroup/Mochy) — Settings interface, plugin/modules system, motion helpers, and iconography. The [Mochy Monochrome module](https://github.com/realidkroo/Mochy-Music/blob/8b38885a433ad83216576c84aae5bdb71629866e/modules/monochrome/src/main/kotlin/com/mochyy/mochymusic/module/monochrome/MonochromeModule.kt) is the reference for relay playback.
- **Natune / ArchiveTune** by Rukamori (https://github.com/rukamori/ArchiveTune) and vossgraves (https://github.com/NatuneGroup/Natune) — Player styles, lyrics renderers, Liquid Glass surfaces, navigation bars, home feeds, Discord Social SDK bridge, ArchivePool account/instance pool client, Monochrome daily-scrape source, and legacy migration/backup support.
- **BitChord** by kushagrasinghx (https://github.com/kushagrasinghx/BitChord) — Player and home feed design adaptations.
- **YumaPlayer** by MuwMx (https://github.com/MuwMx/YumaPlayer) — Spotify Home catalog integration, settings selection sheets, and opening animation adaptations.
- **Accompanist Lyrics** (Core 0.5.0 and UI 2.0.0-rc.2) by Simon Scholz (https://github.com/6xingyv) and contributors (https://mocharealm.com/open-source) — karaoke lyrics model, parsers and renderer, vendored under `shared/src/commonMain/kotlin/com/mocharealm/accompanist/` and used under the Apache License, Version 2.0.

Source code in this repository is licensed under the [GNU General Public License, version 3](LICENSE). Original copyright notices and contributor attributions remain in the source files.

Inter font files in `shared/src/commonMain/composeResources/font/mochy_inter_*.ttf` are distributed under the [SIL Open Font License 1.1](shared/src/commonMain/composeResources/files/licenses/inter.txt) from [the Inter Project](https://github.com/rsms/inter).

The `natune_solar_*` drawables in `shared/src/commonMain/composeResources/drawable/` use [Solar Icons](https://solar-icons.dev/) by 480 Design, licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The artwork was adapted to Compose vector drawables through the original Natune project.
