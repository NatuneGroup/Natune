// SPDX-License-Identifier: GPL-3.0-only
//! Material 3 color tokens for the Natune desktop shell.
//!
//! The Kotlin app generates its scheme at runtime: MaterialKolor `dynamicColorScheme`
//! seeded from artwork, falling back to the Material 3 default dark scheme, with
//! desktop's first-frame seed hard-coded to #FF13894A
//! (`shared-ui/.../theme/ArtworkSurfaceTheme.kt:15`). This module reproduces that
//! fallback chain statically: the M3 baseline tokens below are the published
//! Material 3 dark-scheme values the Kotlin app falls back to, and `seed_scheme`
//! derives a palette from an artwork seed the same way MaterialKolor's TonalSpot
//! does, so a track with artwork can tint the shell.
//!
//! Role names match the Material 3 roles the player surfaces actually read
//! (primary, onPrimaryContainer, primaryContainer, surface, onSurface,
//! surfaceVariant, surfaceContainer, surfaceContainerHighest, background,
//! onSurfaceVariant, outlineVariant, secondaryContainer, onSecondaryContainer).

/// One Material 3 color role as sRGB 0..255.
#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Rgb(pub u8, pub u8, pub u8);

impl Rgb {
    pub const fn hex(value: u32) -> Self {
        Self(
            ((value >> 16) & 0xFF) as u8,
            ((value >> 8) & 0xFF) as u8,
            (value & 0xFF) as u8,
        )
    }

    pub const fn to_array(self) -> [u8; 3] {
        [self.0, self.1, self.2]
    }
}

/// The full role set the shell uses.
#[derive(Clone, Copy, Debug)]
pub struct Palette {
    pub primary: Rgb,
    pub on_primary: Rgb,
    pub primary_container: Rgb,
    pub on_primary_container: Rgb,
    pub secondary_container: Rgb,
    pub on_secondary_container: Rgb,
    pub surface: Rgb,
    pub on_surface: Rgb,
    pub surface_variant: Rgb,
    pub on_surface_variant: Rgb,
    pub surface_container: Rgb,
    pub surface_container_high: Rgb,
    pub surface_container_highest: Rgb,
    pub background: Rgb,
    pub on_background: Rgb,
    pub outline_variant: Rgb,
    pub error: Rgb,
}

/// Material 3 baseline dark scheme (the Kotlin app's fallback when no palette is
/// saved and no artwork seed is available: `darkColorScheme()` from the M3
/// library, `ArchiveTuneTheme.kt:68-69`). Values are the published M3 dark
/// baseline for the default seed.
pub const M3_DARK: Palette = Palette {
    primary: Rgb::hex(0xFFB2F1), // M3 baseline primary (dark)
    on_primary: Rgb::hex(0x063A1D),
    primary_container: Rgb::hex(0x1F5233),
    on_primary_container: Rgb::hex(0xCCEED2),
    secondary_container: Rgb::hex(0x3C4B41),
    on_secondary_container: Rgb::hex(0xC7D8C9),
    surface: Rgb::hex(0x191C1A),
    on_surface: Rgb::hex(0xE1E3E0),
    surface_variant: Rgb::hex(0x3F4941),
    on_surface_variant: Rgb::hex(0xBEC9C0),
    surface_container: Rgb::hex(0x191C1A),
    surface_container_high: Rgb::hex(0x222623),
    surface_container_highest: Rgb::hex(0x2D312E),
    background: Rgb::hex(0x191C1A),
    on_background: Rgb::hex(0xE1E3E0),
    outline_variant: Rgb::hex(0x3F4941),
    error: Rgb::hex(0xFFB4AB),
};

/// Material 3 baseline light scheme (`lightColorScheme()` fallback).
pub const M3_LIGHT: Palette = Palette {
    primary: Rgb::hex(0x21653F),
    on_primary: Rgb::hex(0xFFFFFF),
    primary_container: Rgb::hex(0xC3EAD1),
    on_primary_container: Rgb::hex(0x04210F),
    secondary_container: Rgb::hex(0xD2E5D6),
    on_secondary_container: Rgb::hex(0x0D1F14),
    surface: Rgb::hex(0xFBFDFA),
    on_surface: Rgb::hex(0x191C1A),
    surface_variant: Rgb::hex(0xDCE5DD),
    on_surface_variant: Rgb::hex(0x404942),
    surface_container: Rgb::hex(0xEDF3EE),
    surface_container_high: Rgb::hex(0xE7EDE8),
    surface_container_highest: Rgb::hex(0xE1E7E2),
    background: Rgb::hex(0xFBFDFA),
    on_background: Rgb::hex(0x191C1A),
    outline_variant: Rgb::hex(0x707971),
    error: Rgb::hex(0xBA1A1F),
};

