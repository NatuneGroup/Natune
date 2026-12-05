# Extracting goldens from the Kotlin oracle

Every Rust crate in `native/core` is checked against behaviour that already exists
in the Kotlin implementation. The Rust port has to match it exactly, so the
expected values cannot be written by hand: a hand-written expectation that
agrees with the port proves nothing.

The rule this directory follows:

- The Kotlin implementation is the oracle. It is read and executed, never edited.
- Nothing is added to a Kotlin module. No new test, emitter or Gradle wiring.
- Golden files are committed, so a Rust change is checked without rebuilding Kotlin.

## Why not a Kotlin emitter

A `@Test` in `shared-domain` that writes JSON would be the shortest path, and it
was the first thing tried. It was rejected for two reasons. It adds code to the
Kotlin Multiplatform tree this migration exists to delete, so the work would
leave the tree larger than it found it. And it makes the fixture depend on a
Gradle run, so the Rust suite could no longer be checked on its own.

## The jshell path

Gradle already compiles `shared-domain` to class files, and the registry the
settings crate needs is reachable through a public static getter:

```
PersistedPreferenceRegistryKt.getPersistedPreferenceKeys()
```

`jshell` (any JDK 21) can call that directly against the compiled classes. No
Kotlin is compiled, authored or modified.

```sh
./gradlew -Pnatune.androidSdk=false :shared-domain:classes   # once, to build the classes
native/core/tools/dump-settings-registry.sh                  # writes the fixture
```

Two gotchas, both found the hard way:

- Do not pass `--execution local` to `jshell`. It drops `--class-path` from the
  snippet loader and the oracle classes fail to resolve.
- The Kotlin stdlib jar has to be on the class path. The script finds the one
  Gradle already resolved into `~/.gradle/caches/modules-2`.

`native/core/tools/dump-settings-registry.jsh` holds the snippet, and
`native/core/tools/dump-settings-registry.sh` builds the class path and runs it.
It prints the key count it wrote, so an empty dump is visible rather than silent.

## The circularity trap

`build.rs` generates the compiled table from the fixture, and `parity.rs`
compares that table to the same fixture. Both sides read one file, so editing
the fixture moves both together and every test still passes. This was confirmed
by mutation: flipping one entry's kind in the fixture left all tests green.

So `crates/natune-settings/src/oracle.rs` records the facts the retained Kotlin
test asserts directly: the pinned entry count, the pinned names and kinds, and
the one name allowed to repeat across kinds. `tests/parity.rs` checks the
generated table against those independently.

That guard was verified to fail. Corrupting a pinned key's kind produces:

```
test the_generated_table_agrees_with_the_retained_kotlin_facts ... FAILED
assertion `left == right` failed: pinned key automixEnabled changed kind
```

Corrupting a key that no pin covers still passes. The pins are spot checks, not
coverage, so widen `PINNED_KEYS` when a crate starts depending on more of the
surface.

## Adding a crate

1. Pick a pure unit with an existing Kotlin test.
2. Read the compiled oracle through `jshell`, or read the values the Kotlin test
   pins when a getter is not public.
3. Commit the golden file under `native/core/fixtures/`.
4. Generate the Rust table in `build.rs`; refuse an empty fixture.
5. Record the independent facts in `oracle.rs`.
6. Compare every field in `tests/parity.rs`, then mutate the fixture to prove
   the test can fail before believing it passes.