// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import com.mrniu.pixellens.core.SolidColorFrame
import com.pico.spatial.core.ecs.AnchorComponent
import com.pico.spatial.core.ecs.AnchorEntity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.anchor.AnchorTarget
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3

/** 面板到眼睛的距离，单位米。 */
internal const val SCREEN_DISTANCE_METERS = 1.2f

/**
 * 面板边长，单位米。
 *
 * 1.2 m 处 3.6 m 的方形每边约 ±56°，超过 PICO Space Pro 的可见范围，
 * 转头时四周边缘不会露出来。
 */
private const val SCREEN_EDGE_METERS = 3.6f

/**
 * 一块始终跟着头显、铺满视野的纯色面板。
 *
 * 用 ECS 平面而不是 2D 面板：平面按原生分辨率光栅化，不经过 2D 表面再采样；
 * [UnlitMaterial] 关掉色调映射后，输出值就是 [SolidColorFrame] 里设定的颜色。
 *
 * 模型直接挂在锚定实体上，而不是挂成子节点——子节点实测拿不到锚定的运行时变换。
 *
 * 只能在主线程创建和销毁。
 */
internal class SolidColorPanel private constructor(
    val root: AnchorEntity,
    private val material: UnlitMaterial,
) {
    fun show(frame: SolidColorFrame) {
        material.setBaseColor(
            Color4(
                frame.red / 255f,
                frame.green / 255f,
                frame.blue / 255f,
                1f,
            ),
        )
    }

    fun destroy() {
        root.destroy()
        material.close()
    }

    companion object {
        fun create(): SolidColorPanel {
            val mesh = MeshResource.createPlane(SCREEN_EDGE_METERS, SCREEN_EDGE_METERS, 0f)
            val material = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
                // 双面渲染，避免朝向判断错误时整块消失。
                setCullingMode(MaterialCullingMode.NONE)
                // 屏测要求原样输出，不能经过色调映射压低高光。
                setApplyToneMapping(false)
            }

            val anchor = AnchorEntity(AnchorTarget.createCameraTarget())
            anchor.components.get<AnchorComponent>()?.apply {
                trackingMode = AnchorComponent.TrackingMode.CONTINUOUS
                positionOffset = Vector3(0f, 0f, -SCREEN_DISTANCE_METERS)
                rotationOffset = Quat.identity()
            }
            anchor.components.set(ModelComponent(mesh, material))
            return SolidColorPanel(anchor, material)
        }
    }
}
