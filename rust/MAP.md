# Natune standalone Rust port

Reference: Natune `dev` at `1436a7985a64544ca2ef7a526d6f2484302e5db2`. Linux desktop is the first verification target. The goal also covers the remaining desktop targets and the existing Android and iOS experiences.

| Area | State | Evidence or remaining work |
| --- | --- | --- |
| PCM16 normalization limiter | Gated | `native/desktop/verification/normalization.sh`: exact match on 164 Kotlin cases. Rust Anything does not generate held-out cases for Kotlin. |
| Player and queue duration labels | Gated | `native/desktop/verification/duration.sh`: exact match on 59 Kotlin cases against `dev`'s `TimeUtils.kt`. |
| Finite queue transitions | Gated | `native/desktop/verification/queue.sh`: exact match on 336 cases for Next and Previous on non-live tracks. Autoplay, shuffle, settings persistence, and remote sessions still need parity. |
| Lyrics | Partial | The desktop panel displays plain YouTube lyrics. Port the `dev` provider selection, TTML and MLX conversion, and timed rendering. |
| Desktop playback | Partial | WAV, Opus/WebM, and AAC/M4A fixtures produced non-silent output. A WAV seek regression test verifies the exact stereo frame. YouTube rejected guest playback from the verification environment. Streaming, crossfade, audio effects, device selection, and queue restore still need parity. |
| Desktop UI and catalog | Partial | Real guest search and shared strings/font. Home, album, queue, and lyrics are first implementations. Library, history, settings, sign-in, player styles, and accessibility parity remain open. |
| Data and integrations | Open | Match the existing database, migrations, backup, downloads, provider sign-in, media session, remote playback, and Listen Together behavior. |
| Platforms and packaging | Open | Windows, macOS, Android, and iOS builds and packaging still need verification. |
| Performance | Open | Compare CPU and RSS/PSS on matching workflows once both builds perform the same work. |

Rust Anything's whole-app recorder supports command-line and HTTP inputs. It does not record desktop interactions or screenshots. `app lift` and `obligations --check` have not passed. Standalone playback and parser checks do not establish whole-app parity.

See [the port rules](RULES.md) for source provenance.
