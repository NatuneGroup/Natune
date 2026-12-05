// SPDX-License-Identifier: GPL-3.0-only
//! Player state for the desktop shell.
//!
//! Field names and shapes mirror the Kotlin display projection
//! (`PlayerState`, `shared-ui/.../player/PlayerContract.kt:14-48`) and
//! `PlaybackSnapshot` (`shared-domain/.../playback/PlaybackSnapshot.kt:36-53`),
//! so an FFI boundary can map one-to-one later. For now the shell renders a
//! stand-in track so the UI can be verified without a playback engine.

/// Repeat mode (`PlayerContract.kt:64`).
#[derive(Clone, Copy, Debug, PartialEq, Eq, Default)]
pub enum Repeat {
    #[default]
    Off,
    All,
    One,
}

/// Playback state the surfaces read.
#[derive(Clone, Debug)]
pub struct PlayerState {
    pub title: String,
    pub artist: String,
    pub album: Option<String>,
    pub position_ms: u64,
    pub duration_ms: Option<u64>,
    pub playing: bool,
    pub buffering: bool,
    pub can_previous: bool,
    pub can_next: bool,
    pub can_seek: bool,
    pub shuffle: bool,
    pub repeat: Repeat,
    pub liked: bool,
    /// 0.0..=1.0, None while volume is unknown (the Kotlin app hides the slider).
    pub volume: Option<f32>,
    /// Artwork bytes, decoded by the shell.
    pub artwork: Option<Vec<u8>>,
    /// Queue entries for the side pane.
    pub queue: Vec<QueueEntry>,
    pub lyrics_open: bool,
    pub queue_open: bool,
    /// Current lyrics line index for the synced highlight, if any.
    pub lyrics: Vec<LyricsLine>,
}

#[derive(Clone, Debug)]
pub struct QueueEntry {
    pub title: String,
    pub artist: String,
    pub current: bool,
}

#[derive(Clone, Debug)]
pub struct LyricsLine {
    pub time_ms: u64,
    pub text: String,
}

impl PlayerState {
    /// A stand-in state used until the Rust playback engine lands. The values
    /// are neutral and obviously placeholder; they exist so the shell can be
    /// built and verified without an audio backend.
    pub fn placeholder() -> Self {
        Self {
            title: "Natune".into(),
            artist: "Rust core preview".into(),
            album: None,
            position_ms: 42_000,
            duration_ms: Some(214_000),
            playing: false,
            buffering: false,
            can_previous: true,
            can_next: true,
            can_seek: true,
            shuffle: false,
            repeat: Repeat::Off,
            liked: false,
            volume: Some(0.7),
            artwork: None,
            queue: vec![QueueEntry {
                title: "Placeholder track".into(),
                artist: "Natune".into(),
                current: true,
            }],
            lyrics_open: false,
            queue_open: false,
            lyrics: Vec::new(),
        }
    }

    pub fn fraction(&self) -> f32 {
        match self.duration_ms {
            Some(d) if d > 0 => (self.position_ms as f32 / d as f32).clamp(0.0, 1.0),
            _ => 0.0,
        }
    }

    pub fn current(&self) -> Option<&QueueEntry> {
        self.queue.iter().find(|e| e.current)
    }
}

/// Format a duration as `m:ss` or `h:mm:ss`, matching
/// `formatTrackDuration` (`shared-ui/.../screens/mediainfo/MediaInfoFormatting.kt:9-21`).
pub fn format_track_duration(ms: u64) -> String {
    let total_s = ms / 1000;
    let h = total_s / 3600;
    let m = (total_s % 3600) / 60;
    let s = total_s % 60;
    if h > 0 {
        format!("{h}:{m:02}:{s:02}")
    } else {
        format!("{m}:{s:02}")
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn duration_format_matches_kotlin_rule() {
        assert_eq!(format_track_duration(0), "0:00");
        assert_eq!(format_track_duration(65_000), "1:05");
        assert_eq!(format_track_duration(3_723_000), "1:02:03");
    }

    #[test]
    fn fraction_clamps() {
        let mut s = PlayerState::placeholder();
        assert!((s.fraction() - 42_000.0 / 214_000.0).abs() < 1e-6);
        s.position_ms = u64::MAX;
        assert_eq!(s.fraction(), 1.0);
    }
}
