# Natune desktop Rust port

This Linux-first build runs independently of Gradle and the JVM. It uses the shared Natune strings and Poppins font from the `dev` checkout at build time.

On Linux, install `pkg-config` and the ALSA development headers (`libasound2-dev` on Ubuntu). From this directory:

```sh
cargo run --release --locked
cargo run --release --locked -- /path/to/track.wav
cargo test --locked
cargo clippy --locked --all-targets -- -D warnings
```

The normal entry point opens the desktop window. File arguments populate the queue for local playback. `--check-playback FILE` runs the same decoder and audio output without the window.

The normalization and duration comparisons use the `dev` Kotlin sources as their oracle. With Rust Anything, a JDK, and `kotlinc` on `PATH`:

```sh
bash verification/normalization.sh
bash verification/duration.sh
bash verification/queue.sh
```

The queue check uses the compiled Kotlin models from `dev`. It resolves the desktop Gradle runtime classpath unless `CLASSPATH` is provided.

The build includes guest search, album browsing, local playback, and basic queue controls. YouTube lyrics are displayed as plain text; timed lyrics and additional providers still need porting from `dev`. The remote playback implementation buffers supported audio to a temporary file before decoding. YouTube rejected guest playback from the verification environment, so that path has not passed an end-to-end check. RustyPipe also brings in QuickJS. The [port map](../../rust/MAP.md) records the remaining parity and performance work.
