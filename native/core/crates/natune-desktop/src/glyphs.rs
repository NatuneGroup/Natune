// SPDX-License-Identifier: GPL-3.0-only
//! Solar-icon and custom vector glyphs used by the player surfaces.
//!
//! The Kotlin app draws its transport glyphs from Solar Icons by 480 Design
//! (`solar_*`) plus custom `reference_*` vectors, not Material Symbols
//! (`PlayerComponents.kt:182-218`, `PlayerGlyphResources.kt`). This module
//! redraws the ones the desktop shell needs as egui `PathShape`s so the shell
//! does not depend on the icon pack's binary assets. Each path is a simplified
//! outline of the corresponding drawable; the comment names the source drawable.
//!
//! Paths are drawn in a 24x24 unit box and scaled by the caller.

use egui::epaint::PathShape;
use egui::{Color32, Pos2, Rect, Shape, Stroke, StrokeKind, Vec2};

/// Which glyph to draw.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Glyph {
    Play,
    Pause,
    SkipPrevious,
    SkipNext,
    Shuffle,
    Repeat,
    RepeatOne,
    Heart,
    HeartFilled,
    Lyrics,
    Queue,
    Fullscreen,
    Close,
    Volume,
    Search,
    Settings,
    Home,
    Library,
    History,
    Stats,
    Together,
    Expand,
    Collapse,
}

