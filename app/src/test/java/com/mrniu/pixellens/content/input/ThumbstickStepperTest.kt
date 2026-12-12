// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.input

import com.mrniu.pixellens.core.NavCommand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 摇杆翻帧的边界：一次推到底只翻一帧，回中后才能再翻。 */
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
}
