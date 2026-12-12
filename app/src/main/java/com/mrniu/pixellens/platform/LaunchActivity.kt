// Copyright 2026 MRNIU

package com.mrniu.pixellens.platform

import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

/**
 * 应用唯一的 Activity。
 *
 * 采用 PICO Spatial 模板的 stub 实现：真正的窗口容器由 SpatialApplication 中的
 * `launch(::mainApp)` 接管，窗口形态（planar / volumetric）在 AndroidManifest 的
 * `pico.spatial.windowcontainer.*` meta-data 中声明。
 */
class LaunchActivity : SpatialLaunchActivity()
