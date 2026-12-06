# Development

## Set up a checkout

Use Eclipse Temurin 25.0.5.1+2 or a newer Java 25 update, including for the IDE's Gradle JVM. Android-only builds also accept other JDK 25 vendors, including Debian OpenJDK. Desktop packaging still requires Temurin, or Microsoft OpenJDK on Windows ARM64. Java and Kotlin bytecode target 21; the desktop runtime is Java 25. For a custom JDK location, set Gradle's `org.gradle.java.installations.paths`.

Gradle and desktop packaging reject Java 25 builds older than 25.0.5.1 because of [CVE-2026-114938](https://adoptium.net/news/2026/11/temurin-november-2026-cspu-java4shell/). Upgrade an installed older JDK before building. Daemon provisioning downloads and `scripts/deps.sh` install the patched release. CI installs the exact JDK pinned in the [setup-jdk action](../.github/actions/setup-jdk/action.yml).

JVM tests and desktop launchers enable native access for Skiko, JNA, SQLite and Conscrypt. They allow the Unsafe memory access that protobuf and DataStore use on Java 25.

`gradle.properties` caps the Gradle daemon at 4 GB of heap, 1 GB of metaspace and 512 MB of reserved JIT code cache, runs Kotlin in that daemon, limits builds to 4 parallel workers and stops idle daemons after 30 minutes. Android lint and Kotlin/Native compilation also run inside the daemon, so a full Android, desktop and iOS check with more workers or less heap can fail with `GC overhead limit exceeded` even when the machine has free memory. Override these values in `~/.gradle/gradle.properties` instead of editing the shared file. With less than 6 GB of heap, the root build script compiles one Kotlin JVM target at a time, so Android and desktop fit in one invocation. If combined checks exhaust the heap, increase `org.gradle.jvmargs` for that invocation and use `--no-parallel`.

Kotlin and the Compose compiler share the catalog's `kotlin` version. Common-source edits may compile non-incrementally, and fresh CI checkouts always do. KLIB cross compilation is disabled because the iOS cinterop requires Apple SDKs; build iOS targets on macOS. If a local build misbehaves after changing an expect/actual pair, clean `:shared`. Read [build-performance.md](build-performance.md) before changing compiler or heap settings. A no-op build does not measure performance after a source edit.

To diagnose a slow build, add `--profile --no-scan -Pkotlin.build.report.output=file` to collect task times and Kotlin rebuild reasons. Compare an unchanged second invocation with an edit to common sources, and note the command, RAM, whether it followed a clean or a source edit, and which file changed.

From the repository root:

```bash
git submodule update --init --recursive
./scripts/setup-hooks.sh
```

`metroproto` supplies the shared protocol definitions; coordinate schema changes in its upstream repository. `opusDecoder` needs its `libopus` submodule for native builds.

Install Android SDK Platform 37.2, as required by the Android modules and Navigation3, accept its licenses and set `sdk.dir` in the untracked `local.properties`. `./scripts/deps.sh` can provision Temurin 25 and the Android SDK on Linux and macOS. On Windows, install both manually; the script rejects Windows. Use current command-line tools with the `android` CLI, which replaces `sdkmanager`. `buildOpusJni` uses `android sdk install` to install its pinned NDK and CMake when missing.

## Build and run

### Android

```bash
./gradlew :androidApp:assembleStandardDebug
adb install -r androidApp/build/outputs/apk/standard/debug/androidApp-standard-debug.apk
```

Use a connected device or booted emulator running Android 7 or later. Releases use one universal APK; ABI splits are unsupported.

Debug APKs include unshrunk code and debugging dependencies, so compare release APKs when measuring shipped size. Incremental ZIP packaging can retain unused bytes; delete the APK output directory and package again before comparing sizes.

### Desktop

```bash
./gradlew :desktopApp:run
./gradlew :desktopApp:build
```

The second command runs desktop checks but not shared tests. Linux login needs system WebKitGTK libraries. Audio decoding uses the bundled FFmpeg libraries. See [desktop.md](desktop.md) for platform prerequisites, packaging and troubleshooting.

### iOS

Use macOS with Xcode 27.1 or later, its command-line tools and an installed iOS Simulator runtime. The Swift host reads iPhone Duo reserved regions and bar placement, which need the iOS 27.1 SDK, and apps built with older SDKs do not extend under the iPhone Duo status bar. Boot a simulator before using `--run`.

```bash
./scripts/build_ios.sh --sim --run
```

The script builds the shared Kotlin framework through the Xcode project and copies the simulator app to `dist/Metrolist.app`. Open `iosApp/iosApp.xcodeproj` to debug the Swift host or configure signing. Direct Xcode builds and the script both derive bundle version metadata from `appVersion` through `scripts/ios_version.sh`.

```bash
./scripts/build_ios.sh --ipa
```

This produces `dist/Metrolist.ipa`, signed ad hoc with the app's and widget's entitlements. Sideloading tools grant the app group only to binaries that declare it, and the widget reads playback through that group. The script fails if the archive's central directory exceeds 32 KiB, because ESign 5.0.2 extracted an incomplete app from such an IPA. The IPA still needs signing or a sideloading tool before device installation. Linux can compile shared iOS sources but cannot build or run the Xcode app.

## Find the code for a change

See [AGENTS.md](../AGENTS.md#modules) for modules and source sets. Put reusable logic in `shared`; keep platform APIs and native lifecycle handling in their platform source sets. Desktop Kotlin is under `desktopApp/src/jvmMain/kotlin/`, but its resources belong in `desktopApp/src/desktopMain/resources/`. The iOS Swift host is under `iosApp/`; its shared Compose entry point is `shared/src/iosMain/kotlin/com/metrolist/shared/MainViewController.kt`.

| Change | Start here |
| --- | --- |
| Screens and components | `androidApp/src/main/kotlin/com/metrolist/android/ui/`, `desktopApp/src/jvmMain/kotlin/com/metrolist/desktop/ui/`, and `shared/src/commonMain/kotlin/com/metrolist/shared/ui/` |
| Screen state and loading | `shared/src/commonMain/kotlin/com/metrolist/shared/viewmodels/`; Android also has wrappers under `androidApp/.../viewmodels/` |
| YouTube requests and parsing | `shared/src/commonMain/kotlin/com/metrolist/shared/api/YouTubeRepository.kt` and the adjacent API operations; stream extraction is under `shared/.../youtube/` |
| Database entities and queries | `shared/src/commonMain/kotlin/com/metrolist/shared/db/`, starting with `MusicDatabase.kt` |
| Preferences | `shared/.../constants/PreferenceKeys.kt` and `shared/.../settings/Settings.kt` |
| Playback | Shared `ui/playback/PlaybackController.kt`, Android `playback/PlayerConnection.kt`, desktop `state/playback/`, and shared `iosMain/.../playback/` |
| Casting | `shared/src/jvmSharedMain/kotlin/com/metrolist/shared/cast/` |

For example, Android's `ui/screens/HomeScreen.kt` uses the Android `HomeViewModel`, which wraps the shared `HomeViewModel`. The shared class loads API data through `YouTubeRepository` and reads local state through `MusicDatabase`. Follow a screen's imports rather than assuming every platform uses the same wrapper. Koin registrations are in the platform `di/` directories and shared `youtube/di/SharedModule.kt`.

## Make and check a change

- Follow the surrounding implementation. For a preference, define its key in `PreferenceKeys.kt`, expose it through `Settings` and read it through `Settings.shared`.
- Add UI text to the shared catalog and follow [strings.md](strings.md). Derive content locale from settings or the system, never a hardcoded language fallback.
- Add or change tests only where [AGENTS.md](../AGENTS.md#tests) allows them. Shared tests live under `shared/src/commonTest/`, `shared/src/jvmSharedTest/` and `shared/src/desktopTest/`; Android and desktop app tests are under their `src/test/` and `src/jvmTest/` directories.
- Run the affected platform's [checks](checks.md). Format changed Kotlin with `ktlint --format` or the module's `ktlintFormat` task, then review the result.
- Use Conventional Commits and `<type>/<short-kebab-case-description>` branch names. Do not bump `appVersion` in a feature or fix; it triggers releases.
- Every PR body needs an `AI usage:` line; see [AGENTS.md](../AGENTS.md#prs-and-commits). The [disclosure workflow](../.github/workflows/pr-ai-disclosure.yml) only comments when the line is missing.

## Mix

Mix blends one song into the next: it renders the transition into the outgoing song's PCM, and the next song starts where the blend leaves it. It is turned on per playlist, Liked songs included, from the playlist's header or menu and applies while the queue plays that playlist in its own order (newest like first for Liked songs that were never reordered), to songs that came from it. Every other queue keeps the normal gapless or crossfade change. While Mix is on, a music video in the playlist plays its own audio, because the stored beats belong to that recording. Android normally swaps it for the album track. It runs on Android 8 and later and on Linux desktop. Windows, macOS and iOS report it as unsupported. The code keeps the earlier Automix and Mixing names: rendering lives under `shared/src/jvmSharedMain/kotlin/com/metrolist/shared/playback/automix/`, on top of [BeatWeave](https://github.com/adrielGGmotion/BeatWeave). See the [bundled notices](../shared/src/commonMain/composeResources/files/licenses/beatweave/NOTICE.md).

The app ships its own 1.4 MB [beat model](mix-model.md) and runs it in Kotlin, so the model needs no download and no native library. Audio is decoded with the bundled libopus or `MediaCodec` on Android and with FFmpeg on Linux. `MixingAnalysisQueue` analyzes the current song, the next one and a pair open in the editor. Those three can be downloaded in full, on mobile data only if the user allowed it in the playback settings. Other songs of the playlist are analyzed only from audio that is already on the device, and on Android only while it is plugged in. A hot phone pauses that work first and the next pair last.

Songs of mixed playlists are analyzed in the background: beats, tempo, key and a loudness waveform, stored in the `song_analysis` table. Playback never runs the model. A pair uses its saved Custom transition (`mixing_transition` table), or else the Auto points that `autoMixSpec` picks from the two stored analyses, which the transition editor shows too. Auto ends a short blend (4 bars, 2 when the keys clash) where the outgoing song stops playing at full energy, with the incoming song entering on its first downbeat that isn't very quiet, and swaps the basses on that last beat; without usable beats or matching tempos it is a short equal-power crossfade that skips silence. Backup version detection ignores both tables. The editor's preview (`MixingLivePreview`) decodes the part of both songs around the blend into memory and mixes it live through the DSP the render uses, on its own output at the local player volume. Preview pauses local playback once both songs are ready. Leaving the Android app, losing audio focus or resuming local playback stops preview until an explicit restart.

The next song is preloaded before its transition renders, so a transition that is not ready in time leaves a gapless change. A Custom transition can end before the outgoing song does; the track then ends at that point. Offloaded audio and video or live songs skip the blend. A splice only ever affects the outgoing song. Dropping the prepared next song disarms it, and the desktop output handoff disarms it and restarts the frame count.

Signing in merges signed-out likes with YouTube Music likes. Those likes remain pending until YouTube includes them in its liked-song list. Signing back into an account keeps its saved custom order while signed-out likes merge into the catalog. That order takes precedence over overlapping signed-out likes, including partially restored catalogs. Local-file likes stay local and survive remote refreshes. Switching between signed-in accounts still clears the previous account catalog and restores the selected account's custom order.

Account Library sync reads membership lists and grids, excluding recommendation carousels and release cards with their cursors. General browse pages keep those shelves. Previously tracked remote rows lose Library membership after two complete scans confirm their absence; partial scans do not confirm removals. This keeps song metadata, downloads and history. Untracked legacy Library rows stay because the database has no record of whether they came from a save or a recommendation.

Albums, saved playlists and artist subscriptions stay in Room across the v14 upgrade and backup restore. Signed-out Library reads album bookmarks, album library membership and albums of saved tracks directly. Reading these albums leaves their liked state unchanged. A stale album liked date alone does not restore a like or library entry. Signed-in Library keeps its bookmark-based album selection.

Android playlist removals publish the remaining occurrences before refreshing remote contents. Queued removals revalidate membership under the mutation lock so a deleted row cannot resend its old item ID.

Android and iOS share the add-to-playlist sheet. **Add** submits the song batch to each selected destination; completed ones stay marked and failed ones keep their progress for retry. Duplicate prompts apply per occurrence and destination; **Skip** continues without it. The chooser shades playlists that already contain all selected songs, checking stored membership first and remote membership when the cache is incomplete. Lookup failures leave a playlist selectable.

All add-to-playlist pickers share a sort preference independent of library sorting: name, date added, last updated or song count, either direction. Missing metadata sorts last.

Playlist membership lookups and complete playlist loads share an account-bound five-minute cache. Acknowledged adds update it without extending expiry; removals, copies and failed edits invalidate it. Offline or incomplete results cannot establish that a song is absent. Local additions commit at most 100 songs at a time and report each committed prefix. Appends use the highest stored position, so gaps are valid.

Complete saved remote playlists, including empty playlists and OLAK album playlists, open from Room on Android, desktop and iOS. Use **Sync playlist** in the playlist menu to fetch a new snapshot. Incomplete playlists finish loading and caching their pages. Editable snapshots also need server occurrence IDs before reuse. Desktop picker additions update cached membership even outside the current page, including acknowledged songs in a partial batch. The next read reconciles server occurrence IDs before removal or reorder. Dynamic YouTube mixes still refresh on open. Offline opening keeps the downloaded-song filter; recovery from a failed batch reorder can force a refresh.

Song editor Save and Reset keep the editor open until persistence succeeds and disable dismissal while saving. Reset clears title and artist overrides, restores stored original metadata offline and preserves artist links.

Artist Top tracks shows the first five songs of the songs shelf; the header arrow opens the full list. The library shelf uses a Material 3 gallery carousel. Videos use a carousel of masked 16:9 cards, shared by Home, browse and search shelves when every item is a video. Classification uses item metadata plus the artist page's section hints. Artist carousels apply each artist outline to the changing carousel mask rather than intersecting it with a fixed outline.

The artist header shows the subscriber count under the name, Subscribe on the left and connected Radio, Shuffle and Play all on the right. The row budgets whole pixels in the space left by the menu button and shrinks gaps and widths for narrow windows. Subscribe updates immediately, ignores taps during the request and rolls back with an error on failure. A server-confirmed subscription triggers a one-second confetti burst, skipped when the motion duration scale is zero. Artist browse requests that overlap a subscription change cannot replace its state.

About Artist shares `AboutArtistContent`, `AboutArtistViewModel` and `LastFmArtistCache`. Android and desktop supply `ArtistPhotoActions` for the full-screen viewer; iOS is gallery-only. See [rendering.md](rendering.md) for the gallery.

## Statistics

Statistics shares one overview and ranked detail layout. Periods are Continuous windows of 7, 30, 90, 180 or 365 local days, Calendar periods from the current week to year, All, or a custom inclusive range. Calendar weeks use the system locale's first weekday. Queries use local boundaries across daylight-saving changes. Summaries label the selected period, and the exported PNG uses the same wording and totals. Desktop saves the image through a file chooser; Android and iOS use the share sheet. Export is unavailable while loading, after a failure or for an empty period.

Metrolist Wrapped opens from Statistics throughout the year and covers the current calendar year through today. From December 3 through December 31, a card under the chips on the Android and iOS Home screens also opens it. Swiping the card away, or reaching Wrapped's last chapter, retires the card until next December and shows a message that Wrapped stays in Statistics until December 31. Desktop Home has no card because it excludes local-history sections. Android and iOS show full-screen poster chapters that advance every 10 seconds. A chapter that is being scrolled advances four times slower, and holding the screen still pauses it. Tapping the leading 30% goes back and tapping elsewhere goes forward; the chapter rail stays selectable for accessibility. Only iOS shows a back button. Android and iOS hide the mini player while Wrapped is visible. Android matches status-bar icons to each poster. Desktop shows the same posters in a scrollable grid. In light theme, posters use the theme's fixed color roles; in dark theme, the light posters switch to the dark container roles. Posters use animated patterns and Material shapes over drifting radial light pools; patterns fade out at their edges. All Wrapped text uses Google Sans Flex, bundled under the SIL Open Font License. The bundled copy is trimmed to the axes Wrapped uses and renamed internally, because some Android ROMs, including crDroid, replace any app font named Google Sans with their system font; headlines spring through its weight and width axes as they enter. Animation scale and reduced-motion settings disable the motion and automatic advance. The shared Wrapped summary image uses the same fixed poster colors, with a lit background, a large Metrolist logo, heavy Google Sans Flex type and a differently colored card for each ranking. All platforms rank songs, artists and albums by play count. For each song and local date group, Wrapped uses the larger count from saved YouTube history or Metrolist history, retaining Metrolist's recorded listening time. This can undercount separate plays. The calculation leaves both stored sources intact and follows existing content exclusions.

The first launch of v14.1.0 or a later version clears the previous Wrapped Home card dismissal once. The card returns during its December availability window, and later swipes or completed recaps retire it normally.

When Last.fm is signed in, Wrapped pages through `user.getRecentTracks` with fixed calendar-year timestamp bounds and 200 scrobbles per page. It verifies the page totals and limits the combined response size to 64 MiB. If the limit is exceeded or refresh fails, it keeps the last complete result in the current screen session. Scrobbles match by case-folded artist and complete title, preserving version labels. A uniquely matched song uses the largest daily count across Last.fm and the existing combined history. Unmatched Last.fm tracks add separate plays; ambiguous matches are excluded and counted in the source note. Exclusions still apply. Scrobbles add no measured time and are never written to the history database or used as YouTube playback IDs. For additional Last.fm plays, album rankings use each retained scrobble's own album metadata. The daily maximum keeps the newest extra scrobbles; missing album metadata contributes to song and artist totals only. Metadata differences can leave overlap undetected.

Wrapped uses history saved on the device, including retained imports. Historic local plays do not reliably identify an account, so the recap is not account-specific. Date groups can represent a day or a broader imported period. Wrapped makes no streak or exact-hour claims from them. Time includes recorded durations only; older imports can have incomplete duration metadata. Refresh respects YouTube history sync and privacy settings, and the recap remains usable from saved history when a refresh fails. The YouTube recent-history feed does not establish full-year coverage. The summary PNG carries the period, totals and a compact coverage note beneath the rankings.

Wrapped includes a Listening Age chapter before the summary when release-year metadata is available for at least three played songs (or two albums as fallback). It resolves release years from all local song and album entries in batches first and fetches up to 15 missing valid album header years on demand via `getAlbumYear` without loading playlist tracks. History and album-relation IDs keep their remote lookup priority; IDs found only on stored song entries use the remaining slots. It weights valid years (`1920` through the Wrapped year) by measured listening time when positive (falling back to play count only when measured time is unavailable), derives the listening age as `wrappedYear - averageYear + 18` clamped to `13..99`, and selects the dominant decade separately by summing weights per decade.

The soundtrack starts by itself once when Wrapped opens, if playback allows it, and stays off after the user turns it off. Each chapter has its own song: the top song for the song and summary chapters, the top artist's and top album's most-played songs for theirs, the second artist's for the artist mix, and the next-ranked songs for the cover, time, and listening age chapters. When asynchronous metadata adds chapters after startup, newly introduced chapter songs are appended and prepared on the active soundtrack session. The opening song downloads alone while regular playback continues, then regular playback pauses and the soundtrack starts. The remaining songs download two at a time with a 32 MiB limit per song. Mobile switches songs when a chapter settles and its song is ready, otherwise the current song keeps playing; desktop cycles 15-second excerpts. Two temporary players crossfade over 800 milliseconds and follow the regular volume, while the regular queue remains loaded and paused. Soundtrack playback submits no history or scrobbles. Temporary files are deleted on exit. Disabling it or leaving Wrapped resumes the original playback only while the session still owns that paused state. Changes to normal playback, remote playback and interruptions take precedence. See [Wrapped research](wrapped-research.md) for the source research and design decisions.

## Settings

To unlock Devtools, open Settings, About and tap the logo three times. Devtools then appears in Settings and the Android account menu.

The shared playback log keeps the latest 500 events in a ring buffer. Recording assigns an ID and timestamp without copying the log. Export reads a snapshot; the visible log refreshes at most four times per second. Clearing keeps event IDs increasing.

Android, desktop and iOS use the shared settings registry. The settings shell owns navigation for registered pages, including platform-rendered ones, which reuse its title and Back action. At the expanded breakpoint (840 dp) and wider, category selection and search replace the detail pane, and nested pages show Back inside it. Search and reopening restore a page's registered parent path. Hosts mark external actions explicitly. Only a visible collapsing toolbar attaches its own nested-scroll connection. Custom pages register localized action labels in `SettingsPageRegistration.searchTerms` so search can find them.

Search highlights pair `primaryContainer` with `onPrimaryContainer` for row text and icons. Foreground colors animate with the highlight background and retain disabled opacity.

The theme colour picker appears only while Material You is off. With Material You on, artwork colours apply when enabled, then wallpaper colours on Android 12+, otherwise the default seed. Sliders placed directly in a card have a button that restores the default.

Android accepts TTF and OTF imports from document providers regardless of their reported MIME type. Each validated import gets a new managed path so replacing a font reloads the typography and typeface. Reset removes imported fonts and keeps downloaded font families.

## Lyrics

### Lookup

Prefer word-synced lyrics is on by default. Automatic lookup searches enabled Lyprio, lrc.red and LRCLIB in that order, then the remaining enabled providers in their configured order. It displays usable lyrics as soon as they arrive, including plain text and line timing, while continuing to search for word timing. The first word-synced result stops all further provider lookups. If none has word timing, lookup keeps the best result, preferring line timing over plain text and provider order for ties.

This primary order also applies to live-lyrics videos. `preferVideoProviders` moves caption and YouTube sources ahead of only the remaining providers, after Lyprio, lrc.red and LRCLIB.

Automatic lrc.red and LRCLIB lookups each make one attempt, without retrying failed requests or broadening their metadata query. Turning off Prefer word-synced lyrics allows lookup to stop at line timing. User edits and explicit source choices always take priority. Cached automatic results are used offline only while their provider is enabled. Changing the source order reloads the current song's lyrics.

When configured, automatic searches wait for Lyprio within its 50-second timeout before trying lower providers. If a completed Lyprio search returns nothing, it retries once with the picker's full provider set within the same budget. Errors and cancellation are not cached as misses. The final selection is cached after the search completes, including refetches. Video-specific sources used for retiming also follow provider priority.

Natune builds can configure Lyprio with the `LYPRIO_BASE_URL` and `LYPRIO_HMAC_KEY` pair. GitHub workflows read both from repository secrets. Local builds accept the same names as Gradle properties, environment variables, or entries in `local.properties`. Leaving both unset keeps the other lyrics providers available.

TTML imports read inline translations and metadata translations keyed to lyric lines. They use the saved translation target or system language and preserve vocal timing. Bundled translations appear only when their language and mode match the selection. Successful AI output takes priority over bundled text; missing output keeps matching bundled translations or the source lyrics.

Lines that share one start and have no word timing count as unsynced. Lookup keeps them while checking for a synced fallback. Lyrics without line starts do not gain timing from a TTML body-duration end.

Room stores confirmed misses with their lookup identity for seven days. Metadata, enabled providers, provider order, video context and explicit refresh trigger a new lookup. Provider failures are never saved as misses.

While the shared network state reports no connection, lookup returns saved lyrics without asking providers and caches no miss. Songwriter lookups and AI translation are skipped too, except translation through an AI endpoint on localhost. A song played after the connection returns is looked up as usual.

**Clear fetched lyrics** in Lyrics > Sources deletes saved provider results so the next play fetches them again. It keeps User lyrics and drafts, protected 13.x lyrics, sources picked for a song, and per-song offsets.

Shared lyrics HTTP reads retry a 503 twice with 500 ms and 1 s backoff, honoring Retry-After within a five-second budget. Automatic lrc.red and LRCLIB lookups use one attempt instead.

Lyprio fetches remove a leading title-and-artist header only when the whole line matches the requested metadata, separated by a spaced hyphen, en dash or em dash in either order, and another nonblank line follows. Matching ignores case and repeated whitespace.

Unison song and curator attribution links also apply to Lyprio results labeled `Lyprio/UNISON` or whose MLX `source.name` is `Unison`. Other Lyprio sources do not get Unison links.

Shared MLX parsing rejects Han text in Lyprio/KUGOU romanization fields, because older KRC responses labeled Chinese translations as romanization. This applies to cached lyrics too; missing romanization is then generated locally.

LyricsPlus and Zemer are not lookup providers. Stored provider settings drop them, and saved lyrics from either remain readable. Natune's YouLyPlus remains selectable alongside Lyprio and the other Metrolist providers.

Each candidate includes cached translations and dictionary-free romanization before display. When romanization dictionary preparation is needed and nothing is displayed, plain lyrics publish first. Enrichment replaces only the displayed entries and keeps source timestamps. Cancelled requests and late enrichment cannot overwrite newer results. Songwriter lookups run independently.

The shared player keeps empty results loading until the request releases its deduplication key. Refetch bypasses the saved result; empty or failed refreshes keep the displayed lyrics. Player captions request lyrics when enabled, but hidden mobile players do not. Next-song prefetch requires full lyrics or subtitles.

### Timing

A persistent global offset adds to each song's saved adjustment everywhere. Positive values advance lyrics. Highlighting, scrolling, captions and tap seeking use the combined offset.

The shared Metrolist renderer is the default for new profiles. Existing profiles keep their saved renderer, and Natune's optional renderers use the same lyrics lookup. Lyprio JSON lines without an end use the next line start, or the song duration for the last line. Legacy LRC offsets shift timestamps with the same sign as Lyprio's converter.

Activation uses scroll lookahead and per-line overlap handling unless "Highlight lyrics by their timestamps" is on, which activates each row only between its start and end. Braccato and Expressive word animations finish their vocal timestamps even when scroll focus moves early. Braccato keeps the completion wipe lit before fading; Expressive fades over half a second after deactivation. Enhanced LRC uses the next line for a missing final-word end. Interpolation uses monotonic time and resets on backward seeks. During active cast playback, both smooth and deadline lyrics clocks interpolate at 1x speed without reading the local player position, stay sample-driven while paused or while the cast receiver is buffering or transitioning, emit discontinuities immediately on seek, use a wider discontinuity tolerance for quantized receiver polls, and pass deadline seek generations to the sync engine so normal line gaps do not trigger seek scrolling. No platform adds a fixed output-latency offset: Android reads Media3's position, anchored to AudioTrack timestamps for PCM output, and desktop reads played frames. Verify sync on speakers and Bluetooth, at changed speeds and after seeks.

### Manual search and editing

Manual search opens a title and artist dialog, then a provider picker. On Android, the dialog's Search online button sends the artist and title as a localized lyrics query to the system web search app. Desktop and iOS have no system web search, so the button is hidden there. All providers search in parallel, including disabled ones and the fixed User and YouTube sources; completed groups with results appear in settings order. Dismissing, selecting or changing tracks cancels pending requests. Custom queries omit the track's video ID, album and duration.

The shared full-screen editor opens the active lyrics as MLX v2 JSON behind a timestamped text field: `[mm:ss.cc] text`, or three fractional digits for millisecond sources. Word-synced lines use inline tags such as `[00:08.20] <00:08.20>word <00:08.51>tags`. `\n`, `\r`, `\\`, `\<` and `\>` are escapes. Timing buttons shift selected lines by half a second.

Voxen Advanced and Pro lyrics keep their word timing and singer tags, including background vocals and custom numbered singers. Pasting these two-line formats converts them to the editor's inline tags. Opening or closing the editor without a text or timing change does not rewrite saved lyrics.

Unchanged JSON lines keep every field, including provider extensions. Editing a line timestamp shifts its word and syllable intervals together. Editing a word tag changes that word's start and keeps its end when still valid. New words end at the next word or the line end, otherwise after half a second. Removing all tags removes foreground word timing and timed romanization. Text edits clear stale foreground translations and romanization; background vocals stay intact. The editor uses source timing even when the player retimed lyrics for a video.

The first change creates a User fork in the song lyrics row, separate from the provider and translation caches. User lyrics win over refetches and provider selection. Autosave waits 500 ms and flushes on close or backgrounding. Invalid timestamps are reported by line number and saved as a draft beside the recoverable JSON. Revert deletes the fork and draft.

Database open and legacy backup conversion recover rows marked `Manual`, `METROLIST_LOCAL` or `Local` into the User fork, including existing schema 65 installs. Recovery preserves offsets, translations and drafts, leaves active and stashed User forks intact, and clears the old source so Revert stays reverted after a restart.

The v13 editor kept the original provider name when editing existing lyrics. Neither v13 nor v14 recorded each row's origin. LRC, plain text and optional cache fields cannot identify every surviving v13 edit. Schema 66 therefore protects every existing nonempty lyrics cache entry once, including v14 fetched entries. Confirmed misses and offset-only rows remain eligible for automatic lookup. Legacy backup conversion applies the same protection to backups from schemas before 66.

Protected entries stay in the provider cache with their original text, provider and offset. Automatic lookup shows them even if their provider is disabled, and timing preferences, fetched results and confirmed misses cannot replace them. Translation cache updates preserve protection. A successful manual refetch or explicit provider selection ends protection for that song; restarting or restoring a schema 66 backup does not enable it again. Rows fetched after the migration follow normal cache rules.

Since v14.0.0, `LyricsRepository.getLyrics` could replace unmarked edits or unrecognized `Manual` rows through `CacheDao.cacheLyricsIfUnchanged` when saving fetched lyrics or a confirmed miss. The older migrations copied the lyrics rows. An overwritten value requires an older database or backup to recover; the current row cannot reconstruct it.

The lyrics settings preview uses the current song's lyrics only during active playback and otherwise shows the bundled sample without starting a lookup. Source rows reorder by a drag handle or its move menu.

### AI translation

Google romanization fails if any batch request fails or returns missing or misaligned lines. Failed batches must not substitute source text and enter the completed translation cache.

Automatic translation prepares glyphmind's downloaded core pack before local detection for each main and background vocal. It shares persistent storage and the bounded Ktor transport with romanization. Core contains all lookup tables, Unicode data and the detector model; Japanese and Mandarin also download their dictionaries when needed. Preparation failures retry through the detection-failure path and never create negative translation cache entries. Cancellation propagates.

Detection checks whole lines, script runs and overlapping three-word passages. Confident foreign passages trigger translation through the selected provider; unknown lines remain unchanged unless translation is forced. There are no per-lyric detection HTTP requests or detector model setting. Short phrases and names can be missed or misclassified. See [romanization and detection](romanization.md) for the model, downloads and behavior changes.

Completed translations survive detector-policy changes when source, target, translation mode and provider configuration match. Glyphmind 0.2.0 invalidates old generated romanization and negative decisions while preserving user lyrics and translations. Negative decisions require the same detection policy and never block a forced request.

Translation retries once after a failure, except for cancellation, missing credentials, HTTP 401/403 and 429. A final failure keeps the original lyrics and shows a short snackbar naming the cause. HTTP 200 alone does not prove a usable translation. Playback exports record the stage, provider, model, failure category, output lengths, finish reason and reasoning presence, but never lyrics, response bodies or credentials. Gemini thought parts are excluded. Manual translation enriches displayed lyrics without refetching and keeps the source, offset and video retiming.

Gemini requests go to `https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-lite-latest:generateContent` by default. A saved endpoint with the old `{model}` placeholder is upgraded to that URL. When an endpoint names a model, a model selected in settings replaces it; an endpoint with `{model}` takes the selected model, or the default when none is selected.

OpenRouter setup is a three-step page under Lyrics settings. It uses PKCE browser sign-in, stores the returned account key separately from manual keys and derives the target language from the saved choice, app language or system locale. Done sends one short sample through the chosen free model with a 128-token budget and enables translation only after a valid response; a failure keeps the existing configuration.

Inference uses `https://openrouter.ai/api/v1/chat/completions` with bearer authorization, `HTTP-Referer` and `X-Title`. The default model is `google/gemma-4-26b-a4b-it:free`, with `google/gemma-4-31b-it:free` and other filtered free models as alternatives. Model pickers list free models first, then sort by combined input and output price, and hide non-text, preview, expired and alias models and those above $1 input or $5 output per million tokens. Only a successful provider list can replace a missing saved model.

OpenRouter free translations combine detection and translation in one batch. Presets disable optional reasoning to preserve the output budget. On HTTP 400 or 422, the client tries JSON Schema, JSON object mode, plain output, then plain output without reasoning. Parsing accepts JSON wrapped in fences or prose and still checks line types and alignment.

A 429 never retries. Explicit upstream throttling moves to the next free model and remembers busy models per account for the server's retry interval, or one minute. Account daily limits stop automatic inference until the reset header or the next UTC day; a setup retry first checks `GET /api/v1/key` and resumes only if quota remains. Minute limits and ambiguous 429s stop the current operation. No fallback uses a paid model.

See OpenRouter's [model catalog](https://openrouter.ai/api/v1/models), [limits](https://openrouter.ai/docs/api_reference/limits), [reasoning tokens](https://openrouter.ai/docs/guides/best-practices/reasoning-tokens), [structured outputs](https://openrouter.ai/docs/guides/features/structured-outputs), [provider selection](https://openrouter.ai/docs/guides/routing/provider-selection) and [errors](https://openrouter.ai/docs/api_reference/errors-and-debugging). Account privacy policies can filter out every provider and cause a 404; setup links to the privacy settings for that case.

Shared UI glyphs in `shared/src/commonMain/kotlin/com/metrolist/shared/ui/icons/` are generated from Google's [Material Symbols](https://github.com/google/material-design-icons) at the revision pinned in `scripts/generate_material_symbols.py`, under the Apache 2.0 license in `assets/material-symbols/LICENSE`. Run `python3 scripts/generate_material_symbols.py regen`, then `verify`. To move to a newer upstream revision, pass `--revision <full-commit-sha>`, update `UPSTREAM_REVISION` and record the SHA in the commit body. Run `python3 scripts/test_generate_material_symbols.py` after changing the generator. Its `taskbar` command refreshes the Windows taskbar ICO glyphs under `desktopApp/src/jvmMain/resources/`.

Bundled alternate launcher icons keep their preference IDs, Android `MainActivity*` aliases and iOS asset names so saved selections survive updates. Source artwork lives in `assets/app-icons/`. The shared `AppIcon` enum is the only list of icons: Android derives each alias from the entry name, and iOS uses the name as the asset name. `generateLauncherAliases` in `androidApp/build.gradle.kts` writes the Android aliases from the `ic_launcher_*.xml` files in `mipmap-anydpi`, so a new icon needs no manifest entry. Only `MainActivityOriginal` is enabled in the manifest. Enabling another alias there gives everyone who picked their own icon a second launcher icon after the update. Android closes a task when the alias that opened it is disabled, so `IconUtils` first points the running task at `MainActivity`, which works only while that activity is `singleTask` and sets `relinquishTaskIdentity`. The picker offers seasonal icons only on the dates in `AppIcon.isInSeason`, and nothing applies them automatically. The iOS build includes every app icon set in the asset catalog, so a new icon needs no Xcode project change. Android foregrounds are lossless WebP in `drawable-nodpi`. The adaptive icon XML insets them by 12%, and the icon for Android versions before 8.0 uses the bare foreground because those versions cannot read a percentage inset. Solid backgrounds are colors in `values/colors.xml`, and icons with a plain white glyph share `app_icon_white_glyph_foreground`. The Android picker draws the launcher icon itself, so it needs no preview artwork. Each monochrome vector keeps the scale and translation of its foreground. iOS uses opaque 1024 px PNGs, compressed with `oxipng -o max --strip safe`. Android's Original icon matches `fastlane/metadata/android/en-US/images/icon.png` and uses wallpaper colors from `values-v31/colors.xml` on API 31 and later. Desktop has no icon picker.

## Persistence

The database uses [Room 3](https://developer.android.com/jetpack/androidx/releases/room3) with the Android system SQLite driver, the desktop JDBC driver and the iOS bundled driver. All platforms share one migration chain, exported under `shared/schemas/`. Shared callbacks and migrations belong in `configureMusicDatabase`, which every platform builder calls. Migration tests build fixtures from schema 62 and the historical Room 2 exports on every platform, so never replace or regenerate old exports. `scripts/check_released_schemas.py` rejects a change to any schema that a stable release shipped; add a new version and a migration instead. Keep migrations compatible with existing installs; Android SQLite before 3.23 needs numeric boolean defaults.

Preserve duplicate queue occurrences and revision-bound checkpoints. Commit the full queue before its position checkpoint so an interrupted write cannot combine two queues.

Backup restore must roll back to the exact prior settings, and exports must reject destinations that point at the live database or its SQLite sidecars. Restore validates the staged database against a fresh Room schema before writing anything; `BackupDatabaseValidationTest` covers this. `prepareRestoredDatabase` runs the version checks, conversion and migration for all three platforms. Legacy database conversion is also shared with Android onboarding.

iOS keeps every key in `secureSettingsKeys` in one Keychain item, so a restore or an account switch is saved completely or not at all. The item is readable after the first unlock that follows a restart. Until then secrets read as absent and `credentialsPending` is true, so do not treat a missing cookie as a sign-out.

Settings that describe one device, such as the update install method and automatic installs, belong in `nonPortableKeys`. They stay out of exports, and a restore ignores them.

Restore skips settings that this version does not have, so removing a setting cannot break older backups. Add a removed key to `convertedPortableSettingTypes` only when `importSettings` converts it to a replacement.

### Import from another app

In **Backup & import**, choose **Import from another app** to merge a raw SQLite database, a ZIP backup or a BitChord JSON export. The importer keeps existing library entries and ignores app settings and local audio files. It identifies databases by their tables and columns. A fork can use the same reader even if it renames the database or backup file.

**Merge a Metrolist backup** uses the same importer. Version 14 keeps likes in `settings.json`, so the importer reads them from the backup ZIP, and a raw `song.db` has no current likes. It ignores all other settings. A ZIP whose manifest names a newer database version is rejected. A play counts once when both devices recorded it at the same millisecond, which covers devices restored from one backup. YouTube history rows keep their account and match by token or day, as in a history sync. Playlists keep their ID, so two devices can merge each other's backups repeatedly without copies.

The table lists Room schema versions that match the import queries. Backup packaging can vary by app release.

| Reader | Database schemas |
| --- | --- |
| InnerTune | InnerTune 12, OuterTune 23, ArchiveTune 33, VIVI Music 34, AirBeats 20, AsterTune 23, AuraMusic 34, blazify 40, concerto 12, Echo Music 52, InterTune 27, k-tune 68, Mariana 38, Meld 69, MetroFuse 66, metrolist-lite 38, MetroVerse 40, Mintify 4, musicard 39, Muzza 25, sekai-tune 37, Simple Tube 19, soundsphere 41, StarSound 50, Velune 28, YumaPlayer 39 |
| InnerTune forks | ArchiveTune by 4nx3b 38, BeatWave 37, Convx 40, Exhale 40, InnerTune by Malopieds 14, LunarTune 33, Lyra Music 27, Mochy Music 34, Natune 39, NomaTune 29, ObscureTune 68, OpenTune by Erorr40 29, SMusic 19 |
| ViMusic | ViMusic 23, RiMusic 27, ViTune 30, music-you 23, Cubic Music 27, N-Zik 48, SoundPod 35, TwiMusic 30, ViMusic by 4 The People Media 23, ViMusic Rebirth 33, ViMusic Refresh 33, VMusic 34, WEST 24 |
| Kreate | Kreate 36 and Kreate 3 schemas 1 to 6 |
| SimpMusic | SimpMusic 1, 5, 10, 14, 19, 22, 26 and 33 |
| Prism | Prism 13 |

SoundPod 35 matches the ViMusic reader as a raw database. Its JSON export uses a separate format that Metrolist cannot read.

Kreate 3 shares a catalog across profiles. Metrolist imports likes, playlists, history and bookmarks for the most recently active profile. Activate the profile you want before exporting.

BitChord Replay JSON version 1 records monthly totals and the last time each track played that month. Metrolist keeps the total listening time on each song and imports only those recorded timestamps. Individual play durations and earlier timestamps are unavailable. The JSON file limit is 32 MiB.

Auris, BitChard, ChordPlay, Dial, Laya, ReChord, Sonara, TuneTable and Zenith also export version 1 Replay data. Metrolist reads BitChard favorites and playlists and Sonara playlists. For Auden version 2 it reads only the Replay section. MusicBeatSP encrypts listening history and requires a different reader.

## Diagnostics and privacy

`SENTRY_DSN` selects the Sentry project that receives crash reports. Gradle reads it from the Gradle property, the environment or the untracked `local.properties`, in that order, and compiles it into the shared `BuildConfig`. The build fails on a malformed value. It is empty by default: the app then never initializes Sentry, and onboarding and settings omit crash reporting. FOSS builds always leave it empty. To test reporting, use the DSN of your own Sentry project and build a stable version.

Builds whose version contains `+` build metadata, including nightlies, never initialize Sentry and keep the saved consent for later stable builds. Android and desktop share event scrubbing and playback error capture in `jvmSharedMain`, which reports failures caused by the connection, HTTP 403 or 429, or a partly cached song as warnings; Android debug builds use no-op adapters. Every platform passes reports and breadcrumbs through `redactDiagnosticText` and `redactDiagnosticUrl`. Route new diagnostics through them, and never log cookies, tokens, account names or response bodies.

Android ANR reports carry the system's reason in up to three tags, which `AnrReason.kt` derives from the `ApplicationExitInfo` description. The description itself is never sent, because it can hold window titles, other apps' package names and intent data.

- `anr.type` is a fixed category such as `input_dispatching`, `broadcast` or `executing_service`. It is `unknown` when the text matches no category. Android 11 to 12L do not store the reason, so their reports are `unknown`.
- `anr.component` is the class name of the activity, service or receiver, if the app's merged manifest declares it. Any other window or component is `other`. Categories that never name a component omit the tag.
- `anr.action` is the intent action of a broadcast, if it is an `android.*` or `com.metrolist.*` constant. Any other action is `other`.

## Troubleshooting

- For missing desktop resources, check the source directory and filename case.
- For protobuf errors, initialize `metroproto` and run `./gradlew :shared:desktopTest` to regenerate and test the codecs.
- If the configuration cache is stale, rerun the failing command with `--no-configuration-cache`.
- Never commit heap dumps, traces, account tokens or local configuration. They can contain private data.
