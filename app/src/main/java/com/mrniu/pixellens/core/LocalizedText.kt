// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

/**
 * 一条给用户看的文本，中文与英文各一份。
 *
 * 检测项、帧名、分组名都放在纯 Kotlin 里，两种语言写在同一个定义上——
 * 新增检测项时不会出现「只写了中文、忘了英文」的半成品，也不需要维护一套资源 ID 映射。
 *
 * 语言判断留在 `content/` 层：`core/` 不依赖 Android 的 `Locale`，测试仍然只跑纯函数。
 *
 * @property zh 简体中文文案。
 * @property en 英文文案。英文是回退语言，任何非中文系统都会用它。
 */
data class LocalizedText(
    val zh: String,
    val en: String,
) {
    /**
     * 按 BCP-47 的主语言标签取文案。
     *
     * `zh`、`zh-Hans`、`zh-CN` 都走中文；其余一律走英文。
     * 以后要加第三种语言时，这里改成 `when` 并把 [en] 留作默认分支即可。
     */
    fun forLanguage(language: String): String =
        if (language.startsWith("zh")) zh else en
}
