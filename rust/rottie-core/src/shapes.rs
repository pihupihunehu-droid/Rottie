//! Shape/node model inspired by fabric.js: scalar transforms, derived matrix,
//! ordered children for z-order. Raw matrices are never serialized.

use serde::{Deserialize, Serialize};

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum ShapeKind {
    Rect,
    Ellipse,
    Path,
    Image,
    Text,
    Group,
}

#[derive(Clone, Copy, Debug, Serialize, Deserialize)]
pub struct Transform {
    pub left: f32,
    pub top: f32,
    pub scale_x: f32,
    pub scale_y: f32,
    pub skew_x: f32,
    pub skew_y: f32,
    pub angle: f32,
    pub origin_x: f32,
    pub origin_y: f32,
    pub flip_x: bool,
    pub flip_y: bool,
}

impl Default for Transform {
    fn default() -> Self {
        Self {
            left: 0.0,
            top: 0.0,
            scale_x: 1.0,
            scale_y: 1.0,
            skew_x: 0.0,
            skew_y: 0.0,
            angle: 0.0,
            origin_x: 0.5,
            origin_y: 0.5,
            flip_x: false,
            flip_y: false,
        }
    }
}

/// Composed 2x3 affine matrix `[a, b, c, d, e, f]` (translate/rotate/scale/skew/flip).
pub fn compose_matrix(t: &Transform, width: f32, height: f32) -> [f32; 6] {
    let sx = t.scale_x * if t.flip_x { -1.0 } else { 1.0 };
    let sy = t.scale_y * if t.flip_y { -1.0 } else { 1.0 };
    let (sin, cos) = t.angle.sin_cos();
    let a = cos * sx;
    let b = sin * sx;
    let c = (-sin + t.skew_x * cos) * sy;
    let d = (cos + t.skew_x * sin) * sy;
    let e = t.left + t.origin_x * width;
    let f = t.top + t.origin_y * height;
    [a, b, c, d, e, f]
}

#[derive(Clone, Debug, Serialize, Deserialize)]
pub struct Node {
    pub id: u32,
    pub name: String,
    pub kind: ShapeKind,
    pub transform: Transform,
    #[serde(default = "default_visible")]
    pub visible: bool,
    #[serde(default)]
    pub children: Vec<u32>,
    #[serde(default)]
    pub parent: Option<u32>,
    #[serde(default = "default_style")]
    pub style: serde_json::Value,
}

fn default_visible() -> bool { true }
fn default_style() -> serde_json::Value { serde_json::json!({}) }

/// Z-order helpers. `order[last]` is the topmost node (same as fabric.js `_objects`).
pub fn bring_to_front(order: &mut Vec<u32>, id: u32) -> bool {
    if let Some(pos) = order.iter().position(|x| *x == id) {
        order.remove(pos);
        order.push(id);
        true
    } else {
        false
    }
}

pub fn send_to_back(order: &mut Vec<u32>, id: u32) -> bool {
    if let Some(pos) = order.iter().position(|x| *x == id) {
        order.remove(pos);
        order.insert(0, id);
        true
    } else {
        false
    }
}

pub fn move_to(order: &mut Vec<u32>, id: u32, index: usize) -> bool {
    if let Some(pos) = order.iter().position(|x| *x == id) {
        let target = index.min(order.len() - 1);
        order.remove(pos);
        order.insert(target, id);
        true
    } else {
        false
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn identity_matrix() {
        let t = Transform { origin_x: 0.0, origin_y: 0.0, ..Default::default() };
        let m = compose_matrix(&t, 100.0, 100.0);
        assert_eq!(m, [1.0, 0.0, 0.0, 1.0, 0.0, 0.0]);
    }

    #[test]
    fn scale_flip_and_translation() {
        let t = Transform {
            left: 10.0,
            top: 20.0,
            scale_x: 2.0,
            flip_x: true,
            origin_x: 0.0,
            origin_y: 0.0,
            ..Default::default()
        };
        let m = compose_matrix(&t, 50.0, 50.0);
        assert!((m[0] + 2.0).abs() < 1e-6); // flipped scale x
        assert!((m[3] - 1.0).abs() < 1e-6);
        assert!((m[4] - 10.0).abs() < 1e-6);
        assert!((m[5] - 20.0).abs() < 1e-6);
    }

    #[test]
    fn z_order_operations() {
        let mut order = vec![1, 2, 3];
        assert!(bring_to_front(&mut order, 1));
        assert_eq!(order, vec![2, 3, 1]);
        assert!(send_to_back(&mut order, 3));
        assert_eq!(order, vec![3, 2, 1]);
        assert!(move_to(&mut order, 1, 0));
        assert_eq!(order, vec![1, 3, 2]);
        assert!(!bring_to_front(&mut order, 99));
    }
}
