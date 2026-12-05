// SPDX-License-Identifier: GPL-3.0-only
//! Facts about the persisted preference registry, recorded independently of
//! `fixtures/settings-registry.json`.
//!
//! The fixture is generated from the compiled Kotlin oracle, and `build.rs`
//! turns it into the compiled table. A parity test that only re-reads the
//! fixture would therefore be circular: edit the fixture and both sides change
//! together, so the test keeps passing on wrong data. This module is the
//! second opinion. It carries the properties the retained Kotlin test asserts
//! directly against `PersistedPreferenceKeys`, written down once, so a fixture
//! that stops agreeing with the Kotlin oracle fails here instead of silently
//! agreeing with itself.
//!
//! These are the invariants, not a copy of the table. The table stays
//! generated, so it can never drift into a hand-maintained list.

/// The entry count the retained Kotlin registry pins.
///
/// `shared-domain/src/commonTest/.../settings/PersistedPreferenceRegistrySettingsTest.kt`
/// asserts `assertEquals(682, PersistedPreferenceKeys.size)`. A generated table
/// whose length differs from this has diverged from the Kotlin oracle.
pub const EXPECTED_KEY_COUNT: usize = 682;

/// The one name Kotlin expects to appear under more than one kind.
///
/// DataStore keys on name and type together, so this is the legacy
/// float-to-int migration pair rather than a duplicate. Kotlin pins that it is
/// the *only* such name.
pub const EXPECTED_DUPLICATE_NAMES: &[&str] = &["historyDuration"];

/// Names Kotlin pins explicitly, with the kind it pins for each.
///
/// Taken from `policyKeysKeepTheirPersistedNamesAndKinds` and
/// `registryHoldsEveryGeneratedKeyExactlyOnce`. These are spot checks across
/// the surface, chosen to cover each kind at least once, so a fixture that
/// renames or re-kinds one of them cannot pass unnoticed.
pub const PINNED_KEYS: &[(&str, &str)] = &[
    // BOOLEAN
    ("automixEnabled", "BOOLEAN"),
    ("crossfadeEnabled", "BOOLEAN"),
    ("usbExclusiveAudio", "BOOLEAN"),
    ("bitPerfectUsbOutput", "BOOLEAN"),
    ("apple_music_experience", "BOOLEAN"),
    ("nativeIosInterface", "BOOLEAN"),
    ("desktop_system_window_frame", "BOOLEAN"),
    // STRING
    ("playerDesignStyle", "STRING"),
    ("libraryStyle", "STRING"),
    ("library_source", "STRING"),
    ("desktop_output_device_id", "STRING"),
    ("desktop_app_icon_path", "STRING"),
    ("desktop_hide_to_tray", "BOOLEAN"),
    // FLOAT
    ("uiScaleFactor", "FLOAT"),
    // INT
    ("ios_usb_output_sample_rate", "INT"),
    // LONG
    ("desktop_artwork_seed", "LONG"),
];
