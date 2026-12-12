// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import android.graphics.Bitmap
import com.pico.spatial.core.ecs.AnchorComponent
import com.pico.spatial.core.ecs.AnchorEntity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.anchor.AnchorTarget
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MaterialTextureParameter
import com.pico.spatial.core.ecs.resource.MaterialTextureSampler
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.SamplerMagFilter
import com.pico.spatial.core.ecs.resource.SamplerMinFilter
import com.pico.spatial.core.ecs.resource.SamplerWrapMode
import com.pico.spatial.core.ecs.resource.TextureCreateOption
import com.pico.spatial.core.ecs.resource.TextureMipmapMode
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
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
 * 铺满整个视场的检测面。
 *
 * 用 ECS 平面而不是 2D 面板：平面按原生分辨率光栅化，不经过 2D 表面再采样。
 * [UnlitMaterial] 关掉色调映射后，输出值就是位图里的颜色。
 *
 * 模型直接挂在锚定实体上，而不是挂成子节点——子节点实测拿不到锚定的运行时变换，
 * 画面会留在场景原点，用户只看到提示条。
 *
 * 所有方法都只能在主线程调用。
 */
internal class FullFieldPlane private constructor(
    val root: AnchorEntity,
    private val material: UnlitMaterial,
    private val mesh: MeshResource,
) {
    private var texture: TextureResource? = null

    /**
     * 单色铺满。
     *
     * 走 2×2 位图而不是 `setBaseColor`，是为了让「纯色」和「图案」共用一条纹理路径：
     * 材质上的颜色和纹理相乘，混用会让纯色被上一帧的纹理污染。
     */
    fun setColor(argb: Int) {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(argb)
        setBitmap(bitmap, nearest = true)
        bitmap.recycle()
    }

    /**
     * 把一张位图铺到检测面上。
     *
     * @param nearest 硬边图案（棋盘、网格）传 true，避免放大时被线性插值糊掉。
     *   渐变和文字传 false。
     */
    fun setBitmap(bitmap: Bitmap, nearest: Boolean = false) {
        val option = TextureCreateOption().apply {
            // 检测图案不做 mipmap：1 px 棋盘一旦生成 mipmap 就会被平均成灰色。
            mipmapMode = TextureMipmapMode.NONE
        }
        val created = TextureResource.create(bitmap, option)
        val sampler = MaterialTextureSampler().apply {
            magFilter = if (nearest) SamplerMagFilter.NEAREST else SamplerMagFilter.LINEAR
            minFilter = if (nearest) SamplerMinFilter.NEAREST else SamplerMinFilter.LINEAR
            sWrapMode = SamplerWrapMode.CLAMP_TO_EDGE
            tWrapMode = SamplerWrapMode.CLAMP_TO_EDGE
        }
        material.setBaseColorTextureParameter(MaterialTextureParameter(created, sampler))
        // 新纹理已经挂上，再释放旧的，避免中间出现一帧没有纹理。
        texture?.close()
        texture = created
    }

    fun destroy() {
        root.destroy()
        texture?.close()
        texture = null
        material.close()
        mesh.close()
    }

    companion object {
        fun create(): FullFieldPlane {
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
            return FullFieldPlane(anchor, material, mesh)
        }
    }
}
