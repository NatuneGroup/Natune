// SPDX-License-Identifier: GPL-3.0-only
//! Geometry and motion constants taken 1:1 from the Kotlin desktop shell.
//!
//! Every value here is copied from a cited file in
//! `shared-ui/src/commonMain/kotlin/moe/rukamori/archivetune/shared/ui/`.
//! The comments name the source so a later diff against the Kotlin tree can
//! verify each one.

/// Desktop shell metrics (`desktop/DesktopShellMetrics.kt`).
pub mod metrics {
    /// Rail expanded / collapsed width (:20, :22).
    pub const RAIL_WIDTH: f32 = 104.0;
    pub const RAIL_COLLAPSED_WIDTH: f32 = 88.0;
    /// Rail item height 60, gap 8 (:32-33).
    pub const RAIL_ITEM_HEIGHT: f32 = 60.0;
    pub const RAIL_ITEM_GAP: f32 = 8.0;
    /// Rail indicator pill 56x32, corner 16 (:34-38).
    pub const RAIL_PILL_W: f32 = 56.0;
    pub const RAIL_PILL_H: f32 = 32.0;
    /// Title bar height 56 (:48).
    pub const TITLE_BAR_HEIGHT: f32 = 56.0;
    /// Search pill height 36 (:53).
    pub const SEARCH_FIELD_HEIGHT: f32 = 36.0;
    /// Player bar height 72 (:77).
    pub const PLAYER_BAR_HEIGHT: f32 = 72.0;
    /// Seek band 6 (:78).
    pub const SEEK_TRACK_HEIGHT: f32 = 6.0;
    /// Player controls row height 66 (:79).
    pub const PLAYER_CONTROLS_HEIGHT: f32 = 66.0;
    /// Player bar artwork 44 (:80).
    pub const PLAYER_BAR_ARTWORK: f32 = 44.0;
    /// Volume slider width 88 (:81).
    pub const VOLUME_WIDTH: f32 = 88.0;
    /// Pane default 360, min 280 (:87-88).
    pub const PANE_WIDTH: f32 = 360.0;
    pub const PANE_MIN_WIDTH: f32 = 280.0;
    /// Pane header 56 (:90).
    pub const PANE_HEADER_HEIGHT: f32 = 56.0;
    /// Content corner 16 (:95).
    pub const CONTENT_CORNER: f32 = 16.0;
    /// Content max width 1200 (:97).
    pub const CONTENT_MAX_WIDTH: f32 = 1200.0;
    /// Expanded player padding 32 (:112).
    pub const EXPANDED_PADDING: f32 = 32.0;
    /// Expanded player column width 648 (:107).
    pub const EXPANDED_COLUMN_WIDTH: f32 = 648.0;
    /// Expanded artwork max 392, min 320 (:108-109).
    pub const EXPANDED_ARTWORK_MAX: f32 = 392.0;
    pub const EXPANDED_ARTWORK_MIN: f32 = 320.0;
    /// Two-column threshold height 560 (:114).
    pub const EXPANDED_TWO_COLUMN_MIN_HEIGHT: f32 = 560.0;
    /// Player bar artwork corner 10 (`DesktopPlayerBar.kt:160`).
    pub const PLAYER_BAR_ARTWORK_CORNER: f32 = 10.0;
    /// Seek band clip corner 4 (`DesktopPlayerBar.kt:334`).
    pub const SEEK_BAND_CORNER: f32 = 4.0;
    /// Seek knob radius at full emphasis 6 (`DesktopPlayerBar.kt:319`).
    pub const SEEK_KNOB_RADIUS: f32 = 6.0;
    /// Transport button sizes: small 36, large 44 (`DesktopPlayerBar.kt:194-271`).
    pub const BUTTON_SMALL: f32 = 36.0;
    pub const BUTTON_LARGE: f32 = 44.0;
    /// Expanded play button 64 (`DesktopExpandedPlayer.kt:262-272`).
    pub const EXPANDED_PLAY_BUTTON: f32 = 64.0;
    /// Icon sizes: small 18, medium 20, large 24 (`theme/Spacing.kt:27-31`).
    pub const ICON_SMALL: f32 = 18.0;
    pub const ICON_MEDIUM: f32 = 20.0;
    pub const ICON_LARGE: f32 = 24.0;
}

/// Spacing tokens (`theme/Spacing.kt:9-15`).
pub mod spacing {
    pub const XXS: f32 = 4.0;
    pub const XS: f32 = 8.0;
    pub const SM: f32 = 16.0;
    pub const MD: f32 = 24.0;
    pub const LG: f32 = 32.0;
}

/// Shape ramp (`theme/ArchiveTuneTheme.kt:52-53`).
pub mod shapes {
    pub const EXTRA_SMALL: f32 = 8.0;
    pub const SMALL: f32 = 12.0;
    pub const MEDIUM: f32 = 16.0;
    pub const LARGE: f32 = 24.0;
    pub const EXTRA_LARGE: f32 = 32.0;
}

/// Player motion spec (`player/PlayerMotionKit.kt:72-88`).
///
/// The Kotlin app uses springs, not bezier curves; there is no `cubicBezier`
/// anywhere in the tree. These are the spring constants it uses.
pub mod motion {
    /// All player crossfades: 160 ms tween (`PlayerMotionKit.kt:73`).
    pub const FADE_MILLIS: f32 = 160.0;
    /// Response spring: damping 1.0, stiffness 900 (:74-75).
    pub const RESPONSE_DAMPING: f32 = 1.0;
    pub const RESPONSE_STIFFNESS: f32 = 900.0;
    /// Settle spring: damping 0.78, stiffness 500 (:76-77).
    pub const SETTLE_DAMPING: f32 = 0.78;
    pub const SETTLE_STIFFNESS: f32 = 500.0;
    /// Press scale 0.92, drag thumb scale 1.4 (:82-83).
    pub const PRESS_SCALE: f32 = 0.92;
    pub const DRAG_THUMB_SCALE: f32 = 1.4;
    /// Play/pause squash: snap to 0.78 then settle (`PlayerControlMotion.kt:145`).
    pub const PLAY_SQUASH: f32 = 0.78;
    /// Seek hover emphasis: band scaleY 1 -> 1.5, knob 0 -> 6 dp
    /// (`DesktopPlayerBar.kt:300-303, 319`).
    pub const SEEK_HOVER_SCALE_Y: f32 = 1.5;
}
