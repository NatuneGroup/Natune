#!/usr/bin/env bash
set -euo pipefail

desktop=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
repo=$(cd -- "$desktop/../.." && pwd)
scratch=$(mktemp -d)
trap 'rm -r -- "$scratch"' EXIT

if [[ -z ${CLASSPATH:-} ]]; then
    cat > "$scratch/runtime.init.gradle" <<'GRADLE'
gradle.beforeProject { project ->
    if (project.path == ':desktopApp') {
        project.tasks.register('writeRustPortRuntimeClasspath') {
            dependsOn ':shared:desktopJar'
            doLast {
                def output = project.providers.gradleProperty('rustPortClasspathFile').get()
                new File(output).text = project.configurations.jvmRuntimeClasspath.asPath
            }
        }
    }
}
GRADLE
    "$repo/gradlew" -p "$repo" -I "$scratch/runtime.init.gradle" \
        -PrustPortClasspathFile="$scratch/classpath.txt" \
        :desktopApp:writeRustPortRuntimeClasspath --no-configuration-cache
    export CLASSPATH
    CLASSPATH=$(cat "$scratch/classpath.txt")
fi

mkdir -p "$scratch/src/main/kotlin"
sources="$repo/desktopApp/src/jvmMain/kotlin/com/metrolist/desktop/state/playback"
cp "$desktop/verification/QueueOracle.kt" "$scratch/src/main/kotlin/"
export NATUNE_KOTLINC NATUNE_QUEUE_ORACLE_SOURCES="$sources" NATUNE_JAVA
NATUNE_KOTLINC=$(command -v kotlinc)
NATUNE_JAVA=$(command -v java)
mkdir -p "$scratch/bin"
cat > "$scratch/bin/kotlinc" <<'SH'
#!/usr/bin/env bash
for arg in "$@"; do
    if [[ "$arg" == */QueueOracle.kt ]]; then
        exec "$NATUNE_KOTLINC" -Xskip-metadata-version-check -classpath "$CLASSPATH" "$@" \
            "$NATUNE_QUEUE_ORACLE_SOURCES"/{PlaybackQueuePolicy,DesktopPlaybackResume}.kt
    fi
done
exec "$NATUNE_KOTLINC" "$@"
SH
cat > "$scratch/bin/java" <<'SH'
#!/usr/bin/env bash
args=("$@")
for ((i=0; i+1<${#args[@]}; i++)); do
    case "${args[i]}" in
        -cp|-classpath|--class-path)
            args[i+1]+=":$CLASSPATH"
            break
            ;;
    esac
done
exec "$NATUNE_JAVA" "${args[@]}"
SH
chmod +x "$scratch/bin"/{java,kotlinc}
export PATH="$scratch/bin:$PATH"
cd -- "$scratch"
rust-anything bridge . src/main/kotlin/QueueOracle.kt --end-state scaffold

crate=rust/queueoracle-rs
cp "$desktop/src/queue.rs" "$crate/src/queue.rs"
cat > "$crate/src/port.rs" <<'RS'
#![forbid(unsafe_code)]

#[path = "queue.rs"]
mod queue;

use queue::{Previous, RepeatMode, next_index, previous};
use std::time::Duration;

fn repeat_mode(mode: i64) -> RepeatMode {
    match mode as i32 {
        1 => RepeatMode::Off.cycle(),
        2 => RepeatMode::All.cycle(),
        _ => RepeatMode::Off,
    }
}

pub fn finite_queue_next(current: i64, size: i64, mode: i64, ended: bool) -> Result<i64, String> {
    let (current, size) = (current as i32, size as i32);
    if !(0..size).contains(&current) {
        return Ok(-1);
    }
    Ok(next_index(current as usize, size as usize, repeat_mode(mode), ended)
        .map_or(-1, |index| index as i64))
}

pub fn finite_queue_previous(current: i64, size: i64, mode: i64, position_ms: i64) -> Result<i64, String> {
    let (current, size) = (current as i32, size as i32);
    if !(0..size).contains(&current) {
        return Ok(-1);
    }
    let position = Duration::from_millis(position_ms.max(0) as u64);
    Ok(match previous(current as usize, size as usize, repeat_mode(mode), position) {
        Previous::Select(index) => index as i64,
        Previous::Restart => -1,
    })
}
RS

rust-anything record "$crate" --inputs "$desktop/verification/queue-inputs.jsonl"
cargo fmt --manifest-path "$crate/Cargo.toml"
rust-anything build "$crate"
rust-anything diff "$crate"
rust-anything shadow "$crate"
rust-anything gate "$crate"
