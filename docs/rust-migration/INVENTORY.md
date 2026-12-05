# Rust migration inventory

Phase 0 recon for moving off Kotlin Multiplatform onto a shared Rust core with thin
native shells. Every build and test claim below was run on this host on 2026-12-05
against `rust` at `3407bdb24`. Anything not executed is marked **unverified**.

## Baseline corrections

The migration brief describes the repository as it was before the current sync. Four
points changed and affect every later phase:

| Brief says | Repository says | Evidence |
| --- | --- | --- |
| `dev` is the KMP origin, `rust` holds partial Rust ports | Both are true, but they are **two different trees**, not two states of one tree. `dev` has no `native/` directory at all. | `git ls-tree --name-only dev` vs `origin/rust` |
| Modules include `shared`, `shared-data`, `shared-domain`, `shared-ui`, `app` | Those exist on `rust`. On `dev` the Android module is `androidApp`, there is no `shared-core`, and `shared` holds 3 Kotlin files. | `settings.gradle.kts` on each branch |
| `dev` and `rust` diverge by some amount | `dev` and `origin/rust` are **489 / 1917 commits** apart. `rust` already merged `dev` once (`3407bdb24` is a merge of PR #140 `sync/rust-dev`). | `git rev-list --left-right --count dev...origin/rust` |
| 678 settings keys | **669** distinct preference keys across the whole tree. | `git grep -ohE '(boolean\|string\|int\|long\|float\|stringSet)PreferencesKey\("[^"]+"'` then `sort -u \| wc -l` |
| Android `app` gate was 835 tests passing | No such record exists anywhere in `docs/`. `app/src/test` holds **271 test files**. Tree-wide there are 288 `commonTest` and 132 `jvmTest` files. Test-file count is not test count, and no run was performed. | `git grep -rn 835 origin/rust -- "docs/*.md"` returns nothing |

**Player styles: confirmed at 17.** `PlayerDesignStyle` has exactly 17 entries:
`V1`–`V10`, `APPLE_MUSIC`, `BITCHORD`, `FLAMINGO`, `LOOPER`, `METROLIST_KMP`,
`SIMPMUSIC`, `SPATIALFLOW`, `TIKTOK`.

Consequence for the plan: "branch off `rust`" is correct, and `rust` is the tree that
already contains both the Kotlin KMP ports **and** the first Rust workspace. `dev` is
not a useful base for this work because it has no Rust directory to extend.

## What the `rust` branch already ports

There are **two unrelated Rust efforts** in the repository, on two different branches.
They share no code and no toolchain pin. This matters: a plan that says "the `rust`
branch holds partial Rust ports" is describing only one of them.

### A. `native/core` — on `rust`, the Cargo workspace

A standalone GPL-3.0-only workspace at `native/core/Cargo.toml` with exactly two
crates:

| Crate | Contents | Dependencies |
| --- | --- | --- |
| `natune-lyrics` | TTML scanning, timing, rows, agents, background spans, credits | `quick-xml =0.42.0` only |
| `natune-ffi` | Record conversion, cancellation, error mapping. The only crate depending on UniFFI | `natune-lyrics`, `uniffi =0.29.4`, `thiserror = 2` |

Fixtures: `native/core/fixtures/ttml-goldens.json` (24,334 bytes, **63 cases**, each
keyed to the exact Kotlin test file and line it was extracted from, e.g.
`app/src/test/kotlin/.../lyrics/LyricsBackgroundVocalParseTest.kt:6`) and
`ttml-inputs.json`.

**Build and test status — actually run.** I extracted the workspace verbatim from
`origin/rust` into a scratch directory and ran the gates the repo's own
`docs/rust-core.md` prescribes:

```
cargo build --locked --workspace                    -> ok, finished in 10.25s
cargo test  --locked --workspace                    -> ok, 5 passed; 0 failed
cargo clippy --locked --workspace --all-targets -- -D warnings -> ok, no warnings
cargo fmt --all --check                             -> ok, clean
```

The 5 tests are `natune_ffi::tests::cancellation_and_refusal_cross_the_facade` plus
four in `tests/parity.rs`: `kotlin_goldens_match_every_field`,
`bounded_mutation_corpus_never_panics`,
`large_credit_lists_preserve_first_occurrence_order`,
`bounds_refusal_and_cancellation`. All passed.

**Quality.** Genuinely good for what it is. Edition 2024, exact `=` version pins, a
committed lockfile, an explicit dependency-direction rule (UI → domain/data →
shared-core → shared-domain), no Tokio, no HTTP, no persistent threads, allocation-free
`push`/`pull` once sizes settle. Clippy-clean at `-D warnings` is not common.

**But the scope is one crate and one format.** Despite the crate names, `natune-lyrics`
is TTML only. Nothing in `native/core` touches audio, EQ, the library, settings,
backup or the source chain. Of the target architecture's ten crates, this covers the
`natune-lyrics` slice of one and the shape of `natune-ffi`.

**The repo's own verdict on it is that it failed its gate.** `docs/rust-core.md`
records a benchmark table showing Rust *slower* than Kotlin at the median for every
tested size, states plainly "The ≥30% gain gate is not met, and the native flag
remains off", and notes `app lift` and `obligations --check` have not passed. The
feature is behind `-Pnatune.rustCore=true` and a default-off `rustTtmlParser`
preference. So the honest reading is: a well-built, correctly-gated, *unshipped*
experiment that proved a negative on its own performance claim.

Two further notes. `rust-toolchain.toml` pins `1.99.0`; this host has both 1.97.1
(default) and 1.99.0 installed, and I ran everything under 1.99.0. And `uniffi` is
pinned to 0.29.4 rather than current because Gobley 0.3.7 requires it and its released
plugin expects legacy AGP/KMP target APIs; the repo works around this with unmodified
CLI generation plus its own Gradle wiring in `scripts/build_rust_core.py`.

### B. `native/desktop` — on the local branch `feat/rust-desktop`, not on `rust`

A separate single-crate prototype (`natune-desktop`) with `main.rs`, `audio.rs`,
`music.rs`, `queue.rs`, `normalization.rs`, `time.rs`, `strings.rs`, `desktop.rs`.
Stack: `eframe`/`egui`, `rodio`, `symphonia` + `symphonia-opus`, `rustypipe`, `reqwest`.
It declares `rust-version = "1.99"` while `native/librespot` declares `1.97.1`.

It carries its own parity harness under `verification/`: `normalization.sh`,
`duration.sh`, `queue.sh`, with `.jsonl` inputs and a `QueueOracle.kt`. Per
`rust/MAP.md` these gate 164 Kotlin normalization cases, 59 duration cases against
`TimeUtils.kt`, and 336 queue transition cases, all reported as exact matches.

**I did not run these.** I did not build or test `native/desktop`, and I did not
execute the three `verification/*.sh` scripts. **Unverified.** They are recorded here
only because `rust/MAP.md` asserts them.

`rust/MAP.md` (on `feat/rust-desktop`) grades playback, lyrics, desktop UI and catalog
as "Partial" and data/integrations, platforms/packaging and performance as "Open".

### C. The rest of `native/` on `rust` — C++, not Rust

| Path | Language | Role |
| --- | --- | --- |
| `native/analyzer` | C++ | Mel spectrogram, vocal spectrogram, resampler, tempo analysis |
| `native/dsp` | C++ | `aaudio_output.{h,cpp}` — the AAudio path |
| `native/usbdirect` | C++ | USB direct output, packet/stream headers, `tests.cpp` |
| `native/librespot` | Rust | JNI cdylib embedding librespot-core + librespot-metadata |

`native/librespot` is a **vendored-MIT-upstream** crate: `prepare.sh` fetches a pinned
revision recorded in `upstream-revision` and applies `embedding.patch`. Its README
states plainly that "The constrained implementation host has not compiled this crate.
Native compilation belongs to CI." **Unverified**, by its own admission.

## Module map

Disposition for every module on `rust`. "Port" means a Rust crate; "native shell"
means it stays platform code and calls the core over FFI; "drop" means the migration
removes it.

| Module | Files | Tests | Disposition | Why |
| --- | ---: | ---: | --- | --- |
| `app` | 1600 | 271 | **Split.** Pure logic ports; UI and service stay native. | The behavioral oracle. Also holds the DRM surface (below) which is out of scope. |
| `shared-domain` | 502 | 166 | **Port.** Primary source. | Pure Kotlin with no platform imports; the DSP, settings, queue, transition, automix, update, lastfm and lyrics policy all live here. |
| `shared-data` | 568 | 164 | **Split.** Logic ports; platform IO stays native. | `commonMain` logic is portable, but `androidMain`/`iosMain`/`jvmMain` actuals are not. |
| `shared-ui` | 717 | 144 | **Drop.** Compose Multiplatform UI is exactly what the migration removes. | Contains the 15 `playerstyles/*` files; these are re-implemented per shell, not ported. |
| `shared-core` | 6 | 4 | **Port (already started).** | The existing Rust boundary holder. `native/core` binds through here. |
| `desktopApp` | 332 | 85 | **Drop, then rebuild.** | DECISION GATE. Desktop shell choice is yours. |
| `iosApp` | Swift | — | **Stays native shell.** | SwiftUI + `AVAudioSession` + `MPNowPlayingInfoCenter`. |
| `core` | submodule | — | **Out of scope.** | Gitlink to `vossgraves/core`, an external audio engine. Do not touch. |
| `lyrics` | submodule | — | **Out of scope.** | Gitlink to `NatuneGroup/lyrics`. Providers inside are not in provider scope. |
| `IconPack` | submodule | — | **Stays as-is.** | Asset pack. |
| `deobfuscator` | submodule | — | **Out of scope, hard stop.** | Gitlink to `rukamori/morideobfuscator`. Explicitly excluded by the brief. |
| `canvas` | 11 | 1 | **Port later.** | Small, low risk. |
| `lastfm` | 6 | 1 | **Port into `natune-net`.** | Scrobbling is official documented API. |
| `musixmatch` | 8 | 1 | **Out of scope.** | Lyrics provider using an unofficial endpoint. Provider scope gate. |
| `shazamkit` | 3 | 0 | **Out of scope.** | Recognition service, no official public API documented here. |
| `spotifycore` | 19 | 0 | **Out of scope.** | Includes `SpotifyHashProvider` (persisted-query hashes). Provider scope gate. |
| `jiosaavn` | 1 | 0 | **Out of scope.** | Provider scope gate. |
| `services/listener-presence` | TS | — | **Stays.** | TypeScript service, not part of the app core. |
| `modules` | 15 | 2 | **Stays.** | JS extension/module manager, runs in a JS host. Not portable. |
| `opusDecoder` | vendored | — | **Stays.** | Media3/libopus JNI. Has its own libopus submodule. |
| `buildSrc` | 3 | 0 | **Stays.** | Gradle build logic. |
| `quality` | gradle | — | **Stays.** | CI/perf tooling. |
| `metroproto` | submodule | — | **Stays.** | Upstream protobuf schema; `AGENTS.md` says do not modify. |

## Pure-logic units with existing tests

These are the golden-fixture targets. Each row names the Kotlin source and its test,
because the fixture generator has to read the test to get the oracle.

| Unit | Kotlin source | Test file | Notes |
| --- | --- | --- | --- |
| **Settings registry** | `shared-domain/.../settings/PersistedPreferenceRegistry.kt`, `PersistedPreferenceKeys.kt`, `PreferenceKey.kt` | `commonTest/.../settings/PersistedPreferenceRegistrySettingsTest.kt` | Plus 54 files in `commonMain/.../settings/` and 23 `commonTest` settings tests. Largest single surface. |
| **Automix planner** | `shared-domain/.../automix/AutomixModels.kt`, `AutomixPerformanceMode.kt`, `TrackFeatures.kt`, `AnalysisCachePolicy.kt`, `CompactAutomixAnalyzer.kt` | `commonTest/.../automix/AnalysisCachePolicyTest.kt`, `CompactAutomixAnalyzerTest.kt`; `app/src/test/.../automix/AutomixTransitionPolicyTest.kt` | The analyzer loads two ONNX models (`app/src/automix/assets/beat_this_int8.onnx`, `vocals_umxhq_int8.onnx`). **Porting the planner is not porting the analyzer** — see risks. |
| **PlaybackSourceChain** | `app/.../audiosource/PlaybackSourceChain.kt` | `app/src/test/.../audiosource/PlaybackSourceChainTest.kt` | 11 files in `app/src/main/.../audiosource/`. Android-side, so the fixture must be generated on the JVM. |
| **TrackMatching** | `shared-domain/.../source/TrackMatching.kt` and `app/.../audiosource/TrackMatching.kt` | `shared-domain/src/commonTest/.../source/TrackMatchingTest.kt` | **Two implementations exist.** Decide which is the oracle before generating fixtures. |
| **LRC lyrics** | `shared-domain/.../lyrics/*` (68 files), of which `lyrics/romanization` (20), `lyrics/unicode` (11), `lyrics/language` (6) | `app/src/test/.../lyrics/EnhancedLrcWordSpacingTest.kt` and 17 more in `app/src/test/.../lyrics/` | 18 lyric test files under `app`. |
| **TTML lyrics** | `native/core/crates/natune-lyrics` | `tests/parity.rs`, 63 goldens | **Already ported and passing.** Do not regenerate; extend. |
| **Backup zip format** | `shared-data/.../backup/PortableBackupFormat.kt`, `PortableZip.kt`, `PortableBackupArchive.kt`, `RestoreJournal.kt`, `RestoreRecovery.kt` | `commonTest/.../backup/PortableBackupArchiveTest.kt`, `RestoreRecoveryTest.kt`, `RestoreResolutionDecisionTest.kt`, `RestoreStartupDecisionTest.kt` | Deflate has per-platform actuals (`PortableDeflateAndroid`/`Ios`). The wire format is what matters. |
| **Listen Together codec** | `shared-data/.../listentogether/*` | `commonTest/.../listentogether/ListenTogetherCodecTest.kt`, `ListenTogetherMeoweryTest.kt`, `ListenTogetherSyncTest.kt`; `app/src/test/.../listentogether/ProtoWireTest.kt` | Schema lives in the `metroproto` submodule and must stay synchronized. |
| **Update policy** | `shared-domain/.../update/UpdateFeedManifest.kt` (5 files in `update/`) | `commonTest/.../update/UpdatePolicyTest.kt`, `UpdateFeedContractTest.kt`, `UpdateDownloadRecoveryTest.kt`; `app/src/test/.../utils/UpdateFeedDecisionTest.kt`, `UpdateFeedManifestTest.kt` | |
| **Last.fm scrobble queue** | `shared-domain/.../lastfm/LastFmScrobbleTracker.kt` (8 files), `shared-data/.../lastfm/LastFmScrobbleDocument.kt`, `LastFmScrobbleOwner.kt`; `app/.../scrobbling/LastFmScrobbleQueue.kt` | `commonTest/.../lastfm/LastFmScrobbleOwnerTest.kt`, `LastFmScrobbleTrackerTest.kt` | **Three implementations.** The `app` queue is Android-side; the domain tracker is the portable one. |

Two bonuses the brief did not list, both already fixture-shaped and worth harvesting:

- **DSP chain.** `shared-domain/.../dsp/` (33 files + `eq`, `tempo`, `acoustic`,
  `bitperfect`, `normalization`, `clarity`, `spectral`, `chain` subpackages) with 21
  `commonTest` files including `DspGraphTest`, `DspSettingsCodecTest`,
  `DspBiquadGoldenTest`, `DspBitPerfectGateTest`, `DspClarityPresetTest`.
  **`DspBiquadGoldenVectors.kt` is already exactly the fixture pattern this migration
  needs** — cookbook-derived coefficients pinned to 1e-6, with a comment saying a
  native port must compare against them rather than re-derive them. Use it as the
  template for every other fixture.
- **Transition/crossfade.** `shared-domain/.../transition/` — `CrossfadePolicy`,
  `EqualPowerEnvelope`, `TransitionPlan`, `TwoDeckMixer`,
  `TwoDeckTransitionScheduler`, with 4 `commonTest` files.

## Out of scope, recorded explicitly

Per the constraint that nothing circumventing access controls is ported:

- **Spotify PlayPlay.** `app/.../spotify/echo/` contains `SpotifyPlayPlayLicenseRequest.kt`,
  `SpotifyPlayPlayPipeline.kt`, `SpotifyPlayPlayRecordDecoder.kt`,
  `SpotifyPlayPlayLeaves.kt`. Not ported, not read for implementation, reported here.
- **Deezer decryption.** `app/.../deezer/DeezerCrypto.kt`, `DeezerDecryptingDataSource.kt`.
  The iOS status doc describes `DeezerChunkByteSource` decrypting ciphertext keyed by
  `DeezerCrypto.deriveKey(trackId)`. Not ported.
- **Tidal plaintext route.** `iosApp` / `shared-data` iOS native audio route prepares
  Tidal manifests to plaintext. Not ported.
- **`deobfuscator` submodule.** Not touched.
- **`librespot`.** Already MIT-licensed upstream with a pinned revision. It is a
  vendored embedding, not new work. Do not extend.
- **`modules` extensions** (`addons/modules/extension/{deezer,tidal}` JS providers).
  Out of provider scope.

What *is* in provider scope: local files, and Subsonic-style servers. Everything else
goes behind a `SourceProvider` trait and stays in the legacy tree.

## Dependency licenses to check before adding anything

The brief requires each new dependency be license-checked against GPL-3.0 and recorded
in `docs/CREDITS.md`. `docs/CREDITS.md` exists and already carries the project lineage
table (InnerTune → Metrolist → ArchiveTune → Natune) plus a Rust section. Notable
already-in-tree licenses from the existing prototype's manifest: `eframe` (MIT/or
Apache-2.0), `rodio` (MIT), `symphonia` (MPL-2.0 — **this one needs a real look**, it
is file-patent weak-copyleft and interacts with linking), `rustypipe` (MIT), `image`
(MIT/or Apache-2.0), `reqwest` (MIT/or Apache-2.0). No dependency has been added yet;
nothing here is approved.

