// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content.pattern

import android.graphics.Bitmap
import android.graphics.Color
import com.pico.spatial.core.ecs.AnchorComponent
import com.pico.spatial.core.ecs.AnchorEntity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.anchor.AnchorTarget
import com.pico.spatial.core.ecs.resource.AssetBundle
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MaterialTextureParameter
import com.pico.spatial.core.ecs.resource.MaterialTextureSampler
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.SamplerMagFilter
import com.pico.spatial.core.ecs.resource.SamplerMinFilter
import com.pico.spatial.core.ecs.resource.SamplerWrapMode
import com.pico.spatial.core.ecs.resource.ShaderGraphMaterial
import com.pico.spatial.core.ecs.resource.TextureCreateOption
import com.pico.spatial.core.ecs.resource.TextureMipmapMode
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    private val solidMaterial: UnlitMaterial,
    private val mesh: MeshResource,
) {
    private var texture: TextureResource? = null
    private var textureMaterial: UnlitMaterial? = null
    private var eyeMaskMaterial: ShaderGraphMaterial? = null
    private var showingMask = false

    /** 首次编译材质可能跨帧，加载期间仍允许返回和空闲退出。 */
    suspend fun prepareEyeMask() {
        if (eyeMaskMaterial != null) return
        var loaded: ShaderGraphMaterial? = null
        try {
            withContext(Dispatchers.IO) {
                AssetBundle.load("asset://eye-mask.bundle").use { bundle ->
                    val material = ShaderGraphMaterial.loadFromAssetBundle(bundle, "Scenes/EyeMask/Root/EyeMask")
                    loaded = material
                    material.toGlobal()
                }
            }
            eyeMaskMaterial = loaded
            loaded = null
        } finally {
            loaded?.close()
        }
    }

    /** 单次参数写入同时交换两眼的黑白场。检测面几何与普通纯色完全相同。 */
    fun setEyeMask(leftWhite: Boolean) {
        val material = checkNotNull(eyeMaskMaterial)
        material.setParameter("leftWhite", if (leftWhite) 1f else 0f)
        if (!showingMask) {
            root.components.get<ModelComponent>()!!.materials[0] = material
            showingMask = true
            releaseTexture()
        }
    }

    private fun releaseTexture() {
        textureMaterial?.close()
        textureMaterial = null
        texture?.close()
        texture = null
    }

    /**
     * 单色铺满。
     *
     * SDK 的纹理参数不能清空。切回独立的纯色材质，再释放上一幅图案。
     */
    fun setColor(argb: Int) {
        val color = Color4(Color.red(argb) / 255f, Color.green(argb) / 255f, Color.blue(argb) / 255f, 1f)
        solidMaterial.setBaseColor(color)
        if (textureMaterial != null || showingMask) {
            root.components.get<ModelComponent>()!!.materials[0] = solidMaterial
            showingMask = false
            releaseTexture()
        }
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
        val sampler = MaterialTextureSampler().apply {
            magFilter = if (nearest) SamplerMagFilter.NEAREST else SamplerMagFilter.LINEAR
            minFilter = if (nearest) SamplerMinFilter.NEAREST else SamplerMinFilter.LINEAR
            sWrapMode = SamplerWrapMode.CLAMP_TO_EDGE
            tWrapMode = SamplerWrapMode.CLAMP_TO_EDGE
        }
        val created = TextureResource.create(bitmap, option).apply { toGlobal() }
        var newMaterial: UnlitMaterial? = null
        try {
            val material = textureMaterial ?: createMaterial().also { newMaterial = it }
            material.setBaseColorTextureParameter(MaterialTextureParameter(created, sampler))
            if (textureMaterial == null) {
                root.components.get<ModelComponent>()!!.materials[0] = material
                textureMaterial = material
                showingMask = false
            }
        } catch (failure: Exception) {
            newMaterial?.close()
            created.close()
            throw failure
        }
        // 新纹理已经挂上，再释放旧的，避免中间出现一帧没有纹理。
        texture?.close()
        texture = created
    }

    fun destroy() {
        root.destroy()
        releaseTexture()
        eyeMaskMaterial?.close()
        solidMaterial.close()
        mesh.close()
    }

    companion object {
        private fun createMaterial() = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
            // 解绑时 SDK 会释放局部资源。纯色材质还要再次使用，所有权留给检测面。
            toGlobal()
            setCullingMode(MaterialCullingMode.NONE)
            setApplyToneMapping(false)
        }

        fun create(): FullFieldPlane {
            val mesh = MeshResource.createPlane(SCREEN_EDGE_METERS, SCREEN_EDGE_METERS, 0f).apply { toGlobal() }
            val material = createMaterial().apply { setBaseColor(Color4(0f, 0f, 0f, 1f)) }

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
