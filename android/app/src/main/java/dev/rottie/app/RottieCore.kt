package dev.rottie.app

/** JNI facade over the Rust `rottie_core` cdylib. */
object RottieCore {
    init {
        System.loadLibrary("rottie_core")
    }

    external fun nativeVersion(): String
    external fun nativeFadeOpacity(frame: Float, start: Float, frames: Float): Float
    external fun nativeDemoJson(frame: Float): String
    external fun nativeTimelineJson(frame: Float): String
}
