// SPDX-License-Identifier: GPL-3.0-only
//! Parity against the Kotlin implementation.
//!
//! The fixture is generated from the compiled Kotlin registry, never written by
//! hand. These tests assert the Rust table matches it exactly, in order, and
//! that the properties the Kotlin test pins still hold of the Rust copy.

use natune_settings::oracle::{EXPECTED_DUPLICATE_NAMES, EXPECTED_KEY_COUNT, PINNED_KEYS};
use natune_settings::{
    PreferenceKind, duplicate_names, identities_are_unique, persisted_preference_keys,
};
use serde_json::Value;

fn fixture() -> Value {
    let path = std::env::var("SETTINGS_REGISTRY").unwrap_or_else(|_| {
        format!(
            "{}/../../fixtures/settings-registry.json",
            env!("CARGO_MANIFEST_DIR")
        )
    });
    serde_json::from_str(&std::fs::read_to_string(path).expect("read the golden fixture"))
        .expect("parse the golden fixture")
}

/// Every entry matches on both fields, and the order matches too. Order is not
/// cosmetic: it is part of what the Kotlin oracle emits, so a reordered port
/// fails here rather than in a later diff.
#[test]
fn every_key_matches_the_kotlin_oracle_in_order() {
    let expected = fixture();
    let expected = expected.as_array().expect("fixture is an array");
    let actual = persisted_preference_keys();

    assert_eq!(
        actual.len(),
        expected.len(),
        "key count drifted from the Kotlin registry"
    );

    for (index, (key, want)) in actual.iter().zip(expected).enumerate() {
        assert_eq!(
            key.name,
            want["name"]
                .as_str()
                .unwrap_or_else(|| panic!("entry {index} has no name")),
            "entry {index} name"
        );
        assert_eq!(
            key.kind.as_str(),
            want["kind"]
                .as_str()
                .unwrap_or_else(|| panic!("entry {index} has no kind")),
            "entry {index} kind"
        );
    }
}

/// Kotlin pins that no name repeats under the same kind. A collision would put
/// two settings in one slot in the store.
#[test]
fn no_two_keys_share_a_name_and_kind() {
    let keys = persisted_preference_keys();
    assert!(
        identities_are_unique(&keys),
        "the Rust registry has a name/kind collision"
    );
}

/// Kotlin pins the one name that legitimately appears twice: the legacy
/// float-to-int migration pair. If the Rust copy gains a second such name, that
/// is an unreviewed duplicate, not a new migration.
#[test]
fn only_the_legacy_migration_pair_shares_a_name() {
    let keys = persisted_preference_keys();
    let duplicates = duplicate_names(&keys);
    let names: Vec<&str> = duplicates.iter().map(|(name, _)| *name).collect();

    assert_eq!(names, vec!["historyDuration"], "unexpected repeated name");

    let kinds = duplicates
        .into_iter()
        .find(|(name, _)| *name == "historyDuration")
        .map(|(_, kinds)| kinds)
        .expect("historyDuration pair");
    assert!(kinds.contains(&PreferenceKind::Float), "missing FLOAT");
    assert!(kinds.contains(&PreferenceKind::Int), "missing INT");
}

/// The fixture must stay a real oracle dump. An empty or truncated file would
/// make every other test pass vacuously.
#[test]
fn the_fixture_is_populated() {
    let fixture = fixture();
    let entries = fixture.as_array().expect("fixture is an array");
    assert!(
        entries.len() > 600,
        "fixture holds only {} keys; expected the full registry",
        entries.len()
    );
}

/// The test that makes the others meaningful.
///
/// Every assertion above reads `fixtures/settings-registry.json`, and so does
/// `build.rs` when it generates the compiled table. Both sides moving together
/// would let a wrong fixture pass unnoticed, so this checks the generated table
/// against facts recorded from the Kotlin test independently of the fixture.
#[test]
fn the_generated_table_agrees_with_the_retained_kotlin_facts() {
    let keys = persisted_preference_keys();

    assert_eq!(
        keys.len(),
        EXPECTED_KEY_COUNT,
        "the registry is no longer the size Kotlin pins"
    );

    for (name, kind) in PINNED_KEYS {
        let found = keys
            .iter()
            .find(|key| key.name == *name)
            .unwrap_or_else(|| panic!("pinned key {name} is missing"));
        assert_eq!(found.kind.as_str(), *kind, "pinned key {name} changed kind");
    }

    let duplicates: Vec<&str> = duplicate_names(&keys)
        .into_iter()
        .map(|(name, _)| name)
        .collect();
    assert_eq!(
        duplicates, EXPECTED_DUPLICATE_NAMES,
        "the repeated-name set changed"
    );
}

/// A renamed or re-kinded key is a data migration for existing users, not a
/// refactor. This is the check that catches one in the generated table.
#[test]
fn every_pinned_name_still_exists() {
    let keys = persisted_preference_keys();
    for (name, _) in PINNED_KEYS {
        assert!(
            keys.iter().any(|key| key.name == *name),
            "key {name} disappeared from the registry"
        );
    }
}
