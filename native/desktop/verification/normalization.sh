#!/usr/bin/env bash
set -euo pipefail

desktop=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
repo=$(cd -- "$desktop/../.." && pwd)
scratch=$(mktemp -d)
trap 'rm -r -- "$scratch"' EXIT

# Rust Anything discovers Kotlin sources in Gradle's conventional source directory.
mkdir -p "$scratch/src/main/kotlin"
cp "$repo/shared/src/commonMain/kotlin/com/metrolist/shared/playback/Normalization.kt" \
    "$scratch/src/main/kotlin/"
cd -- "$scratch"
rust-anything bridge . src/main/kotlin/Normalization.kt --end-state scaffold

crate=rust/normalization-rs
cp "$desktop/src/normalization.rs" "$crate/src/normalization.rs"
cat > "$crate/src/port.rs" <<'RS'
#![forbid(unsafe_code)]

#[path = "normalization.rs"]
mod normalization;

pub fn normalization_boost_pcm16(sample: i64, gain: f64) -> Result<i64, String> {
    Ok(i64::from(normalization::normalization_boost_pcm16(
        sample as i16,
        gain as f32,
    )))
}
RS

rust-anything record "$crate" --inputs "$desktop/verification/normalization-inputs.jsonl"
cargo fmt --manifest-path "$crate/Cargo.toml"
rust-anything build "$crate"
rust-anything diff "$crate"
rust-anything shadow "$crate"
rust-anything gate "$crate"
