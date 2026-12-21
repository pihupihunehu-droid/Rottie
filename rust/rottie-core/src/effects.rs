//! Blur effects. Gaussian is exportable to Lottie (`ef` ty 29);
//! the other three are editor-only until baked to raster.

use serde::{Deserialize, Serialize};

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum BlurKind {
    Gaussian,
    Directional,
    Motion,
    Glow,
}

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct BlurEffect {
    pub kind: BlurKind,
    /// Blur radius in pixels (Skia sigma ≈ radius / 2).
    pub radius: f32,
    #[serde(default)]
    pub angle_deg: f32,
    #[serde(default = "default_shutter")]
    pub shutter_angle: f32,
}

fn default_shutter() -> f32 {
    180.0
}

impl BlurEffect {
    pub fn gaussian(radius: f32) -> Self {
        Self { kind: BlurKind::Gaussian, radius, angle_deg: 0.0, shutter_angle: 180.0 }
    }

    pub fn sigma(&self) -> f32 {
        (self.radius / 2.0).max(0.0)
    }

    pub fn lottie_compatible(&self) -> bool {
        self.kind == BlurKind::Gaussian
    }
}

/// Velocity-based motion blur (preview fast-path).
/// `vx`, `vy` in px/s. Returns `(sigma_px, angle_radians)`.
/// Compare with temporal sampling for final export.
pub fn motion_blur(vx: f32, vy: f32, fps: f32, shutter_angle: f32) -> (f32, f32) {
    let fps = fps.max(1.0);
    let exposure = ((shutter_angle.clamp(0.0, 360.0) / 360.0) / fps).max(0.0);
    let velocity = vx.hypot(vy);
    let distance_px = (velocity * exposure).min(60.0);
    (distance_px / 2.0, vy.atan2(vx))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn stationary_has_no_blur() {
        let (sigma, _) = motion_blur(0.0, 0.0, 30.0, 180.0);
        assert_eq!(sigma, 0.0);
    }

    #[test]
    fn faster_motion_blurs_more_and_is_capped() {
        let (slow, _) = motion_blur(100.0, 0.0, 30.0, 180.0);
        let (fast, _) = motion_blur(1000.0, 0.0, 30.0, 180.0);
        assert!(fast > slow);
        assert!(fast <= 30.0 + f32::EPSILON); // 60 px distance -> 30 px sigma
    }

    #[test]
    fn motion_direction_drives_angle() {
        let (_, angle) = motion_blur(0.0, 10.0, 30.0, 180.0);
        assert!((angle - std::f32::consts::FRAC_PI_2).abs() < 1e-5);
    }
}
