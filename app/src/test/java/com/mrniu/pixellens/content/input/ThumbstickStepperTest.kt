// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.input

import com.mrniu.pixellens.core.NavCommand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 摇杆翻帧边界与同次采样的组合输入。 */
class ThumbstickStepperTest {

    @Test
    fun `左右推到底各发一次命令`() {
        val stepper = ThumbstickStepper()
        assertEquals(NavCommand.Next, stepper.onStick(0.9f))
        // 换方向也要先回中：一次推到底只算一次。
        assertNull(stepper.onStick(-0.9f))
        assertNull(stepper.onStick(0f))
        assertEquals(NavCommand.Previous, stepper.onStick(-0.9f))
    }

    @Test
    fun `保持推住不会连续翻帧`() {
        val stepper = ThumbstickStepper()
        assertEquals(NavCommand.Next, stepper.onStick(0.9f))
        assertNull(stepper.onStick(0.95f))
        assertNull(stepper.onStick(0.8f))
        assertNull(stepper.onStick(0.5f))
    }

    @Test
    fun `回到中位后重新武装`() {
        val stepper = ThumbstickStepper()
        assertEquals(NavCommand.Next, stepper.onStick(0.9f))
        assertNull(stepper.onStick(0.1f))
        assertEquals(NavCommand.Next, stepper.onStick(0.9f))
    }

    @Test
    fun `阈值附近抖动不触发`() {
        val stepper = ThumbstickStepper()
        repeat(20) {
            assertNull(stepper.onStick(0.6f))
            assertNull(stepper.onStick(-0.6f))
        }
        assertNull(stepper.onStick(Float.NaN))
    }

    @Test
    fun `同时按 A 和 X 先标记再推进且按住不重复`() {
        val input = ControllerInput()
        val markAndNext = listOf(NavCommand.Mark, NavCommand.Next)
        assertEquals(markAndNext, input.onSample(a = true, x = true))
        assertEquals(emptyList(), input.onSample(a = true, x = true))
        assertEquals(emptyList(), input.onSample())
        assertEquals(markAndNext, input.onSample(leftStickX = -1f, a = true, x = true))
    }

    @Test
    fun `返回独占采样且松开返回后不会补发其他输入`() {
        for ((b, y) in listOf(true to false, false to true, true to true)) {
            val input = ControllerInput()
            assertEquals(
                listOf(NavCommand.Back),
                input.onSample(leftStickX = 1f, rightStickX = 1f, a = true, b = b, x = true, y = y),
            )
            assertEquals(emptyList(), input.onSample(leftStickX = 1f, rightStickX = 1f, a = true, x = true))
        }
    }

    @Test
    fun `双摇杆同推只翻一帧且各自回中后可再次触发`() {
        val input = ControllerInput()
        assertEquals(listOf(NavCommand.Next), input.onSample(leftStickX = 1f, rightStickX = 1f))
        assertEquals(emptyList(), input.onSample(leftStickX = 1f, rightStickX = 1f))
        assertEquals(emptyList(), input.onSample(leftStickX = 1f))
        assertEquals(listOf(NavCommand.Previous), input.onSample(rightStickX = -1f))
        assertEquals(listOf(NavCommand.Next), input.onSample(leftStickX = 1f))
        assertEquals(listOf(NavCommand.Previous), input.onSample(leftStickX = 1f, rightStickX = -1f))
    }

    @Test
    fun `双摇杆反向同推先标记再按左摇杆翻帧`() {
        val input = ControllerInput()
        assertEquals(
            listOf(NavCommand.Mark, NavCommand.Previous),
            input.onSample(leftStickX = -1f, rightStickX = 1f, x = true),
        )
        assertEquals(emptyList(), input.onSample(leftStickX = -1f, rightStickX = 1f))
    }
}