## Risks and open questions

1. **Two Rust trees, no shared foundation.** `native/core` (Rust 1.99, TTML, clean
   gates) and `native/desktop` (Rust 1.99, `eframe` prototype, unverified gates) are on
   different branches with different `native/` layouts. **Question: which one is the
   base for the Cargo workspace?** My recommendation is `native/core` — it is the one
   with passing gates, a lockfile, exact pins and a stated dependency-direction rule —
   and to treat `native/desktop` as a throwaway UI prototype. But that discards its
   verification harness, which is the best artifact in either tree. I would port the
   three `verification/*.sh` + `.jsonl` oracle patterns into `native/core` rather than
   keep the crate.

2. **Automix has a model dependency, not just a planner.** `CompactAutomixAnalyzer`
   loads two ONNX int8 models. The *planner* is pure logic and ports cleanly. The
   *analyzer* needs an inference runtime in Rust (e.g. a `ort`-style binding to ONNX
   Runtime), which is a new C dependency with its own license. This is a separate
   decision from porting the planner.

3. **`TrackMatching` and the scrobble queue each have two or three implementations.**
   Generating fixtures from the wrong one produces a Rust port that is exact against
   dead code. **Question: confirm the oracle per unit.** My proposal: always the
   `shared-domain` `commonMain` version where one exists, because that is the code
   desktop and iOS actually run; fall back to `app` only for `PlaybackSourceChain`.

