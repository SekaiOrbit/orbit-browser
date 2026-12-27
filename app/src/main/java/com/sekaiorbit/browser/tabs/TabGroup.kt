package com.sekaiorbit.browser.tabs

import android.net.Uri
import java.util.UUID

const val TAB_GROUP_NAME_MAX_LENGTH = 24

data class TabGroup(
    val id: String = newTabGroupId(),
    val name: String,
    val color: Int,
    val isIncognito: Boolean = false,
    val collapsed: Boolean = false
)

fun newTabGroupId(): String = "g" + UUID.randomUUID().toString().replace("-", "").take(12)

internal fun suggestGroupName(urls: List<String>): String {
    val hosts = urls.mapNotNull { url ->
        runCatching { Uri.parse(url).host }.getOrNull()
            ?.removePrefix("www.")
            ?.takeIf { it.isNotBlank() }
    }
    if (hosts.isEmpty() || hosts.size != urls.size || hosts.distinct().size != 1) return ""
    return hosts.first().take(TAB_GROUP_NAME_MAX_LENGTH)
}

enum class TabGroupColor(val argb: Int, val label: String) {
    BLUE(0xFF4A86E8.toInt(), "Blue"),
    RED(0xFFE5534B.toInt(), "Red"),
    YELLOW(0xFFF2B33D.toInt(), "Yellow"),
    GREEN(0xFF3FB27F.toInt(), "Green"),
    PINK(0xFFE0559B.toInt(), "Pink"),
    PURPLE(0xFF9B6BF2.toInt(), "Purple"),
    CYAN(0xFF2BB3C9.toInt(), "Cyan"),
    ORANGE(0xFFF08A3C.toInt(), "Orange"),
    GREY(0xFF8A8F98.toInt(), "Grey");

    companion object {
        fun of(argb: Int): TabGroupColor? = entries.firstOrNull { it.argb == argb }

        fun next(used: Collection<Int>): Int =
            entries.firstOrNull { it.argb !in used }?.argb
                ?: entries[used.size % entries.size].argb
    }
}
