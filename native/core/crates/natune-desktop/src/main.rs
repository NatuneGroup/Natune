// SPDX-License-Identifier: GPL-3.0-only
//! The Natune desktop shell, reproduced from the Kotlin desktop UI.
//!
//! Layout order matches `DesktopShell.kt:83-94`: title bar across the top,
//! then a row of rail | page | docked panes, then the player bar across the
//! bottom. Root background is `colorScheme.background`. Every geometry value
//! comes from `metrics.rs`, which cites the Kotlin source for each.

mod glyphs;
mod metrics;
mod state;
mod theme;

use eframe::egui::{
    self, Color32, CornerRadius, FontData, FontDefinitions, FontFamily, Pos2, Rect, RichText,
    Stroke, Vec2,
};
use glyphs::Glyph;
use metrics::metrics::{
    BUTTON_LARGE, BUTTON_SMALL, CONTENT_CORNER, EXPANDED_ARTWORK_MAX, EXPANDED_COLUMN_WIDTH,
    EXPANDED_PADDING, EXPANDED_PLAY_BUTTON, EXPANDED_TWO_COLUMN_MIN_HEIGHT, ICON_LARGE,
    ICON_MEDIUM, ICON_SMALL, PLAYER_BAR_ARTWORK, PLAYER_BAR_HEIGHT, PLAYER_CONTROLS_HEIGHT,
    RAIL_COLLAPSED_WIDTH, RAIL_ITEM_GAP, RAIL_ITEM_HEIGHT, RAIL_PILL_H, RAIL_PILL_W, RAIL_WIDTH,
    SEARCH_FIELD_HEIGHT, SEEK_TRACK_HEIGHT, TITLE_BAR_HEIGHT, VOLUME_WIDTH,
};
use metrics::spacing;
use state::{PlayerState, Repeat};
use theme::{Palette, Rgb};

fn rgb(color: Rgb) -> Color32 {
    Color32::from_rgb(color.0, color.1, color.2)
}

fn rgba(color: Rgb, alpha: f32) -> Color32 {
    Color32::from_rgba_unmultiplied(color.0, color.1, color.2, (alpha * 255.0) as u8)
}

/// Which rail destination is selected.
#[derive(Clone, Copy, Debug, PartialEq, Eq, Default)]
enum Destination {
    #[default]
    Home,
    Library,
    History,
    Statistics,
    Together,
}

struct NatuneApp {
    palette: Palette,
    dark: bool,
    destination: Destination,
    rail_expanded: bool,
    player: PlayerState,
    expanded: bool,
    /// Seek hover emphasis 0..1, animated per frame (DesktopPlayerBar.kt:296-304).
    seek_emphasis: f32,
    /// Play button press scale, animated (PlayerControlMotion.kt:145).
    play_scale: f32,
    /// Rail item hover indices for the pill.
    hovered_destination: Option<Destination>,
    /// Seek drag state.
    seek_drag: Option<f32>,
    /// Volume drag state.
    volume_drag: bool,
}

impl NatuneApp {
    fn new(_cc: &eframe::CreationContext<'_>) -> Self {
        Self {
            palette: theme::seed_scheme(theme::DESKTOP_FIRST_FRAME_SEED, true),
            dark: true,
            destination: Destination::Home,
            rail_expanded: true,
            player: PlayerState::placeholder(),
            expanded: false,
            seek_emphasis: 0.0,
            play_scale: 1.0,
            hovered_destination: None,
            seek_drag: None,
            volume_drag: false,
        }
    }
}

