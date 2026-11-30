#![allow(unsafe_code)]

use super::PlayerPrefs;
use crate::shared::{
    android::with_application_class,
    i18n::{Language, player_labels},
};
use jni::{EnvUnowned, JValue, jni_sig, jni_str, objects::JString};
use std::sync::{Arc, Mutex};

const CLASS: &str = "io.github.zuher5.ytrust.VideoPlayer";
type Listener = dyn Fn(i32, i32, String) + Send + Sync + 'static;
static LISTENER: Mutex<Option<Arc<Listener>>> = Mutex::new(None);

pub fn listen(callback: impl Fn(i32, i32, String) + Send + Sync + 'static) {
    if let Ok(mut listener) = LISTENER.lock() {
        *listener = Some(Arc::new(callback));
    }
}

pub fn open(
    session: i32,
    queue: &str,
    first: usize,
    language: Language,
    shorts: bool,
    more: bool,
    prefs: &PlayerPrefs,
) -> Result<(), String> {
    let first = i32::try_from(first).map_err(|error| error.to_string())?;
    let prefs_json = serde_json::to_string(prefs).map_err(|error| error.to_string())?;
    with_application_class(CLASS, |env, activity, class| {
        let queue = env.new_string(queue)?;
        let labels = env.new_string(player_labels(language))?;
        let code = env.new_string(language.code())?;
        let prefs = env.new_string(&prefs_json)?;
        env.call_static_method(
            class,
            jni_str!("open"),
            jni_sig!("(Landroid/app/Activity;ILjava/lang/String;ILjava/lang/String;Ljava/lang/String;ZZLjava/lang/String;)V"),
            &[
                JValue::Object(activity),
                JValue::Int(session),
                JValue::Object(&queue),
                JValue::Int(first),
                JValue::Object(&code),
                JValue::Object(&labels),
                JValue::Bool(shorts),
                JValue::Bool(more),
                JValue::Object(&prefs),
            ],
        )?;
        Ok(())
    })
}

pub fn append(session: i32, queue: &str, more: bool, failed: bool) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        let queue = env.new_string(queue)?;
        env.call_static_method(
            class,
            jni_str!("append"),
            jni_sig!("(Landroid/app/Activity;ILjava/lang/String;ZZ)V"),
            &[
                JValue::Object(activity),
                JValue::Int(session),
                JValue::Object(&queue),
                JValue::Bool(more),
                JValue::Bool(failed),
            ],
        )?;
        Ok(())
    });
}

pub fn update_saved(session: i32, id: &str, saved: bool) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        let id = env.new_string(id)?;
        env.call_static_method(
            class,
            jni_str!("updateSaved"),
            jni_sig!("(Landroid/app/Activity;ILjava/lang/String;Z)V"),
            &[
                JValue::Object(activity),
                JValue::Int(session),
                JValue::Object(&id),
                JValue::Bool(saved),
            ],
        )?;
        Ok(())
    });
}

pub fn describe(session: i32, id: &str, description: &str) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        let id = env.new_string(id)?;
        let description = env.new_string(description)?;
        env.call_static_method(
            class,
            jni_str!("describe"),
            jni_sig!("(Landroid/app/Activity;ILjava/lang/String;Ljava/lang/String;)V"),
            &[
                JValue::Object(activity),
                JValue::Int(session),
                JValue::Object(&id),
                JValue::Object(&description),
            ],
        )?;
        Ok(())
    });
}

pub fn set_extras(session: i32, id: &str, packet: &str) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        let id = env.new_string(id)?;
        let packet = env.new_string(packet)?;
        env.call_static_method(
            class,
            jni_str!("setExtras"),
            jni_sig!("(Landroid/app/Activity;ILjava/lang/String;Ljava/lang/String;)V"),
            &[
                JValue::Object(activity),
                JValue::Int(session),
                JValue::Object(&id),
                JValue::Object(&packet),
            ],
        )?;
        Ok(())
    });
}

pub fn set_stream(session: i32, id: &str, packet: &str) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        let id = env.new_string(id)?;
        let packet = env.new_string(packet)?;
        env.call_static_method(
            class,
            jni_str!("setStream"),
            jni_sig!("(Landroid/app/Activity;ILjava/lang/String;Ljava/lang/String;)V"),
            &[
                JValue::Object(activity),
                JValue::Int(session),
                JValue::Object(&id),
                JValue::Object(&packet),
            ],
        )?;
        Ok(())
    });
}

pub fn set_comments(session: i32, id: &str, packet: &str) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        let id = env.new_string(id)?;
        let packet = env.new_string(packet)?;
        env.call_static_method(
            class,
            jni_str!("setComments"),
            jni_sig!("(Landroid/app/Activity;ILjava/lang/String;Ljava/lang/String;)V"),
            &[
                JValue::Object(activity),
                JValue::Int(session),
                JValue::Object(&id),
                JValue::Object(&packet),
            ],
        )?;
        Ok(())
    });
}

pub fn restore(session: i32) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        env.call_static_method(
            class,
            jni_str!("restore"),
            jni_sig!("(Landroid/app/Activity;I)V"),
            &[JValue::Object(activity), JValue::Int(session)],
        )?;
        Ok(())
    });
}

pub fn toggle_play(session: i32) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        env.call_static_method(
            class,
            jni_str!("togglePlay"),
            jni_sig!("(Landroid/app/Activity;I)V"),
            &[JValue::Object(activity), JValue::Int(session)],
        )?;
        Ok(())
    });
}

pub fn close(session: i32) {
    let _ = with_application_class(CLASS, |env, activity, class| {
        env.call_static_method(
            class,
            jni_str!("close"),
            jni_sig!("(Landroid/app/Activity;I)V"),
            &[JValue::Object(activity), JValue::Int(session)],
        )?;
        Ok(())
    });
}

#[unsafe(no_mangle)]
extern "system" fn Java_io_github_zuher5_ytrust_VideoPlayer_event<'local>(
    mut env: EnvUnowned<'local>,
    _class: jni::objects::JClass<'local>,
    session: i32,
    kind: i32,
    id: JString<'local>,
) {
    use jni::errors::ThrowRuntimeExAndDefault;

    env.with_env(|env| -> jni::errors::Result<()> {
        let id = id.try_to_string(env)?;
        let listener = LISTENER.lock().ok().and_then(|listener| listener.clone());
        if let Some(listener) = listener {
            listener(session, kind, id);
        }
        Ok(())
    })
    .resolve::<ThrowRuntimeExAndDefault>();
}
