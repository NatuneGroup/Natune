# Checks and CI

Run the commands for each platform your change affects. Changes to common code need Android, desktop and iOS checks. iOS compilation and rendering need macOS.

## Platform checks

```bash
# Android
./gradlew :androidApp:assembleStandardDebug :androidApp:lintStandardDebug :androidApp:testStandardDebugUnitTest :shared:testAndroidHostTest :androidApp:ktlintCheck

# Desktop and shared
./gradlew :desktopApp:build :shared:desktopTest :shared:ktlintCheck :listenTogetherProto:ktlintCheck

# Shared iOS tests, on macOS with Xcode
./gradlew :shared:iosSimulatorArm64Test
```

Run debug checks separately from release packaging. Shared `BuildConfig.DEBUG` depends on the requested task names, so adding a release task disables logging that some backend tests expect. Build FOSS separately with `:androidApp:assembleFossRelease`; it is a product flavor, not the retired `izzy` build type. See [FOSS release requirements](releasing.md#stable-releases).

`:desktopApp:build` runs desktop ktlint and backend tests, but not shared tests. `:shared:desktopTest` also runs `:shared:testServerWithoutReflection`, which owns the embedded-server suites. Select one of them with `:shared:testServerWithoutReflection --tests <suite>`. See [kotlin-reflect.md](kotlin-reflect.md).

Android lint uses `androidApp/lint-baseline.xml`. Lint cannot see every shared Compose resource accessor, so it disables `MissingTranslation`, `MissingQuantity`, `PluralsCandidate` and `UnusedResources`.

`make ios-test` parses the Swift host sources with the iOS Simulator SDK on macOS. Live YouTube tests are opt-in and never run in CI; see [InnerTube live tests](innertube.md#live-tests). The test policy is in [AGENTS.md](../AGENTS.md#tests).

## Natune manual checks

Automatic and iOS backups include the library and settings. Check that `settings.json` omits sign-ins and that restoring the archive leaves the current account intact. On Android and desktop, select Account for a manual backup and check that a wrong password leaves the current library and accounts unchanged.

Install the signed KMP APK over the last Natune APK without removing the app. Migrate the library, then compare playlist order (including duplicates), history, lyrics edits, offsets and settings. Verify sign-in survives restoring a settings-only Natune ZIP or XML backup. The Android migration saves the pre-conversion database under `files/legacy-library-recovery/` for metadata with no equivalent, such as tags.

On Android and desktop, use the Home source button while signed out, cancel sign-in, then sign in and switch between the two feeds. Scroll Spotify Home and return after visiting YouTube Home or Library. Within five minutes the same feed and scroll position should return without fetching the feed again. Retry a failed refresh with the last feed still visible. Open a Spotify playlist, select a track and check the YouTube Music search and playback. Sign out and back in; the stored source preference should survive, but the old session's feed should not appear. iOS keeps YouTube Home. On a signed Android build, test Discord authorization, refresh, playback presence, pause and logout on a device; checking the APK's libraries alone does not exercise OAuth.

Open Sources directly from Settings, put a disabled provider first, save, and reopen the dialog. The summary should show that provider as disabled, and the playback switch should stay off. Open Integrations and check that Tidal, Qobuz, Deezer, Amazon Music and QQ Music open their own settings. Confirm existing source credentials still work, and add and remove a personal Qobuz account. Tap the codec badge during playback and verify that the audio stream details show the active provider and format. Switch tracks and check that the dialog follows the new stream. In Appearance > Home design, select the Natune style and switch Quick picks between Hero cards and List. Check that cards snap to the center, the active card pauses and resumes playback, and List shows four horizontal rows. Switch back to Metrolist to check its original shelves. Compare the default Poppins typography and explicit system and imported fonts across platforms, including after relaunch.

On Android, desktop and iOS, use Play from on a cached song and select a track on an enabled source. Check that playback switches at the current position and keeps its play or pause state. Try a source whose stream fails to start and confirm playback can recover. Turn off YouTube in Sources and check that an online song with no available source reports a playback error. Repeat offline with a downloaded song. Restore an ArchiveTune v32 `.backup` and a Natune v39 `.backup` and compare likes, playlist order, listening history and edited lyrics. Natune's desktop `portable-state.db` archives use a separate format and are rejected before restore.

Repeat the source check with Automatic and SABR first. Queue an uncached song, let preloading start, then interrupt the connection during playback and reconnect. Check the active provider after recovery. With YouTube disabled and no matching source, retries must stop without opening a YouTube stream. Clear a working provider pin and verify that its audio was not saved as the song's YouTube cache entry.

To check a Monochrome relay, add its HTTPS base in Integrations > Monochrome and enable Monochrome in Sources. Search in Play from, pick a result, and check the codec details for FLAC, sample rate and bit depth. Reopen the same track to verify the saved selection uses that relay. Remove the relay URL and check that an unpinned track can still use a discovered Monochrome server.

On Android, open and close Flamingo's full player repeatedly while a song plays. Compare `dumpsys meminfo app.natune` with the miniplayer, full player, and settled miniplayer, including the graphics line. Repeat with animated artwork on and off. Check that the selected portrait player has one set of controls and that the background, queue, lyrics, and playback remain available.

In **Settings > Player > Lyrics design**, switch between the Default and SimpMusic styles. Default shows the Metrolist and Enhanced engines. Metrolist opens its own settings for line alignment, animation, sources, translation and romanization. SimpMusic uses its own renderer and keeps the last Default engine selected. Upgrade or restore settings made with Spotify or V2 and check that they open as Default with Enhanced; an existing SimpMusic selection should remain SimpMusic.

For SimpMusic on Android, desktop and iOS, check plain, line-synced and word-synced lyrics, including a mixed right-to-left line, a long instrumental gap and the last line of a song. The highlight should track playback through pause, seek and speed changes. Drag or scroll ahead and release; following should resume after four seconds. Tap a synced line with an offset set and long-press a line to share it. Check that romanization displays below the original, with translation on its own row.

## Repository scripts

The CI selection job runs the repository checks on every PR and push to `dev` or `main`, including docs-only changes. The list is the `Check scripts and hooks` step in [ci.yml](../.github/workflows/ci.yml); run the same commands locally after changing scripts, hooks, translations or workflows, plus `actionlint`.

Other script tests run in their own jobs or not at all:

| Command | Where it runs |
| --- | --- |
| `python3 scripts/test_generate_android_strings.py` | Android debug CI |
| `python3 -m unittest discover -s scripts -p 'test_collect_android_apks.py'` | Android debug CI |
| `python3 scripts/test_desktop_smoke.py`, `python3 scripts/test_dmg_packaging.py` | Desktop verification |
| `python3 scripts/test_generate_material_symbols.py`, `python3 scripts/test_find_unused_strings.py` | Not in CI |

The isolated Gradle tests (`test_generate_android_strings.py`, `test_dmg_packaging.py`) accept `GRADLE` to choose the Gradle command. Dispatch `verify-repository-checks.yml` to parse the Flatpak manifest and dry-run its Makefile targets.

The escape check rejects Android-only `\'` and `%%`, which Compose renders literally. Crowdin and catalog pruning are in [strings.md](strings.md).

## Hooks

Enable both hooks with `./scripts/setup-hooks.sh` in each checkout. Python 3 must be on `PATH`.

`pre-commit` runs `git diff --cached --check`, then validates staged `shared/src/commonMain/composeResources/values*/strings.xml` files from the index. It rejects malformed XML and Android-only escapes. It never formats, stages or discards work.

`commit-msg` requires a Conventional Commit subject: `<type>[optional scope][!]: <description>`, with no trailing period. Allowed types are `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore` and `revert`. It also rejects `fixup!`, `squash!`, `amend!` and plain merge or revert subjects.

## Packaging failures

Build tasks run their integrity checks automatically, except gated release packaging, which sets `metrolist.verifyPackaging=false` and relies on the [release gate](build-performance.md#release-verification-gate). When one fails, read its diagnostic instead of bypassing it:

- Android string generation rejects referenced keys missing from the shared catalog. APK verification requires the Compose `strings.commonMain.cvr` asset and the [Mix notices](../shared/src/commonMain/composeResources/files/licenses/beatweave/NOTICE.md).
- Desktop checks require compiled application classes, readable JARs, the target platform's natives and the Java 25 runtime with its CDS archive and launcher options. They reject QuickJS, reflection and pinyin dependencies. See [desktop.md](desktop.md) and [kotlin-reflect.md](kotlin-reflect.md).
- `:shared:verifyDesktopJarIntegrity` checks the shared desktop JAR for retired romanization assets and bundled licenses, including [glyphmind](romanization.md) and BeatWeave. `:desktopApp:verifyReleaseDistributableJars` checks the final packaged JARs. The native backend smoke test checks the Mix model and notices inside the executable.

## Desktop smoke test

Manual packaging jobs run `scripts/desktop_smoke.py` against the final AppImage, extracted Windows ZIP or mounted DMG. Stable releases run it only for the x64 Native Image packages; JVM release packages skip it, and PR verification never runs it. It uses temporary XDG directories, completes onboarding, disables Sentry and enables detailed logging. Linux runs under Xvfb with software rendering. After 45 seconds it takes a screenshot and requests shutdown. Early exit, HotSpot reports, fatal or uncaught exceptions, native linkage errors and failed shutdown fail the step; ordinary network errors do not. Windows packaging runners have no interactive desktop, so the GUI launch is skipped there with a warning.

Each JVM package launch uploads a `desktop-smoke-<platform>-<arch>` artifact with the screenshot, logs and result. Native Image smoke output goes into the `desktop-native-<platform>-evidence` artifact instead. The job log also contains the screenshot as base64, because uploads fail when the artifact quota is full:

```bash
sed -n '/BEGIN SCREENSHOT/,/END SCREENSHOT/p' job.log | sed '1d;$d' | base64 -d > shot.jpg
```

The smoke test does not exercise playback or every lazily loaded native library.

## CI

[ci.yml](../.github/workflows/ci.yml) runs on PRs, pushes to `dev` and `main`, and manual dispatch. Draft PRs skip CI until they are ready for review. New runs cancel unfinished runs for the same PR or branch.

`.github/scripts/ci_paths.py` owns the path rules. Common production code and Compose resources select Android, desktop and iOS. Common tests and JVM shared sources select Android and desktop. Platform source sets select their platform. Gradle scripts, catalogs, wrapper files, shared actions, release workflows, unknown paths and unreadable diffs select every platform. Deleted paths and both sides of renames count. Docs-only changes stop after the repository checks.

Android runs ktlint, lint and unit tests, and PRs also assemble the standard debug APK. Desktop runs Linux x64 ktlint, shared and desktop tests and integrity checks; PRs also request desktop compilation. Push CI omits debug APK assembly and the separate desktop compile task. Nightly packages `dev`; Stable waits for same-commit verification on `main`. Tests still compile their dependencies. iOS runs Swift validation and simulator tests on macOS for common production, iOS and build-input changes. Linux cannot compile Apple SDK targets.

ARM64 desktop, Windows JVM packaging, Arch builds, Flatpak validation and packaged launch checks run only through manual workflows or releases. Dispatch `build-desktop.yml`, `verify-aur-package.yml` or `verify-repository-checks.yml` when you change their inputs. Run `python3 -m unittest discover -s .github/tests` and `actionlint` after workflow edits.

Runner sizes, Blacksmith scheduling, cache rules and the release gate are in [build-performance.md](build-performance.md).

## PR AI disclosure

The [disclosure workflow](../.github/workflows/pr-ai-disclosure.yml) uses `pull_request_target` so it can comment on PRs from forks. It reads PR text through the GitHub API. Never check out or run contributor code in this workflow.

GitHub [blocks this event by default](https://docs.github.com/en/actions/reference/security/securely-using-pull_request_target#default-policy-for-pull_request_target) in public repositories. If a run reports `startup_failure` before any job starts, check the run annotations. The repository's `PR AI disclosure` Actions policy allows only `pull_request_target` for `.github/workflows/pr-ai-disclosure.yml`. Update the policy path if you rename the file.