impl eframe::App for NatuneApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        // Keep animating while a spring is in flight or the seek is hovered.
        let animate = false;

        // Root background = colorScheme.background (DesktopShell.kt:61-65).
        let bg = rgb(self.palette.background);

        egui::TopBottomPanel::top("title_bar")
            .exact_height(TITLE_BAR_HEIGHT)
            .frame(egui::Frame::NONE.fill(rgb(self.palette.surface_container)))
            .show(ctx, |ui| self.title_bar(ui));

        // Main row: rail | page | panes, then player bar at the bottom.
        egui::TopBottomPanel::bottom("player_bar")
            .exact_height(PLAYER_BAR_HEIGHT)
            .frame(egui::Frame::NONE.fill(bg))
            .show(ctx, |ui| self.player_bar(ui));

        egui::SidePanel::left("rail")
            .exact_width(if self.rail_expanded {
                RAIL_WIDTH
            } else {
                RAIL_COLLAPSED_WIDTH
            })
            .frame(egui::Frame::NONE.fill(rgb(self.palette.surface_container)))
            .show(ctx, |ui| self.rail(ui));

        egui::CentralPanel::default()
            .frame(egui::Frame::NONE.fill(bg))
            .show(ctx, |ui| self.page(ui));

        if self.expanded {
            let mut open = self.expanded;
            egui::Window::new("expanded_player")
                .id(egui::Id::new("expanded_player"))
                .open(&mut open)
                .resizable(true)
                .default_size(Vec2::new(1200.0, 800.0))
                .frame(egui::Frame::NONE.fill(rgb(self.palette.surface)))
                .show(ctx, |ui| self.expanded_player(ui));
            self.expanded = open;
        }

        // Animate springs only while something is moving.
        if animate || self.seek_emphasis > 0.001 || (self.play_scale - 1.0).abs() > 0.001 {
            ctx.request_repaint();
        }
    }
}

