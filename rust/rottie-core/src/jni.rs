//! Minimal JNI bridge to Kotlin. Everything real lives in the pure Rust core.

use crate::lottie;
use crate::model::Project;
use jni::objects::JClass;
use jni::sys::{jfloat, jstring};
use jni::JNIEnv;
use serde_json::json;

#[no_mangle]
pub extern "system" fn Java_dev_rottie_app_RottieCore_nativeVersion(
    env: JNIEnv<'_>,
    _class: JClass<'_>,
) -> jstring {
    let s = env.new_string(crate::greeting()).expect("JNI: new_string failed");
    s.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_dev_rottie_app_RottieCore_nativeFadeOpacity(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    frame: jfloat,
    start: jfloat,
    frames: jfloat,
) -> jfloat {
    let p = Project::demo();
    let _ = (start, frames);
    p.opacity_at(0, frame)
}

#[no_mangle]
pub extern "system" fn Java_dev_rottie_app_RottieCore_nativeTimelineJson(
    env: JNIEnv<'_>,
    _class: JClass<'_>,
    frame: jfloat,
) -> jstring {
    let p = Project::demo();
    let layout = crate::timeline::TimelineLayout::default();
    let doc = crate::timeline::timeline_json(&p, frame, &layout);
    let text = serde_json::to_string(&doc).unwrap_or_else(|e| format!("{{\"error\":\"{e}\"}}"));
    let s = env.new_string(text).expect("JNI: new_string failed");
    s.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_dev_rottie_app_RottieCore_nativeDemoJson(
    env: JNIEnv<'_>,
    _class: JClass<'_>,
    frame: jfloat,
) -> jstring {
    let p = Project::demo();
    let mut doc = lottie::export(&p);
    doc["previewFrame"] = json!(frame);
    doc["previewOpacity"] = json!(p.opacity_at(0, frame));
    doc["compatibility"] = json!(lottie::compatibility_report(&p));

    let text = serde_json::to_string_pretty(&doc).unwrap_or_else(|e| format!("{{\"error\":\"{e}\"}}"));
    let s = env.new_string(text).expect("JNI: new_string failed");
    s.into_raw()
}
