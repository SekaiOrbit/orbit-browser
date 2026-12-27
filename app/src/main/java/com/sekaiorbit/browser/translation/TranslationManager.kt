package com.sekaiorbit.browser.translation

import java.net.URLEncoder

object TranslationManager {
    fun buildTranslateUrl(pageUrl: String, targetLang: String = "en"): String {
        val encoded = URLEncoder.encode(pageUrl, "UTF-8")
        return "https://translate.google.com/translate?sl=auto&tl=$targetLang&u=$encoded"
    }
}
