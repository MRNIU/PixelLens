// Copyright The PixelLens Contributors

package com.mrniu.pixellens.platform

/**
 * 系统返回键的分发点。
 *
 * Activity 注册 `OnBackInvokedCallback` / `KEYCODE_BACK`，把系统返回转给当前场景。
 * 手柄的 `B` / `Y` 不经过这里——Stage 运行时吞掉了返回键，那两个键在
 * `content/input/ControllerInput` 里直接读。
 *
 * 场景树只有一份，所以这里是单处理函数；Activity 负责注册/注销，场景负责安装/清除。
 */
internal object BackDispatch {
    private var listener: (() -> Unit)? = null

    fun install(handler: () -> Unit) {
        listener = handler
    }

    fun clear() {
        listener = null
    }

    /** @return 有场景处理返回时 true；场景还没就绪时 false，由调用方决定。 */
    fun dispatch(): Boolean {
        val handler = listener ?: return false
        handler()
        return true
    }
}
