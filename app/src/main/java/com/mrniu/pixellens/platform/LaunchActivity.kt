// Copyright The PixelLens Contributors

package com.mrniu.pixellens.platform

import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

/**
 * 入口 Activity。
 *
 * Stage 容器会把左手 `Y` / 右手 `B` 当成 Android 返回事件交给系统，不拦的话系统直接退出应用。
 * 系统返回事件（`OnBackInvokedCallback`）转给场景（退回上一级），由场景决定是留在应用里还是退出。
 *
 * 手柄的 `B` / `Y` 不走这里：PICO Stage 运行时会吞掉 `KEYCODE_BACK`，按键到不了 Activity，
 * 所以那两个键在 `content/input/ControllerInput` 里直接读状态。
 */
class LaunchActivity : SpatialLaunchActivity() {

    private val backCallback = OnBackInvokedCallback { BackDispatch.dispatch() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            backCallback,
        )
    }

    override fun onDestroy() {
        onBackInvokedDispatcher.unregisterOnBackInvokedCallback(backCallback)
        super.onDestroy()
    }
}