4. **The Android module cannot be built here.** No Android SDK, and the brief's own
   "835 tests passing" record does not exist in the repo. Generating Kotlin goldens
   means running JVM tests. **Question: may I run Gradle?** It will need network access
   for dependencies and may need SDK components. If Gradle is unavailable, the
   fallback is to derive fixtures by reading the Kotlin source and hand-computing,
   which is weaker and I would rather not do it silently.

5. **The existing Rust experiment's own gate failed.** `docs/rust-core.md` reports
   Rust slower than Kotlin on TTML at every size and keeps the flag off. That is a real
   data point about the *approach*, not just that crate. Worth deciding up front
   whether "Rust core" is justified by sharing and control (my read: yes, strongly,
   because the alternative is maintaining three UI stacks) or by performance (the
   evidence so far says no).

6. **`rust-version` is inconsistent**: `native/core` and `native/desktop` say `1.99`,
   `native/librespot` says `1.97.1`, and the default installed toolchain is `1.97.1`.
   Minor, but a workspace-wide pin should be chosen deliberately.

## What I ran, exactly

```
git clone --shared -b rust <local>/Natune -> owned working copy at ~/natune-mig
git checkout -b feat/rust-core-workspace          (off rust @ 3407bdb24)
cd <extracted native/core from origin/rust> && RUSTUP_TOOLCHAIN=1.99.0 \
  cargo build  --locked --workspace                        -> ok, 10.25s
RUSTUP_TOOLCHAIN=1.99.0 cargo test   --locked --workspace  -> 5 passed, 0 failed
RUSTUP_TOOLCHAIN=1.99.0 cargo clippy --locked --workspace --all-targets -- -D warnings -> clean
RUSTUP_TOOLCHAIN=1.99.0 cargo fmt --all --check            -> clean
```

Not run: any Gradle task, any Android or iOS build, `native/desktop`,
`native/librespot`, `native/analyzer`, `native/dsp`, `native/usbdirect`, the three
`verification/*.sh` harnesses, and every Kotlin test in the tree. All of those are
**unverified**.