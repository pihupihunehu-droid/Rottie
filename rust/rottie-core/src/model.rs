//! Internal scene model (`.ldproj` source of truth). Lottie is only an export target.

use crate::easing::{lerp, EasingKind};
use serde::{Deserialize, Serialize};

#[derive(Clone, Copy, Debug, Serialize, Deserialize)]
pub struct Keyframe<T> {
    pub t: f32,
    pub s: T,
    #[serde(default)]
    pub easing: EasingKind,
}

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct Animatable<T> {
    pub keyframes: Vec<Keyframe<T>>,
}

impl<T> Animatable<T> {
    pub fn new(keyframes: Vec<Keyframe<T>>) -> Self {
        Self { keyframes }
    }
}

impl Animatable<f32> {
    pub fn value_at(&self, frame: f32) -> f32 {
        if self.keyframes.is_empty() {
            return 100.0;
        }
        if frame <= self.keyframes[0].t {
            return self.keyframes[0].s;
        }
        let last = self.keyframes.last().unwrap();
        if frame >= last.t {
            return last.s;
        }
        for pair in self.keyframes.windows(2) {
            let (a, b) = (&pair[0], &pair[1]);
            if frame >= a.t && frame <= b.t {
                let span = (b.t - a.t).max(f32::EPSILON);
                let t = ((frame - a.t) / span).clamp(0.0, 1.0);
                return lerp(a.s, b.s, a.easing.bezier().value_at(t));
            }
        }
        last.s
    }
}

pub fn fade_in(start: f32, frames: f32) -> Animatable<f32> {
    Animatable::new(vec![
        Keyframe { t: start, s: 0.0, easing: EasingKind::EaseInOut },
        Keyframe { t: start + frames, s: 100.0, easing: EasingKind::Linear },
    ])
}

pub fn fade_out(start: f32, frames: f32) -> Animatable<f32> {
    Animatable::new(vec![
        Keyframe { t: start, s: 100.0, easing: EasingKind::EaseInOut },
        Keyframe { t: start + frames, s: 0.0, easing: EasingKind::Linear },
    ])
}

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum LayerKind {
    Shape,
    Solid,
    Image,
    Text,
    Null,
    Precomp,
}

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct Layer {
    pub id: u32,
    pub name: String,
    pub kind: LayerKind,
    pub opacity: Animatable<f32>,
    #[serde(default)]
    pub blur: Option<crate::effects::BlurEffect>,
}

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct Project {
    pub name: String,
    pub width: u32,
    pub height: u32,
    pub fps: u32,
    pub frames: u32,
    pub layers: Vec<Layer>,
}

impl Project {
    pub fn demo() -> Self {
        Self {
            name: "Rottie Demo".into(),
            width: 512,
            height: 512,
            fps: 30,
            frames: 90,
            layers: vec![
                Layer {
                    id: 1,
                    name: "Glow Circle".into(),
                    kind: LayerKind::Shape,
                    opacity: fade_in(0.0, 30.0),
                    blur: Some(crate::effects::BlurEffect::gaussian(12.0)),
                },
                Layer {
                    id: 2,
                    name: "Background".into(),
                    kind: LayerKind::Solid,
                    opacity: Animatable::new(vec![Keyframe {
                        t: 0.0,
                        s: 100.0,
                        easing: EasingKind::Linear,
                    }]),
                    blur: None,
                },
            ],
        }
    }

    pub fn opacity_at(&self, layer: usize, frame: f32) -> f32 {
        self.layers.get(layer).map(|l| l.opacity.value_at(frame)).unwrap_or(0.0)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn fade_in_endpoints() {
        let a = fade_in(0.0, 30.0);
        assert_eq!(a.value_at(0.0), 0.0);
        assert_eq!(a.value_at(30.0), 100.0);
        assert_eq!(a.value_at(99.0), 100.0);
    }

    #[test]
    fn fade_in_is_monotonic() {
        let a = fade_in(0.0, 30.0);
        let mut prev = -1.0;
        for f in 0..=30 {
            let v = a.value_at(f as f32);
            assert!(v >= prev, "opacity dropped at frame {f}");
            prev = v;
        }
    }
}