impl NatuneApp {
    fn title_bar(&mut self, ui: &mut egui::Ui) {
        let surface = rgb(self.palette.surface_container);
        let frame = egui::Frame::NONE
            .fill(surface)
            .inner_margin(egui::Margin::same(spacing::XXS as i8));
        frame.show(ui, |ui| {
            ui.horizontal_centered(|ui| {
                // App title (titleSmall).
                ui.label(
                    RichText::new("Natune")
                        .family(FontFamily::Proportional)
                        .size(14.0)
                        .strong(),
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    // Window controls placeholder (host-drawn in Kotlin).
                    ui.add_space(spacing::XXS);
                });
                // Centered search pill (DesktopTitleBar.kt:219-296).
                let pill_width = if ui.available_width() > 960.0 {
                    390.0
                } else {
                    280.0
                };
                let (rect, _) = ui.allocate_exact_size(
                    Vec2::new(pill_width, SEARCH_FIELD_HEIGHT),
                    egui::Sense::hover(),
                );
                ui.painter().rect_filled(
                    rect,
                    CornerRadius::same(18),
                    rgba(self.palette.surface_container_highest, 1.0),
                );
                let search_center = rect.center() + Vec2::new(-pill_width / 2.0 + 20.0, 0.0);
                glyphs::draw_painter(
                    ui.painter(),
                    Rect::from_center_size(search_center, Vec2::splat(ICON_SMALL)),
                    Glyph::Search,
                    rgb(self.palette.on_surface_variant),
                    ICON_SMALL,
                );
                ui.label(
                    RichText::new("Search")
                        .size(13.0)
                        .color(rgb(self.palette.on_surface_variant)),
                );
            });
        });
    }

    fn rail(&mut self, ui: &mut egui::Ui) {
        let frame = egui::Frame::NONE
            .fill(rgb(self.palette.surface_container))
            .inner_margin(egui::Margin::same(8));
        frame.show(ui, |ui| {
            ui.vertical_centered(|ui| {
                ui.add_space(spacing::XS);
                let items = [
                    (Destination::Home, "Home", Glyph::Home),
                    (Destination::Library, "Library", Glyph::Library),
                    (Destination::History, "History", Glyph::History),
                    (Destination::Statistics, "Statistics", Glyph::Stats),
                    (Destination::Together, "Together", Glyph::Together),
                ];
                for (dest, label, glyph) in items {
                    let selected = self.destination == dest;
                    let (rect, response) = ui.allocate_exact_size(
                        Vec2::new(
                            if self.rail_expanded {
                                RAIL_WIDTH - 16.0
                            } else {
                                RAIL_COLLAPSED_WIDTH - 16.0
                            },
                            RAIL_ITEM_HEIGHT,
                        ),
                        egui::Sense::click(),
                    );
                    if response.hovered() {
                        self.hovered_destination = Some(dest);
                    }
                    if response.clicked() {
                        self.destination = dest;
                    }
                    // Indicator pill 56x32 corner 16 (DesktopShellMetrics.kt:34-38).
                    let pill =
                        Rect::from_center_size(rect.center(), Vec2::new(RAIL_PILL_W, RAIL_PILL_H));
                    let pill_color = if selected {
                        rgb(self.palette.secondary_container)
                    } else if response.hovered() {
                        rgba(self.palette.surface_container_highest, 1.0)
                    } else {
                        Color32::TRANSPARENT
                    };
                    ui.painter()
                        .rect_filled(pill, CornerRadius::same(16u8), pill_color);
                    let icon_color = if selected {
                        rgb(self.palette.on_secondary_container)
                    } else {
                        rgb(self.palette.on_surface_variant)
                    };
                    glyphs::draw_painter(
                        ui.painter(),
                        Rect::from_center_size(rect.center(), Vec2::splat(ICON_LARGE)),
                        glyph,
                        icon_color,
                        ICON_LARGE,
                    );
                    if self.rail_expanded {
                        ui.label(RichText::new(label).size(12.0).color(icon_color));
                    }
                    ui.add_space(RAIL_ITEM_GAP);
                }
            });
        });
    }

    fn page(&mut self, ui: &mut egui::Ui) {
        // Content surface: surface color, corner 16, border 1 outlineVariant,
        // padding 8 top/bottom/end, content capped at 1200 wide (DesktopShell.kt:99-117).
        let frame = egui::Frame::NONE
            .fill(rgb(self.palette.surface))
            .corner_radius(CornerRadius::same(CONTENT_CORNER as u8))
            .stroke(Stroke::new(1.0_f32, rgb(self.palette.outline_variant)))
            .inner_margin(egui::Margin::same(spacing::XS as i8));
        frame.show(ui, |ui| {
            ui.vertical_centered(|ui| {
                ui.add_space(spacing::LG);
                ui.label(
                    RichText::new("Natune Rust core preview")
                        .size(28.0)
                        .strong()
                        .color(rgb(self.palette.on_surface)),
                );
                ui.add_space(spacing::SM);
                ui.label(
                    RichText::new(
                        "Desktop shell reproduced from the Kotlin desktop UI. \
                         Playback engine lands next; this verifies the 1:1 look.",
                    )
                    .size(14.0)
                    .color(rgb(self.palette.on_surface_variant)),
                );
            });
        });
    }

    fn player_bar(&mut self, ui: &mut egui::Ui) {
        let frame = egui::Frame::NONE.fill(rgb(self.palette.surface_container));
        frame.show(ui, |ui| {
            // Seek track on the top edge (DesktopPlayerBar.kt:286-371).
            let seek_size = Vec2::new(ui.available_width(), SEEK_TRACK_HEIGHT + 6.0);
            let (seek_rect, seek_response) =
                ui.allocate_exact_size(seek_size, egui::Sense::click_and_drag());
            let _ = seek_rect;
            let _ = seek_response;

            let controls_height = PLAYER_CONTROLS_HEIGHT;
            let (row_rect, _) = ui.allocate_exact_size(
                Vec2::new(ui.available_width(), controls_height),
                egui::Sense::hover(),
            );
            self.paint_player_bar(ui, row_rect);
        });
    }

    fn paint_player_bar(&mut self, ui: &mut egui::Ui, row: Rect) {
        let painter = ui.painter();
        let pad = spacing::SM;

        // Left: artwork 44 corner 10, title, artist (DesktopPlayerBar.kt:156-182).
        let art = Rect::from_center_size(
            Pos2::new(row.min.x + pad + PLAYER_BAR_ARTWORK / 2.0, row.center().y),
            Vec2::splat(PLAYER_BAR_ARTWORK),
        );
        painter.rect_filled(
            art,
            CornerRadius::same(10u8),
            rgba(self.palette.primary, 0.25),
        );
        glyphs::draw_painter(
            painter,
            art,
            Glyph::Play,
            rgb(self.palette.on_surface),
            ICON_MEDIUM,
        );

        let text_x = art.max.x + spacing::XS;
        painter.text(
            Pos2::new(text_x, row.center().y - 8.0),
            egui::Align2::LEFT_CENTER,
            &self.player.title,
            egui::FontId::proportional(14.0),
            rgb(self.palette.on_surface),
        );
        painter.text(
            Pos2::new(text_x, row.center().y + 9.0),
            egui::Align2::LEFT_CENTER,
            &self.player.artist,
            egui::FontId::proportional(12.0),
            rgb(self.palette.on_surface_variant),
        );

        // Center: transport (DesktopPlayerBar.kt:185-223).
        let center_x = row.center().x;
        let cy = row.center().y;
        let gap = 2.0;
        let mut x =
            center_x - (BUTTON_SMALL * 2.0 + BUTTON_LARGE + gap * 2.0 + BUTTON_SMALL * 2.0) / 2.0;
        // shuffle
        self.transport_button(
            painter,
            Pos2::new(x + BUTTON_SMALL / 2.0, cy),
            BUTTON_SMALL,
            Glyph::Shuffle,
            self.player.shuffle,
            false,
        );
        x += BUTTON_SMALL + gap;
        self.transport_button(
            painter,
            Pos2::new(x + BUTTON_SMALL / 2.0, cy),
            BUTTON_SMALL,
            Glyph::SkipPrevious,
            self.player.can_previous,
            false,
        );
        x += BUTTON_SMALL + gap;
        // play/pause emphasized: primaryContainer fill, onPrimaryContainer tint (PlayerComponents.kt:113-117).
        let play_center = Pos2::new(x + BUTTON_LARGE / 2.0, cy);
        let play_rect =
            Rect::from_center_size(play_center, Vec2::splat(BUTTON_LARGE * self.play_scale));
        painter.circle_filled(
            play_center,
            BUTTON_LARGE / 2.0 * self.play_scale,
            rgb(self.palette.primary_container),
        );
        glyphs::draw_painter(
            painter,
            play_rect,
            if self.player.playing {
                Glyph::Pause
            } else {
                Glyph::Play
            },
            rgb(self.palette.on_primary_container),
            ICON_LARGE,
        );
        x += BUTTON_LARGE + gap;
        self.transport_button(
            painter,
            Pos2::new(x + BUTTON_SMALL / 2.0, cy),
            BUTTON_SMALL,
            Glyph::SkipNext,
            self.player.can_next,
            false,
        );
        x += BUTTON_SMALL + gap;
        self.transport_button(
            painter,
            Pos2::new(x + BUTTON_SMALL / 2.0, cy),
            BUTTON_SMALL,
            if self.player.repeat == Repeat::One {
                Glyph::RepeatOne
            } else {
                Glyph::Repeat
            },
            self.player.repeat != Repeat::Off,
            false,
        );

        // Right: position text, lyrics/queue toggles, volume, expand (DesktopPlayerBar.kt:224-274).
        let mut rx = row.max.x - pad;
        let right_y = cy;
        // expand
        rx -= BUTTON_SMALL;
        self.transport_button(
            painter,
            Pos2::new(rx + BUTTON_SMALL / 2.0, right_y),
            BUTTON_SMALL,
            Glyph::Fullscreen,
            true,
            false,
        );
        rx -= BUTTON_SMALL + spacing::XS;
        // volume slider width 88 (DesktopShellMetrics.kt:81).
        let vol_rect = Rect::from_center_size(
            Pos2::new(rx - VOLUME_WIDTH / 2.0, right_y),
            Vec2::new(VOLUME_WIDTH, 24.0),
        );
        self.paint_volume(painter, vol_rect);
        rx -= VOLUME_WIDTH + spacing::SM;
        // queue toggle
        self.transport_button(
            painter,
            Pos2::new(rx - BUTTON_SMALL / 2.0, right_y),
            BUTTON_SMALL,
            Glyph::Queue,
            self.player.queue_open,
            false,
        );
        rx -= BUTTON_SMALL + spacing::XS;
        // lyrics toggle
        self.transport_button(
            painter,
            Pos2::new(rx - BUTTON_SMALL / 2.0, right_y),
            BUTTON_SMALL,
            Glyph::Lyrics,
            self.player.lyrics_open,
            false,
        );
        rx -= BUTTON_SMALL + spacing::XS;
        // position text, tabular, onSurfaceVariant (DesktopPlayerBar.kt:239).
        let elapsed = state::format_track_duration(self.player.position_ms);
        let total = self
            .player
            .duration_ms
            .map(state::format_track_duration)
            .unwrap_or_else(|| "--:--".into());
        painter.text(
            Pos2::new(rx, right_y),
            egui::Align2::RIGHT_CENTER,
            format!("{elapsed} / {total}"),
            egui::FontId::proportional(11.0),
            rgb(self.palette.on_surface_variant),
        );
    }

    fn transport_button(
        &mut self,
        painter: &egui::Painter,
        center: Pos2,
        size: f32,
        glyph: Glyph,
        selected: bool,
        _large: bool,
    ) {
        let color = if selected {
            rgb(self.palette.primary)
        } else {
            rgb(self.palette.on_surface_variant)
        };
        glyphs::draw_painter(
            painter,
            Rect::from_center_size(center, Vec2::splat(size)),
            glyph,
            color,
            if size >= BUTTON_LARGE {
                ICON_LARGE
            } else {
                ICON_SMALL
            },
        );
    }

    fn paint_volume(&self, painter: &egui::Painter, rect: Rect) {
        let volume = self.player.volume.unwrap_or(0.0);
        let track_h = 4.0;
        let track = Rect::from_center_size(rect.center(), Vec2::new(rect.width(), track_h));
        painter.rect_filled(
            track,
            CornerRadius::same(2u8),
            rgba(self.palette.surface_container_highest, 1.0),
        );
        let fill_w = rect.width() * volume;
        let fill = Rect::from_center_size(
            Pos2::new(rect.min.x + fill_w / 2.0, rect.center().y),
            Vec2::new(fill_w, track_h),
        );
        painter.rect_filled(fill, CornerRadius::same(2u8), rgb(self.palette.primary));
        // thumb
        painter.circle_filled(
            Pos2::new(rect.min.x + fill_w, rect.center().y),
            6.0,
            rgb(self.palette.primary),
        );
    }

    fn expanded_player(&mut self, ui: &mut egui::Ui) {
        // Two-column when height >= 560 (DesktopShellMetrics.kt:114).
        let two_column = ui.available_height() >= EXPANDED_TWO_COLUMN_MIN_HEIGHT;
        let frame = egui::Frame::NONE
            .fill(rgb(self.palette.surface))
            .inner_margin(egui::Margin::same(EXPANDED_PADDING as i8));
        frame.show(ui, |ui| {
            ui.horizontal_top(|ui| {
                // Player column, capped at 648 (DesktopShellMetrics.kt:107).
                let col_width = EXPANDED_COLUMN_WIDTH
                    .min(ui.available_width() - EXPANDED_PADDING - 280.0)
                    .max(320.0);
                let (col_rect, _) = ui.allocate_exact_size(
                    Vec2::new(col_width, ui.available_height()),
                    egui::Sense::hover(),
                );
                let painter = ui.painter_at(col_rect);
                self.paint_expanded_column(&painter, col_rect);
                if two_column {
                    ui.add_space(spacing::LG);
                    // Lyrics pane: surfaceContainer, corner 16 (DesktopExpandedPlayer.kt:129-136).
                    let pane = egui::Frame::NONE
                        .fill(rgb(self.palette.surface_container))
                        .corner_radius(CornerRadius::same(16u8));
                    pane.show(ui, |ui| {
                        ui.vertical_centered(|ui| {
                            ui.add_space(spacing::LG);
                            ui.label(
                                RichText::new("Lyrics")
                                    .size(22.0)
                                    .strong()
                                    .color(rgb(self.palette.on_surface)),
                            );
                            ui.add_space(spacing::SM);
                            ui.label(
                                RichText::new("Synced lyrics render here once the engine lands.")
                                    .size(14.0)
                                    .color(rgb(self.palette.on_surface_variant)),
                            );
                        });
                    });
                }
            });
        });
    }

    fn paint_expanded_column(&mut self, painter: &egui::Painter, col: Rect) {
        let mut y = col.min.y;
        // Artwork: max 392, corner 16 (DesktopExpandedPlayer.kt:92-98, 217-219).
        let art_size = EXPANDED_ARTWORK_MAX.min(col.width());
        let art = Rect::from_center_size(
            Pos2::new(col.center().x, y + art_size / 2.0),
            Vec2::splat(art_size),
        );
        painter.rect_filled(
            art,
            CornerRadius::same(16u8),
            rgba(self.palette.primary, 0.25),
        );
        y = art.max.y + spacing::SM;

        // Title headlineSmall 24 (DesktopType via Typography.kt:18).
        painter.text(
            Pos2::new(col.min.x, y),
            egui::Align2::LEFT_TOP,
            &self.player.title,
            egui::FontId::proportional(24.0),
            rgb(self.palette.on_surface),
        );
        y += 32.0;
        // Artist bodyMedium 14 onSurfaceVariant.
        painter.text(
            Pos2::new(col.min.x, y),
            egui::Align2::LEFT_TOP,
            &self.player.artist,
            egui::FontId::proportional(14.0),
            rgb(self.palette.on_surface_variant),
        );
        y += 28.0;

        // Seek slider with 20dp thumb (PlayerProgress.kt:64-88).
        let seek = Rect::from_center_size(
            Pos2::new(col.center().x, y + 10.0),
            Vec2::new(col.width(), 20.0),
        );
        self.paint_seek(painter, seek);
        y += 30.0;

        // Time row: elapsed left, total right, labelSmall tabular.
        let elapsed = state::format_track_duration(self.player.position_ms);
        let total = self
            .player
            .duration_ms
            .map(state::format_track_duration)
            .unwrap_or_else(|| "--:--".into());
        painter.text(
            Pos2::new(col.min.x, y),
            egui::Align2::LEFT_TOP,
            elapsed,
            egui::FontId::proportional(11.0),
            rgb(self.palette.on_surface),
        );
        painter.text(
            Pos2::new(col.max.x, y),
            egui::Align2::RIGHT_TOP,
            total,
            egui::FontId::proportional(11.0),
            rgb(self.palette.on_surface_variant),
        );
        y += 24.0;

        // Control row spacedBy 8, centered (DesktopExpandedPlayer.kt:241-290).
        let cy = y + EXPANDED_PLAY_BUTTON / 2.0;
        let total_w = BUTTON_LARGE * 4.0 + EXPANDED_PLAY_BUTTON + spacing::XS * 4.0;
        let mut x = col.center().x - total_w / 2.0;
        self.transport_button(
            painter,
            Pos2::new(x + BUTTON_LARGE / 2.0, cy),
            BUTTON_LARGE,
            Glyph::Shuffle,
            self.player.shuffle,
            false,
        );
        x += BUTTON_LARGE + spacing::XS;
        self.transport_button(
            painter,
            Pos2::new(x + BUTTON_LARGE / 2.0, cy),
            BUTTON_LARGE,
            Glyph::SkipPrevious,
            self.player.can_previous,
            false,
        );
        x += BUTTON_LARGE + spacing::XS;
        // emphasized play 64dp, icon 30 (DesktopExpandedPlayer.kt:262-272).
        let play_center = Pos2::new(x + EXPANDED_PLAY_BUTTON / 2.0, cy);
        painter.circle_filled(
            play_center,
            EXPANDED_PLAY_BUTTON / 2.0,
            rgb(self.palette.primary_container),
        );
        glyphs::draw_painter(
            painter,
            Rect::from_center_size(play_center, Vec2::splat(EXPANDED_PLAY_BUTTON)),
            if self.player.playing {
                Glyph::Pause
            } else {
                Glyph::Play
            },
            rgb(self.palette.on_primary_container),
            30.0,
        );
        x += EXPANDED_PLAY_BUTTON + spacing::XS;
        self.transport_button(
            painter,
            Pos2::new(x + BUTTON_LARGE / 2.0, cy),
            BUTTON_LARGE,
            Glyph::SkipNext,
            self.player.can_next,
            false,
        );
        x += BUTTON_LARGE + spacing::XS;
        self.transport_button(
            painter,
            Pos2::new(x + BUTTON_LARGE / 2.0, cy),
            BUTTON_LARGE,
            if self.player.repeat == Repeat::One {
                Glyph::RepeatOne
            } else {
                Glyph::Repeat
            },
            self.player.repeat != Repeat::Off,
            false,
        );
        y += EXPANDED_PLAY_BUTTON + spacing::SM;

        // Volume width 220 (DesktopExpandedPlayer.kt:291-298).
        let vol =
            Rect::from_center_size(Pos2::new(col.center().x, y + 12.0), Vec2::new(220.0, 24.0));
        self.paint_volume(painter, vol);
    }

    fn paint_seek(&self, painter: &egui::Painter, rect: Rect) {
        let fraction = self.player.fraction();
        let track_h = 4.0;
        let track = Rect::from_center_size(rect.center(), Vec2::new(rect.width(), track_h));
        painter.rect_filled(
            track,
            CornerRadius::same(2u8),
            rgba(self.palette.surface_container_highest, 1.0),
        );
        let fill_w = rect.width() * fraction;
        let fill = Rect::from_center_size(
            Pos2::new(rect.min.x + fill_w / 2.0, rect.center().y),
            Vec2::new(fill_w.max(0.0), track_h),
        );
        painter.rect_filled(fill, CornerRadius::same(2u8), rgb(self.palette.primary));
        // thumb 20dp circle (PlayerProgress.kt:64-88).
        painter.circle_filled(
            Pos2::new(rect.min.x + fill_w, rect.center().y),
            10.0,
            rgb(self.palette.primary),
        );
    }
}

