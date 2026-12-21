//! Cubic-bezier easing, same math Lottie uses (`i` / `o` handles).

#[derive(Clone, Copy, Debug)]
pub struct Bezier {
    pub x1: f32,
    pub y1: f32,
    pub x2: f32,
    pub y2: f32,
}

impl Bezier {
    pub const LINEAR: Self = Self { x1: 0.0, y1: 0.0, x2: 1.0, y2: 1.0 };
    pub const EASE_IN_OUT: Self = Self { x1: 0.333, y1: 0.0, x2: 0.667, y2: 1.0 };

    /// Theatre-style 4-tuple handles: x is clamped to [0,1], y may overshoot.
    pub fn from_handles(h: [f32; 4]) -> Self {
        Self {
            x1: h[0].clamp(0.0, 1.0),
            y1: h[1],
            x2: h[2].clamp(0.0, 1.0),
            y2: h[3],
        }
    }

    fn axis(u: f32, a: f32, b: f32) -> f32 {
        let v = 1.0 - u;
        3.0 * v * v * u * a + 3.0 * v * u * u * b + u * u * u
    }

    /// X = normalized time, Y = normalized value. Solve x -> u, then evaluate y(u).
    pub fn value_at(&self, x: f32) -> f32 {
        let x = x.clamp(0.0, 1.0);
        if x <= 0.0 { return 0.0; }
        if x >= 1.0 { return 1.0; }

        let (mut lo, mut hi) = (0.0f32, 1.0f32);
        for _ in 0..32 {
            let mid = (lo + hi) * 0.5;
            if Self::axis(mid, self.x1, self.x2) < x { lo = mid; } else { hi = mid; }
        }
        Self::axis((lo + hi) * 0.5, self.y1, self.y2)
    }
}

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq, serde::Serialize, serde::Deserialize)]
pub enum EasingKind {
    #[default]
    Linear,
    EaseInOut,
}

impl EasingKind {
    pub fn bezier(self) -> Bezier {
        match self {
            Self::Linear => Bezier::LINEAR,
            Self::EaseInOut => Bezier::EASE_IN_OUT,
        }
    }

    pub fn handles(self) -> [f32; 4] {
        match self {
            Self::Linear => [0.0, 0.0, 1.0, 1.0],
            Self::EaseInOut => [0.333, 0.0, 0.667, 1.0],
        }
    }
}

pub fn lerp<T>(a: T, b: T, t: f32) -> T
where
    T: Copy + std::ops::Sub<Output = T> + std::ops::Mul<f32, Output = T> + std::ops::Add<Output = T>,
{
    a + (b - a) * t
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn linear_is_identity() {
        let b = Bezier::LINEAR;
        assert!((b.value_at(0.25) - 0.25).abs() < 1e-4);
        assert!((b.value_at(0.75) - 0.75).abs() < 1e-4);
    }

    #[test]
    fn ease_in_out_is_symmetric() {
        let b = Bezier::EASE_IN_OUT;
        assert!(b.value_at(0.25) < 0.25);
        assert!((b.value_at(0.5) - 0.5).abs() < 1e-3);
        assert!(b.value_at(0.75) > 0.75);
    }
}
