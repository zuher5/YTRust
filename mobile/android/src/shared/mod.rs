#[cfg(target_os = "android")]
pub mod android;
pub mod i18n;

#[cfg(target_os = "android")]
pub fn font_scale() -> f32 {
    android::font_scale()
}

#[cfg(not(target_os = "android"))]
pub fn font_scale() -> f32 {
    1.0
}