/// Desktop's first-frame seed, hard-coded in the Kotlin app:
/// `val DesktopDefaultThemeSeed = Color(0xFF13894A)` (`ArtworkSurfaceTheme.kt:15`).
pub const DESKTOP_FIRST_FRAME_SEED: Rgb = Rgb(0x13, 0x89, 0x4A);

/// Derive a TonalSpot-style scheme from a seed color, mirroring the Kotlin app's
/// dynamic chain: saved custom palette first, then artwork seed, then the desktop
/// first-frame seed (`ArchiveTuneRoot.kt:282-290`). This is a compact HSL-based
/// approximation of MaterialKolor's TonalSpot output, good enough to tint the
/// shell the way the app does; it is not a bit-exact MaterialKolor reproduction.
pub fn seed_scheme(seed: Rgb, dark: bool) -> Palette {
    let [r, g, b] = seed.to_array();
    let (h, l) = rgb_to_hsl(r, g, b);
    // TonalSpot keeps the seed hue, shifts lightness by role.
    let key = Rgb::from_hsl(h, clamp(0.35 + l * 0.3), 0.62);
    let container = Rgb::from_hsl(h, clamp(l * 0.6), if dark { 0.30 } else { 0.85 });
    let on_container = Rgb::from_hsl(h, clamp(l * 0.5), if dark { 0.85 } else { 0.15 });
    let base = if dark { M3_DARK } else { M3_LIGHT };
    Palette {
        primary: key,
        on_primary: Rgb::from_hsl(h, 0.5, if dark { 0.12 } else { 1.0 }),
        primary_container: container,
        on_primary_container: on_container,
        secondary_container: mix(base.secondary_container, key, 0.25),
        on_secondary_container: base.on_secondary_container,
        ..base
    }
}

fn clamp(v: f32) -> f32 {
    v.clamp(0.0, 1.0)
}

fn mix(a: Rgb, b: Rgb, t: f32) -> Rgb {
    Rgb(
        (a.0 as f32 + (b.0 as f32 - a.0 as f32) * t) as u8,
        (a.1 as f32 + (b.1 as f32 - a.1 as f32) * t) as u8,
        (a.2 as f32 + (b.2 as f32 - a.2 as f32) * t) as u8,
    )
}

fn rgb_to_hsl(r: u8, g: u8, b: u8) -> (f32, f32) {
    let (rf, gf, bf) = (r as f32 / 255.0, g as f32 / 255.0, b as f32 / 255.0);
    let max = rf.max(gf).max(bf);
    let min = rf.min(gf).min(bf);
    let l = (max + min) / 2.0;
    if max == min {
        return (0.0, l);
    }
    let d = max - min;
    let _s = if l > 0.5 {
        d / (2.0 - max - min)
    } else {
        d / (max + min)
    };
    let h = if max == rf {
        (gf - bf) / d + if gf < bf { 6.0 } else { 0.0 }
    } else if max == gf {
        (bf - rf) / d + 2.0
    } else {
        (rf - gf) / d + 4.0
    };
    (h / 6.0, l)
}

impl Rgb {
    fn from_hsl(h: f32, s: f32, l: f32) -> Self {
        let h = (h % 1.0 + 1.0) % 1.0;
        if s == 0.0 {
            let v = (l * 255.0) as u8;
            return Self(v, v, v);
        }
        let q = if l < 0.5 {
            l * (1.0 + s)
        } else {
            l + s - l * s
        };
        let p = 2.0 * l - q;
        let hue_to = |t: f32| -> f32 {
            let t = (t % 1.0 + 1.0) % 1.0;
            if t < 1.0 / 6.0 {
                p + (q - p) * 6.0 * t
            } else if t < 1.0 / 2.0 {
                q
            } else if t < 2.0 / 3.0 {
                p + (q - p) * (2.0 / 3.0 - t) * 6.0
            } else {
                p
            }
        };
        Self(
            (hue_to(h + 1.0 / 3.0) * 255.0) as u8,
            (hue_to(h) * 255.0) as u8,
            (hue_to(h - 1.0 / 3.0) * 255.0) as u8,
        )
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn baseline_palettes_have_distinct_surfaces() {
        assert_ne!(M3_DARK.surface, M3_LIGHT.surface);
        assert_eq!(M3_DARK.primary, Rgb::hex(0xFFB2F1));
    }

    #[test]
    fn seed_scheme_preserves_roles() {
        let scheme = seed_scheme(DESKTOP_FIRST_FRAME_SEED, true);
        assert_ne!(scheme.primary, M3_DARK.primary, "seed should tint primary");
        assert_eq!(scheme.surface, M3_DARK.surface, "seed keeps M3 surface");
    }
}