/// Draw a glyph centered in `rect`, colored `color`, at the given icon size.
pub fn draw_painter(painter: &egui::Painter, rect: Rect, glyph: Glyph, color: Color32, size: f32) {
    let center = rect.center();
    let s = size / 24.0;
    let mut shapes: Vec<Shape> = vec![];
    match glyph {
        Glyph::Play => {
            // reference_player_play: right-pointing triangle.
            let p = [
                pt(center, -8.0, -10.0, s),
                pt(center, 10.0, 0.0, s),
                pt(center, -8.0, 10.0, s),
            ];
            shapes.push(Shape::Path(PathShape::convex_polygon(
                p.to_vec(),
                color,
                Stroke::NONE,
            )));
        }
        Glyph::Pause => {
            // reference_player_pause: two bars.
            let bar = |x: f32| {
                vec![Rect::from_two_pos(
                    Pos2::new(center.x + (x - 6.0) * s, center.y - 9.0 * s),
                    Pos2::new(center.x + (x - 1.0) * s, center.y + 9.0 * s),
                )]
            };
            shapes.push(Shape::rect_filled(
                Rect::from_two_pos(
                    Pos2::new(center.x - 6.0 * s, center.y - 9.0 * s),
                    Pos2::new(center.x - 1.0 * s, center.y + 9.0 * s),
                ),
                2.0 * s,
                color,
            ));
            shapes.push(Shape::rect_filled(
                Rect::from_two_pos(
                    Pos2::new(center.x + 1.0 * s, center.y - 9.0 * s),
                    Pos2::new(center.x + 6.0 * s, center.y + 9.0 * s),
                ),
                2.0 * s,
                color,
            ));
            let _ = bar;
        }
        Glyph::SkipPrevious => {
            // reference_player_skip_previous: bar + left triangle.
            shapes.push(Shape::rect_filled(
                Rect::from_two_pos(
                    Pos2::new(center.x - 8.0 * s, center.y - 8.0 * s),
                    Pos2::new(center.x - 5.0 * s, center.y + 8.0 * s),
                ),
                1.0 * s,
                color,
            ));
            let p = [
                pt(center, 8.0, -8.0, s),
                pt(center, -2.0, 0.0, s),
                pt(center, 8.0, 8.0, s),
            ];
            shapes.push(Shape::Path(PathShape::convex_polygon(
                p.to_vec(),
                color,
                Stroke::NONE,
            )));
        }
        Glyph::SkipNext => {
            // reference_player_skip_next: right triangle + bar.
            let p = [
                pt(center, -8.0, -8.0, s),
                pt(center, 2.0, 0.0, s),
                pt(center, -8.0, 8.0, s),
            ];
            shapes.push(Shape::Path(PathShape::convex_polygon(
                p.to_vec(),
                color,
                Stroke::NONE,
            )));
            shapes.push(Shape::rect_filled(
                Rect::from_two_pos(
                    Pos2::new(center.x + 5.0 * s, center.y - 8.0 * s),
                    Pos2::new(center.x + 8.0 * s, center.y + 8.0 * s),
                ),
                1.0 * s,
                color,
            ));
        }
        Glyph::Shuffle => {
            // solar_shuffle: two crossing arrows. Drawn as two chevrons.
            let stroke = Stroke::new(2.0 * s, color);
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    pt(center, -8.0, -5.0, s),
                    pt(center, 0.0, -5.0, s),
                    pt(center, 8.0, 5.0, s),
                ],
                stroke,
            )));
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    pt(center, -8.0, 5.0, s),
                    pt(center, 0.0, 5.0, s),
                    pt(center, 8.0, -5.0, s),
                ],
                stroke,
            )));
            // arrow heads
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    pt(center, 5.0, 2.0, s),
                    pt(center, 8.0, 5.0, s),
                    pt(center, 5.0, 8.0, s),
                ],
                stroke,
            )));
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    pt(center, 5.0, -8.0, s),
                    pt(center, 8.0, -5.0, s),
                    pt(center, 5.0, -2.0, s),
                ],
                stroke,
            )));
        }
        Glyph::Repeat | Glyph::RepeatOne => {
            // solar_repeat / solar_repeat_one: a loop with arrow heads.
            let stroke = Stroke::new(2.0 * s, color);
            let r = 7.0 * s;
            shapes.push(Shape::circle_stroke(center, r, stroke));
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    pt(center, 4.0, -7.0, s),
                    pt(center, 8.0, -5.0, s),
                    pt(center, 5.0, -2.0, s),
                ],
                stroke,
            )));
            if glyph == Glyph::RepeatOne {
                painter.circle_filled(center, 2.5 * s, color);
            }
        }
        Glyph::Heart | Glyph::HeartFilled => {
            // solar_heart_bold / solar_heart_linear: a heart.
            let fill = if glyph == Glyph::HeartFilled {
                color
            } else {
                Color32::TRANSPARENT
            };
            let stroke = Stroke::new(1.8 * s, color);
            let c = center;
            let pts = vec![
                pt(c, 0.0, 8.0, s),
                pt(c, -8.0, 0.0, s),
                pt(c, -5.0, -6.0, s),
                pt(c, 0.0, -3.0, s),
                pt(c, 5.0, -6.0, s),
                pt(c, 8.0, 0.0, s),
            ];
            shapes.push(Shape::Path(PathShape::convex_polygon(
                pts.to_vec(),
                fill,
                stroke,
            )));
        }
        Glyph::Lyrics => {
            // solar_lyrics: three lines of text.
            let stroke = Stroke::new(2.0 * s, color);
            for (i, w) in [14.0f32, 10.0, 12.0].into_iter().enumerate() {
                let y = center.y + (i as f32 - 1.0) * 5.0 * s;
                shapes.push(Shape::Path(PathShape::line(
                    vec![
                        Pos2::new(center.x - w * s / 2.0, y),
                        Pos2::new(center.x + w * s / 2.0, y),
                    ],
                    stroke,
                )));
            }
        }
        Glyph::Queue => {
            // reference_player_queue_music: lines with a note.
            let stroke = Stroke::new(2.0 * s, color);
            for i in 0..3 {
                let y = center.y + (i as f32 - 1.0) * 5.0 * s;
                shapes.push(Shape::Path(PathShape::line(
                    vec![
                        Pos2::new(center.x - 7.0 * s, y),
                        Pos2::new(center.x + 3.0 * s, y),
                    ],
                    stroke,
                )));
            }
            shapes.push(Shape::circle_stroke(
                Pos2::new(center.x + 6.0 * s, center.y + 5.0 * s),
                2.5 * s,
                stroke,
            ));
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    Pos2::new(center.x + 8.5 * s, center.y + 5.0 * s),
                    Pos2::new(center.x + 8.5 * s, center.y - 4.0 * s),
                ],
                stroke,
            )));
        }
        Glyph::Fullscreen => {
            // solar_fullscreen_linear: four corner brackets.
            let stroke = Stroke::new(2.0 * s, color);
            let d = 7.0 * s;
            let l = 3.5 * s;
            for (sx, sy) in [(-1.0, -1.0), (1.0, -1.0), (-1.0, 1.0), (1.0, 1.0)] {
                let cx = center.x + sx * d;
                let cy = center.y + sy * d;
                shapes.push(Shape::Path(PathShape::line(
                    vec![
                        Pos2::new(cx - sx * l, cy),
                        Pos2::new(cx, cy),
                        Pos2::new(cx, cy - sy * l),
                    ],
                    stroke,
                )));
            }
        }
        Glyph::Close => {
            // m4c_icon_close / solar_close: an X.
            let stroke = Stroke::new(2.2 * s, color);
            let d = 6.0 * s;
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    Pos2::new(center.x - d, center.y - d),
                    Pos2::new(center.x + d, center.y + d),
                ],
                stroke,
            )));
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    Pos2::new(center.x + d, center.y - d),
                    Pos2::new(center.x - d, center.y + d),
                ],
                stroke,
            )));
        }
        Glyph::Volume => {
            // solar_volume_up_linear: speaker + waves.
            let _stroke = Stroke::new(2.0 * s, color);
            shapes.push(Shape::Path(PathShape::convex_polygon(
                vec![
                    pt(center, -8.0, -3.0, s),
                    pt(center, -4.0, -3.0, s),
                    pt(center, 0.0, -7.0, s),
                    pt(center, 0.0, 7.0, s),
                    pt(center, -4.0, 3.0, s),
                    pt(center, -8.0, 3.0, s),
                ],
                color,
                Stroke::NONE,
            )));
            shapes.push(Shape::circle_stroke(
                Pos2::new(center.x + 3.0 * s, center.y),
                4.0 * s,
                Stroke::new(1.6 * s, color),
            ));
        }
        Glyph::Search => {
            // m4c_icon_search: circle + handle.
            let stroke = Stroke::new(2.0 * s, color);
            shapes.push(Shape::circle_stroke(
                Pos2::new(center.x - 2.0 * s, center.y - 2.0 * s),
                5.0 * s,
                stroke,
            ));
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    Pos2::new(center.x + 1.5 * s, center.y + 1.5 * s),
                    Pos2::new(center.x + 7.0 * s, center.y + 7.0 * s),
                ],
                stroke,
            )));
        }
        Glyph::Settings => {
            // m6_icon_settings: gear approximated by a circle + ticks.
            let stroke = Stroke::new(2.0 * s, color);
            shapes.push(Shape::circle_stroke(center, 4.5 * s, stroke));
            for i in 0..8 {
                let a = i as f32 * std::f32::consts::PI / 4.0;
                shapes.push(Shape::Path(PathShape::line(
                    vec![
                        Pos2::new(center.x + a.cos() * 6.0 * s, center.y + a.sin() * 6.0 * s),
                        Pos2::new(center.x + a.cos() * 8.5 * s, center.y + a.sin() * 8.5 * s),
                    ],
                    stroke,
                )));
            }
        }
        Glyph::Home => {
            // m4_icon_home: roof + body.
            let stroke = Stroke::new(2.0 * s, color);
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    pt(center, -8.0, 0.0, s),
                    pt(center, 0.0, -8.0, s),
                    pt(center, 8.0, 0.0, s),
                ],
                stroke,
            )));
            shapes.push(Shape::rect_stroke(
                Rect::from_center_size(
                    Pos2::new(center.x, center.y + 3.0 * s),
                    Vec2::new(11.0 * s, 9.0 * s),
                ),
                1.5 * s,
                stroke,
                StrokeKind::Middle,
            ));
        }
        Glyph::Library => {
            // m4_icon_library: stacked bars.
            let stroke = Stroke::new(2.0 * s, color);
            for i in 0..3 {
                let x = center.x + (i as f32 - 1.0) * 5.0 * s;
                shapes.push(Shape::rect_stroke(
                    Rect::from_center_size(Pos2::new(x, center.y), Vec2::new(3.0 * s, 14.0 * s)),
                    1.0 * s,
                    stroke,
                    StrokeKind::Middle,
                ));
            }
        }
        Glyph::History => {
            // m4_icon_history: clock with a back arrow.
            let stroke = Stroke::new(2.0 * s, color);
            shapes.push(Shape::circle_stroke(center, 7.0 * s, stroke));
            shapes.push(Shape::Path(PathShape::line(
                vec![center, Pos2::new(center.x, center.y - 4.0 * s)],
                stroke,
            )));
            shapes.push(Shape::Path(PathShape::line(
                vec![center, Pos2::new(center.x + 3.5 * s, center.y)],
                stroke,
            )));
        }
        Glyph::Stats => {
            // m6_icon_stats: ascending bars.
            let fill = color;
            for (i, h) in [6.0f32, 10.0, 14.0].into_iter().enumerate() {
                let x = center.x + (i as f32 - 1.0) * 5.5 * s;
                shapes.push(Shape::rect_filled(
                    Rect::from_center_size(
                        Pos2::new(x, center.y + (14.0 - h) * s / 2.0),
                        Vec2::new(3.5 * s, h * s),
                    ),
                    1.0 * s,
                    fill,
                ));
            }
        }
        Glyph::Together => {
            // m6_icon_listen_together: two overlapping circles (people).
            let stroke = Stroke::new(2.0 * s, color);
            shapes.push(Shape::circle_stroke(
                Pos2::new(center.x - 3.0 * s, center.y - 2.0 * s),
                4.0 * s,
                stroke,
            ));
            shapes.push(Shape::circle_stroke(
                Pos2::new(center.x + 3.0 * s, center.y - 2.0 * s),
                4.0 * s,
                stroke,
            ));
            shapes.push(Shape::Path(PathShape::line(
                vec![
                    Pos2::new(center.x - 7.0 * s, center.y + 7.0 * s),
                    Pos2::new(center.x + 7.0 * s, center.y + 7.0 * s),
                ],
                stroke,
            )));
        }
        Glyph::Expand => {
            // solar_fullscreen_linear reused for expand.
            draw_painter(painter, rect, Glyph::Fullscreen, color, size);
            return;
        }
        Glyph::Collapse => {
            // Inward corners.
            let stroke = Stroke::new(2.0 * s, color);
            let d = 7.0 * s;
            let l = 3.5 * s;
            for (sx, sy) in [(-1.0, -1.0), (1.0, -1.0), (-1.0, 1.0), (1.0, 1.0)] {
                let cx = center.x + sx * d;
                let cy = center.y + sy * d;
                shapes.push(Shape::Path(PathShape::line(
                    vec![
                        Pos2::new(cx, cy - sy * l),
                        Pos2::new(cx, cy),
                        Pos2::new(cx - sx * l, cy),
                    ],
                    stroke,
                )));
            }
        }
    }
    painter.extend(shapes);
}

fn pt(center: Pos2, x: f32, y: f32, s: f32) -> Pos2 {
    Pos2::new(center.x + x * s, center.y + y * s)
}
