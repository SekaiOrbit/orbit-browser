use adblock::engine::Engine;
use adblock::request::Request;
use jni::objects::{JClass, JObjectArray, JString};
use jni::sys::{jboolean, jlong, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;

#[no_mangle]
pub extern "system" fn Java_com_sekaiorbit_browser_security_BraveAdblockBridge_nativeCreateEngine(
    mut env: JNIEnv,
    _class: JClass,
    rules_array: JObjectArray,
) -> jlong {
    let len = env.get_array_length(&rules_array).unwrap_or(0);
    let mut rules = Vec::with_capacity(len.max(0) as usize);
    for i in 0..len {
        if let Ok(obj) = env.get_object_array_element(&rules_array, i) {
            let jstr = JString::from(obj);
            let owned = env
                .get_string(&jstr)
                .ok()
                .map(|s| s.to_string_lossy().into_owned());
            if let Some(s) = owned {
                rules.push(s);
            }
        }
    }

    let engine = Engine::new_with_list_text(rules.join("\n"));
    Box::into_raw(Box::new(engine)) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_sekaiorbit_browser_security_BraveAdblockBridge_nativeCheckUrl(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    url: JString,
    source_url: JString,
    request_type: JString,
) -> jboolean {
    if handle == 0 {
        return JNI_FALSE;
    }
    let engine = unsafe { &*(handle as *const Engine) };
    let url_str = env
        .get_string(&url)
        .map(|s| s.to_string_lossy().into_owned())
        .unwrap_or_default();
    let source_str = env
        .get_string(&source_url)
        .map(|s| s.to_string_lossy().into_owned())
        .unwrap_or_default();
    let type_str = env
        .get_string(&request_type)
        .map(|s| s.to_string_lossy().into_owned())
        .unwrap_or_else(|_| "other".to_string());

    let Ok(req) = Request::new(&url_str, &source_str, &type_str, "GET") else {
        return JNI_FALSE;
    };
    let result = engine.check_network_request(&req);
    if result.filter.is_some() && result.exception.is_none() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_sekaiorbit_browser_security_BraveAdblockBridge_nativeCosmeticCss(
    mut env: JNIEnv,
    _class: JClass,
    handle: jlong,
    url: JString,
) -> jstring {
    let css = if handle == 0 {
        String::new()
    } else {
        let engine = unsafe { &*(handle as *const Engine) };
        let url_str = env
            .get_string(&url)
            .map(|s| s.to_string_lossy().into_owned())
            .unwrap_or_default();
        if url_str.is_empty() {
            String::new()
        } else {
            let res = engine.url_cosmetic_resources(&url_str);
            if res.hide_selectors.is_empty() {
                String::new()
            } else {
                let selectors: Vec<&str> = res
                    .hide_selectors
                    .iter()
                    .map(|s| s.as_str())
                    .take(2000)
                    .collect();
                format!("{} {{ display: none !important; }}", selectors.join(", "))
            }
        }
    };
    env.new_string(css)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_sekaiorbit_browser_security_BraveAdblockBridge_nativeDestroyEngine(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    if handle != 0 {
        unsafe {
            drop(Box::from_raw(handle as *mut Engine));
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn blocks_matching_ad_rule_and_respects_exception() {
        let rules = vec![
            "||ads.example.com^".to_string(),
            "@@||ads.example.com/allowed.js^".to_string(),
        ];
        let engine = Engine::new_with_list_text(rules.join("\n"));

        let blocked = Request::new(
            "https://ads.example.com/tracker.js",
            "https://news.example.org/",
            "script",
            "GET",
        )
        .unwrap();
        let res_blocked = engine.check_network_request(&blocked);
        assert!(res_blocked.filter.is_some() && res_blocked.exception.is_none());

        let allowed = Request::new(
            "https://ads.example.com/allowed.js",
            "https://news.example.org/",
            "script",
            "GET",
        )
        .unwrap();
        let res_allowed = engine.check_network_request(&allowed);
        assert!(res_allowed.exception.is_some());
    }

    #[test]
    fn returns_cosmetic_hide_selectors_for_matching_domain() {
        let rules = vec!["example.com##.ad-banner".to_string()];
        let engine = Engine::new_with_list_text(rules.join("\n"));
        let res = engine.url_cosmetic_resources("https://example.com/article");
        assert!(res.hide_selectors.contains(".ad-banner"));
    }
}
