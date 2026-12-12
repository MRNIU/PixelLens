// Copyright The PixelLens Contributors

package com.mrniu.pixellens.core

/**
 * 一帧纯色。
 *
 * 分量用 0..255 而不是 0f..1f 保存，是为了让“白就是 255”这类断言在单元测试里能精确成立；
 * 写进材质时再除以 255，并关掉色调映射，输出值就是设定的颜色。
 *
 * @property name 界面和报告里显示的中文名，例如“红”。
 * @property red 红色分量，0..255。
 * @property green 绿色分量，0..255。
 * @property blue 蓝色分量，0..255。
 */
data class SolidColorFrame(
    val name: String,
    val red: Int,
    val green: Int,
    val blue: Int,
) {
    init {
        require(red in 0..255 && green in 0..255 && blue in 0..255) {
            "颜色分量必须在 0..255 之间：$name($red, $green, $blue)"
        }
    }

    /** 是否只有一种分量是满的，用来区分“纯红”和“洋红”这类混合色。 */
    val isPrimary: Boolean
        get() = listOf(red, green, blue).count { it == 255 } == 1

    companion object {
        /** PH-01 的顺序：白、黑、红、绿、蓝、青、品红、黄，便于逐项确认每个子像素。 */
        val PH01: List<SolidColorFrame> = listOf(
            SolidColorFrame("白", 255, 255, 255),
            SolidColorFrame("黑", 0, 0, 0),
            SolidColorFrame("红", 255, 0, 0),
            SolidColorFrame("绿", 0, 255, 0),
            SolidColorFrame("蓝", 0, 0, 255),
            SolidColorFrame("青", 0, 255, 255),
            SolidColorFrame("品红", 255, 0, 255),
            SolidColorFrame("黄", 255, 255, 0),
        )
    }
}
