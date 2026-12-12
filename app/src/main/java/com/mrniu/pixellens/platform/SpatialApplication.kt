// Copyright 2026 MRNIU

package com.mrniu.pixellens.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.mrniu.pixellens.mainApp

/**
 * 进程入口：在 Application 启动时注册 Spatial 应用根节点。
 *
 * 不要把应用逻辑写在这里；根节点的组织放在 [com.mrniu.pixellens.mainApp]，
 * 具体页面放在 `content` 包。
 */
class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
