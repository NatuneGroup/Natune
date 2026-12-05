#!/usr/bin/env bash
set -euo pipefail

desktop=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
repo=$(cd -- "$desktop/../.." && pwd)
scratch=$(mktemp -d)
trap 'rm -r -- "$scratch"' EXIT

mkdir -p "$scratch/src/main/kotlin"
sources="$repo/shared/src/commonMain/kotlin/com/metrolist/shared/utils"
cp "$sources"/{TimeUtils,MetrolistClock}.kt "$scratch/src/main/kotlin/"
export NATUNE_KOTLINC
NATUNE_KOTLINC=$(command -v kotlinc)
mkdir -p "$scratch/bin"
cat > "$scratch/bin/kotlinc" <<'SH'
#!/usr/bin/env bash
exec "$NATUNE_KOTLINC" -opt-in=kotlin.time.ExperimentalTime "$@"
SH
chmod +x "$scratch/bin/kotlinc"
export PATH="$scratch/bin:$PATH"
cd -- "$scratch"
rust-anything bridge . src/main/kotlin/TimeUtils.kt --end-state scaffold \
    --keep "getCurrentTimeMillis: reads the system clock"

crate=rust/timeutils-rs
cp "$desktop/src/time.rs" "$crate/src/time.rs"
cat > "$crate/src/port.rs" <<'RS'
#![forbid(unsafe_code)]

#[path = "time.rs"]
mod time;

pub fn format_duration(duration_ms: i64, hide_leading_zero_units: bool) -> Result<String, String> {
    Ok(time::format_duration(duration_ms, hide_leading_zero_units))
}

pub fn format_queue_duration(duration_ms: Option<i64>) -> Result<String, String> {
    Ok(time::format_queue_duration(duration_ms))
}
RS

rust-anything record "$crate" --inputs "$desktop/verification/duration-inputs.jsonl"
cargo fmt --manifest-path "$crate/Cargo.toml"
rust-anything build "$crate"
rust-anything diff "$crate"
rust-anything shadow "$crate"
rust-anything gate "$crate"