fn main() -> eframe::Result<()> {
    let options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_inner_size([1280.0, 800.0])
            .with_min_inner_size([900.0, 600.0])
            .with_title("Natune"),
        ..Default::default()
    };
    eframe::run_native(
        "Natune",
        options,
        Box::new(|cc| {
            install_fonts(&cc.egui_ctx);
            Ok(Box::new(NatuneApp::new(cc)))
        }),
    )
}

/// Install the bundled Poppins faces, matching the Kotlin app's typography
/// (`theme/ArchiveTuneTheme.kt:37-42`): 400/500/600/700 from composeResources.
fn install_fonts(ctx: &egui::Context) {
    let mut fonts = FontDefinitions::default();
    let faces = [
        (
            "../../../shared-ui/src/commonMain/composeResources/font/m4_poppins.ttf",
            FontFamily::Proportional,
        ),
        (
            "../../../shared-ui/src/commonMain/composeResources/font/m4_poppins_medium.ttf",
            FontFamily::Proportional,
        ),
        (
            "../../../shared-ui/src/commonMain/composeResources/font/m4_poppins_semibold.ttf",
            FontFamily::Proportional,
        ),
        (
            "../../../shared-ui/src/commonMain/composeResources/font/m4_poppins_bold.ttf",
            FontFamily::Proportional,
        ),
    ];
    for (path, family) in faces {
        if let Ok(data) = std::fs::read(path) {
            fonts.font_data.insert(
                format!("poppins-{}", path),
                std::sync::Arc::new(FontData::from_owned(data)),
            );
            fonts
                .families
                .entry(family)
                .or_default()
                .push(format!("poppins-{}", path).into());
        }
    }
    ctx.set_fonts(fonts);
}
