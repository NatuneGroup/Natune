// SPDX-License-Identifier: GPL-3.0-only
//! The persisted preference registry: the on-disk identity of every setting.
//!
//! A key is a name paired with the kind of value stored under it. DataStore
//! identifies a key by name *and* type together, so two keys sharing a name but
//! differing in kind are distinct entries, and a rename is a data migration.
//! That is why this list is pinned by golden fixtures generated from the
//! Kotlin implementation rather than written by hand: the names are a contract
//! with the preferences users already have on disk.
//!
//! The table is generated from `fixtures/settings-registry.json` at build time
//! by `build.rs`. `tests/parity.rs` compares the generated table against the
//! same fixture field by field, so a stale build cannot pass silently.

/// The value kinds a persisted preference can hold.
#[derive(Clone, Copy, Debug, PartialEq, Eq, Hash)]
pub enum PreferenceKind {
    Boolean,
    String,
    Float,
    Int,
    Long,
    Double,
    StringSet,
}

impl PreferenceKind {
    /// The exact spelling the Kotlin oracle emits.
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Boolean => "BOOLEAN",
            Self::String => "STRING",
            Self::Float => "FLOAT",
            Self::Int => "INT",
            Self::Long => "LONG",
            Self::Double => "DOUBLE",
            Self::StringSet => "STRING_SET",
        }
    }

    /// Parse the oracle's spelling. Unknown input returns `None` rather than a
    /// default, because guessing a kind would silently misread stored values.
    pub fn parse(value: &str) -> Option<Self> {
        match value {
            "BOOLEAN" => Some(Self::Boolean),
            "STRING" => Some(Self::String),
            "FLOAT" => Some(Self::Float),
            "INT" => Some(Self::Int),
            "LONG" => Some(Self::Long),
            "DOUBLE" => Some(Self::Double),
            "STRING_SET" => Some(Self::StringSet),
            _ => None,
        }
    }
}

/// One persisted preference: the on-disk name and the kind of value it stores.
#[derive(Clone, Copy, Debug, PartialEq, Eq, Hash)]
pub struct PreferenceKey {
    pub name: &'static str,
    pub kind: PreferenceKind,
}

/// Every persisted preference, in the order the Kotlin registry declares them.
pub fn persisted_preference_keys() -> Vec<PreferenceKey> {
    KEY_TABLE
        .iter()
        .map(|(name, kind)| PreferenceKey {
            name,
            kind: PreferenceKind::parse(kind).expect("build.rs validates every kind"),
        })
        .collect()
}

/// Names that legitimately appear under more than one kind. DataStore keys on
/// name and type together, so these are the legacy migration pairs the Kotlin
/// registry deliberately keeps, not duplicates.
pub fn duplicate_names(keys: &[PreferenceKey]) -> Vec<(&str, Vec<PreferenceKind>)> {
    let mut by_name: Vec<(&str, Vec<PreferenceKind>)> = Vec::new();
    for key in keys {
        match by_name.iter_mut().find(|(name, _)| *name == key.name) {
            Some((_, kinds)) => kinds.push(key.kind),
            None => by_name.push((key.name, vec![key.kind])),
        }
    }
    by_name
        .into_iter()
        .filter(|(_, kinds)| kinds.len() > 1)
        .collect()
}

/// True when no two entries share both name and kind. A violation would mean
/// two keys collide in the store.
pub fn identities_are_unique(keys: &[PreferenceKey]) -> bool {
    let mut seen = std::collections::HashSet::new();
    keys.iter().all(|key| seen.insert((key.name, key.kind)))
}

pub mod oracle;

// The generated table: `(name, kind spelling)` pairs in registry order,
// produced by `build.rs` from `fixtures/settings-registry.json`.
include!(concat!(env!("OUT_DIR"), "/registry_table.rs"));

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn the_table_is_not_empty() {
        assert!(!KEY_TABLE.is_empty(), "build.rs produced an empty registry");
    }

    #[test]
    fn every_kind_round_trips_through_its_spelling() {
        for (_, kind) in KEY_TABLE {
            let parsed = PreferenceKind::parse(kind);
            assert_eq!(parsed.map(|k| k.as_str()), Some(*kind));
        }
    }
}
