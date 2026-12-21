pub mod easing;
pub mod effects;
pub mod history;
pub mod model;
pub mod shapes;
pub mod timeline;
pub mod lottie;
pub mod jni;

pub const VERSION: &str = "0.1.0";

pub fn greeting() -> String {
    format!("Rottie core v{} — Rust engine ready ✅", VERSION)
}
