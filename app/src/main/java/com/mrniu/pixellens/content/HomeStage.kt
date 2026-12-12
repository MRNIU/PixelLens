// Copyright The PixelLens Contributors

package com.mrniu.pixellens.content

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrniu.pixellens.content.i18n.LocalStrings
import com.mrniu.pixellens.content.i18n.Strings
import com.mrniu.pixellens.content.i18n.systemLanguage
import com.mrniu.pixellens.content.input.rememberControllerCommands
import com.mrniu.pixellens.content.pattern.FrameSource
import com.mrniu.pixellens.content.pattern.FullFieldPlane
import com.mrniu.pixellens.core.Argb
import com.mrniu.pixellens.core.FrameSpec
import com.mrniu.pixellens.core.NavCommand
import com.mrniu.pixellens.core.PatternSpec
import com.mrniu.pixellens.platform.BackDispatch
import com.pico.spatial.core.ecs.AnchorComponent
import com.pico.spatial.core.ecs.AnchorEntity
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.anchor.AnchorTarget
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.hmd.HMDTrackingData
import com.pico.spatial.tracking.hmd.HMDTrackingProvider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.stereoImage.StereoImage
import com.pico.spatial.ui.design.stereoImage.TextureLayout
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.platform.LengthUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt
import java.util.Locale

/** 控制条停留时间。检测画面必须干净，所以默认只出现几秒。 */
private const val HUD_VISIBLE_MILLIS = 6000L

/**
 * 无操作超时。
 *
 * 检测画面大多是静态的，长时间停留会在面板上留下残影，极端情况下烧屏。
 * 检测中到点就停止并回目录；留在目录页到点则退出应用，把画面留给系统。
 */
private const val IDLE_TIMEOUT_MILLIS = 30_000L

/** UI 面板到眼睛的距离。比检测面近，保证绘制在画面之上。 */
private const val PANEL_DISTANCE_METERS = 1.05f

/**
 * 双目 / 动态覆盖层到眼睛的距离。
 *
 * 覆盖层放在 1.1 m：更近时面板会顶到近裁剪面，更远时同样尺寸覆盖的角度变小。
 */
private const val OVERLAY_DISTANCE_METERS = 1.1f

/** 目录、控制条、报告共用的面板尺寸。 */
private val MENU_WIDTH = 1200.dp
private val MENU_HEIGHT = 720.dp

/**
 * 双目覆盖层的实际尺寸，单位米，和 [FullFieldPlane] 的检测面一致。
 *
 * 面板尺寸必须按米给：按 dp 给时平台会在约 1600 dp 处封顶，只盖住视场中间一半左右。
 * 按米给能覆盖到约 74% × 75%，再往上加尺寸不生效（平台还有一层封顶）。
 * 仍然铺不满整个视场，原因和后续方案见 issue #1；单眼时边缘会看到检测面本身。
 */
private const val OVERLAY_EDGE_METERS = 3.6f

/** 动态画面（方块扫过、文字滚动）的面板尺寸，单位 dp。 */
private val DYNAMIC_WIDTH = 1600.dp
private val DYNAMIC_HEIGHT = 900.dp

/**
 * 检测场景的根节点。
 *
 * 整个应用在一个 Full 沉浸的 Stage 里完成：没有窗口边框、没有环境透传，画面直接铺满双眼视场。
 *
 * 场景由三层组成，每层职责单一：
 * 1. [FullFieldPlane]：铺满视场的 ECS 平面，承载纯色和静态图案。走原生光栅化，不经过 2D 表面采样。
 * 2. 覆盖层：只给双目帧和动态帧使用。双目要走 `StereoImage`（左半屏给左眼），动态帧走 Compose 逐帧绘制。
 * 3. 控制面板：目录、控制条、报告都是同一个相机锚定面板，内容随页面切换。
 *
 * 输入全部归一到 [NavCommand]：手柄快捷键在 [rememberControllerCommands] 里转换，
 * 面板上的按钮直接调用 [AppState.apply]，低头由 [HMDTrackingProvider] 判断。
 */
@Composable
fun HomeStage() {
    // 跟随系统语言：配置变化时 language 变，整棵树取到新的文案。
    val language = systemLanguage()
    val strings = remember(language) { Strings.forLanguage(language) }
    CompositionLocalProvider(LocalStrings provides strings) {
        StageContent()
    }
}

@Composable
private fun StageContent() {
    val app = remember { AppState() }
    val controllerCommands = rememberControllerCommands()

    // 面板尺寸直接用 dp，而不是从米换算：换算出来的 dp 和面板自己的像素密度对不上，
    // 内容会比面板宽，右侧控件被裁掉。官方示例也是直接给 dp（1200×720、2048×1440）。
    val menuPanelSize = panelSize(MENU_WIDTH, MENU_HEIGHT)
    val dynamicPanelSize = panelSize(DYNAMIC_WIDTH, DYNAMIC_HEIGHT)
    // 按米给尺寸：dp 尺寸会被平台封顶，铺不满视场。
    val overlayMetricSize = panelSize(OVERLAY_EDGE_METERS, OVERLAY_EDGE_METERS, LengthUnit.Meters)

    // 面板和覆盖层都挂在相机锚定实体下，跟着头显走。
    val panelContent = attachmentPanelComponent(size = menuPanelSize) {
        when (app.page) {
            Page.HOME -> HomePage(app)
            // 控制条藏起来后，面板仍然接手势：左右拖动就能翻帧。
            Page.CHECK -> Box(Modifier.fillMaxSize().frameSwipe(app)) {
                if (app.hudVisible) CheckHud(app)
            }
            Page.REPORT -> ReportPage(app)
        }
    }
    val stereoImage = remember { mutableStateOf<ImageBitmap?>(null) }
    val stereoPanel = attachmentPanelComponent(size = overlayMetricSize) { StereoTile(stereoImage) }
    val dynamicPanel = attachmentPanelComponent(size = dynamicPanelSize) {
        DynamicOverlay(app)
    }

    val panelRoot = remember { Tracked<Entity>() }
    val stereoAnchor = remember { Tracked<AnchorEntity>() }
    val dynamicAnchor = remember { Tracked<AnchorEntity>() }
    val planeReady = remember { mutableStateOf(false) }

    // 手柄命令回到主线程消费，和按钮走同一个入口。
    LaunchedEffect(controllerCommands) {
        controllerCommands.collect { app.apply(it) }
    }

    // 控制条自动收起。
    LaunchedEffect(app.hudToken) {
        if (app.page == Page.CHECK) {
            delay(HUD_VISIBLE_MILLIS)
            app.concealHud()
        }
    }

    // 低头唤出控制条：不需要手柄，也不需要任何权限。
    val hmd = remember { HMDTrackingProvider() }
    var hmdData by remember { mutableStateOf<HMDTrackingData?>(null) }
    DisposableEffect(hmd) {
        hmd.start()
        onDispose { hmd.stop() }
    }
    LaunchedEffect(hmd) {
        hmd.dataFlow.collect { hmdData = it }
    }
    LaunchedEffect(hmdData) {
        val rotation = hmdData?.hmdPose?.rotation ?: return@LaunchedEffect
        // 旋转 (0,0,-1) 后的 Y 分量：2(wx - yz)，-1 是正下方。
        app.onHeadForward(2f * (rotation.w * rotation.x - rotation.y * rotation.z))
    }

    // 系统返回（手柄 B/Y）：检测中退回目录，报告页回目录，目录页再按才退出应用。
    val context = LocalContext.current
    DisposableEffect(context) {
        val activity = context.findActivity()
        BackDispatch.install {
            if (app.page == Page.HOME) activity?.finish() else app.apply(NavCommand.Back)
        }
        onDispose { BackDispatch.clear() }
    }

    // 无操作保护：静态画面停留过久会留下残影，到点就停止检测、退回目录，再闲就退出。
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            val idle = System.currentTimeMillis() - app.lastInputMillis
            if (idle >= IDLE_TIMEOUT_MILLIS && !app.onIdleTimeout()) {
                context.findActivity()?.finish()
            }
        }
    }

    // 双目画面和动态画面互斥，同一时刻只启用其中一组覆盖层。
    val frame = app.session.frame
    val stereoOn = app.page == Page.CHECK && frame is FrameSpec.Stereo
    val dynamicOn = app.page == Page.CHECK && isDynamic(frame)

    LaunchedEffect(stereoOn, dynamicOn) {
        stereoAnchor.value?.enabled = stereoOn
        dynamicAnchor.value?.enabled = dynamicOn
    }

    // 拼接的每块面板都读同一张双目位图，所以只在帧变化时生成一次。
    LaunchedEffect(app.page, frame) {
        stereoImage.value = if (app.page == Page.CHECK && frame is FrameSpec.Stereo) {
            withContext(Dispatchers.Default) {
                stereoBitmap(frame.leftArgb, frame.rightArgb).asImageBitmap()
            }
        } else {
            null
        }
    }

    // 页面或帧变化时把内容送到检测面。渲染在位图线程完成，主线程只做资源替换。
    LaunchedEffect(app.page, app.session.checkIndex, app.session.frameIndex, planeReady.value) {
        val plane = app.plane ?: return@LaunchedEffect
        val frame = app.session.frame
        if (app.page != Page.CHECK || frame == null || frame is FrameSpec.Stereo) {
            plane.setColor(Argb.BLACK)
            return@LaunchedEffect
        }
        val raster = withContext(Dispatchers.Default) { FrameSource.raster(frame) }
        if (raster != null) plane.setBitmap(raster.bitmap, raster.nearest)
    }

    SpatialView(modifier = Modifier.fillMaxSize()) { content, _ ->
        val plane = FullFieldPlane.create()
        content.addEntity(plane.root)
        app.plane = plane
        planeReady.value = true

        panelRoot.value = cameraAnchor(PANEL_DISTANCE_METERS).apply {
            addChild(
                Entity().apply {
                    components.set(panelContent)
                },
            )
        }.also { content.addEntity(it) }

        // 覆盖层面板直接挂在锚定实体上，和 FullFieldPlane 一样：子节点拿不到锚定的运行时变换。
        stereoAnchor.value = cameraAnchor(OVERLAY_DISTANCE_METERS).apply {
            components.set(stereoPanel)
            enabled = false
        }.also { content.addEntity(it) }

        dynamicAnchor.value = cameraAnchor(OVERLAY_DISTANCE_METERS).apply {
            components.set(dynamicPanel)
            enabled = false
        }.also { content.addEntity(it) }
    }

    DisposableEffect(Unit) {
        onDispose {
            // FullFieldPlane 拥有自己的纹理和材质，必须显式释放。
            app.plane?.destroy()
            app.plane = null
            panelRoot.value?.destroy()
            stereoAnchor.value?.destroy()
            dynamicAnchor.value?.destroy()
        }
    }
}

/**
 * 手势翻帧。
 *
 * 在面板上左右拖动：向左是下一帧，向右是上一帧，和翻卡片的方向一致。
 * 一次拖动只翻一帧——翻过头比多点一次更麻烦。按钮的点击不受影响：拖动要越过触摸阈值
 * 才会被识别，单纯的捏合点击不会触发翻帧。
 */
@Composable
private fun Modifier.frameSwipe(app: AppState): Modifier {
    val distance = with(LocalDensity.current) { SWIPE_DISTANCE.toPx() }
    return pointerInput(distance) {
        var travelled = 0f
        var fired = false
        detectHorizontalDragGestures(
            onDragStart = {
                travelled = 0f
                fired = false
            },
            onDragEnd = {
                travelled = 0f
                fired = false
            },
            onDragCancel = {
                travelled = 0f
                fired = false
            },
        ) { change, dragAmount ->
            if (fired) return@detectHorizontalDragGestures
            change.consume()
            travelled += dragAmount
            if (abs(travelled) >= distance) {
                fired = true
                app.apply(if (travelled < 0f) NavCommand.Next else NavCommand.Previous)
            }
        }
    }
}

/** 识别成翻页所需的水平位移。太短会把按钮上的轻微滑动当成翻帧。 */
private val SWIPE_DISTANCE = 140.dp

/** 刷新率探针：图案参数按 2048 「纹理像素」给出，这里换算成面板宽度比例。 */
private const val REFRESH_PROBE_REFERENCE_PX = 2048f

/** 刷新率探针的统计窗口，约一秒半的帧数。 */
private const val PROBE_WINDOW_FRAMES = 90

/**
 * 需要逐帧重绘的图案：方块扫过、文字滚动、刷新率探针。
 * 它们用 Compose 面板按帧重绘，而不是每次换一张纹理。
 */
private fun isDynamic(frame: FrameSpec?): Boolean =
    frame is FrameSpec.Pattern &&
        (
            frame.spec is PatternSpec.MovingBlock ||
                frame.spec is PatternSpec.ScrollingText ||
                frame.spec is PatternSpec.RefreshProbe
            )

/** 双目画面的一块拼接面板：整张位图左右并排铺满，左右眼各取一半。 */
@Composable
private fun StereoTile(image: State<ImageBitmap?>) {
    val bitmap = image.value ?: return
    StereoImage(
        bitmap = bitmap,
        textureLayout = TextureLayout.SideBySide,
        modifier = Modifier.fillMaxSize(),
    )
}

/** 动态画面：逐帧重绘，不经过纹理链，避免每帧重建纹理资源。 */
@Composable
private fun DynamicOverlay(app: AppState) {
    if (app.page != Page.CHECK) return
    val frame = app.session.frame as? FrameSpec.Pattern ?: return
    when (val spec = frame.spec) {
        is PatternSpec.MovingBlock -> MovingBlockView(spec, Modifier.fillMaxSize())
        is PatternSpec.ScrollingText -> ScrollingTextView(spec, Modifier.fillMaxSize())
        is PatternSpec.RefreshProbe -> RefreshProbeView(spec, Modifier.fillMaxSize())
        else -> Unit
    }
}

/**
 * 左右并排的双目图：左半屏给左眼，右半屏给右眼。
 *
 * 必须画成一张足够大的位图。2×1 的位图放大到整块面板时会被线性插值成一片渐变，
 * 左右眼的纯色就变成了灰阶，检测结果不可信。
 */
private fun stereoBitmap(leftArgb: Int, rightArgb: Int): Bitmap {
    val width = 1024
    val height = 512
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint().apply { isAntiAlias = false }
    paint.color = leftArgb
    canvas.drawRect(0f, 0f, width / 2f, height.toFloat(), paint)
    paint.color = rightArgb
    canvas.drawRect(width / 2f, 0f, width.toFloat(), height.toFloat(), paint)
    return bitmap
}

/**
 * 方块横向扫过。
 *
 * 用 `withFrameNanos` 自己算进度，而不是补间动画：这里要的是「稳定周期」，不是缓动曲线。
 */
@Composable
private fun MovingBlockView(spec: PatternSpec.MovingBlock, modifier: Modifier) {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(spec.periodMillis) {
        val period = spec.periodMillis * 1_000_000L
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> progress = ((now - start) % period).toFloat() / period }
        }
    }
    Canvas(modifier = modifier.background(Color(spec.backgroundArgb))) {
        val blockWidth = size.width * 0.12f
        val x = (size.width - blockWidth) * progress
        drawRect(
            color = Color(spec.blockArgb),
            topLeft = Offset(x, 0f),
            size = Size(blockWidth, size.height),
        )
    }
}

/**
 * 刷新率与帧间隔抖动。
 *
 * 白条每帧前进固定距离，而不是按时间插值：帧间隔一旦不均，白条就会顿一下。
 * 同时统计最近若干帧的实际帧间隔，给出帧率和抖动，用来区分「画面卡」和「面板拖影」。
 */
@Composable
private fun RefreshProbeView(spec: PatternSpec.RefreshProbe, modifier: Modifier) {
    // 已经显示了多少帧。按帧计步，所以它的「速度」就是刷新率本身。
    var frames by remember { mutableStateOf(0) }
    var hertz by remember { mutableFloatStateOf(0f) }
    var jitterMillis by remember { mutableFloatStateOf(0f) }
    val intervals = remember { ArrayDeque<Long>() }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val delta = now - last
                last = now
                frames++
                if (delta > 0) {
                    intervals.addLast(delta)
                    while (intervals.size > PROBE_WINDOW_FRAMES) intervals.removeFirst()
                    val mean = intervals.average()
                    val variance = intervals.sumOf { (it - mean) * (it - mean) } / intervals.size
                    hertz = (1_000_000_000.0 / mean).toFloat()
                    jitterMillis = (sqrt(variance) / 1_000_000.0).toFloat()
                }
            }
        }
    }

    val barFraction = spec.barPx / REFRESH_PROBE_REFERENCE_PX
    val stepFraction = spec.stepPx / REFRESH_PROBE_REFERENCE_PX
    Box(modifier = modifier.background(Color(spec.backgroundArgb))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barWidth = size.width * barFraction
            val period = size.width + barWidth
            val offset = (frames * stepFraction * size.width) % period
            drawRect(
                color = Color(spec.barArgb),
                topLeft = Offset(offset - barWidth, 0f),
                size = Size(barWidth, size.height),
            )
        }
        Text(
            text = "%.1f Hz  ±%.2f ms".format(Locale.US, hertz, jitterMillis),
            color = Color(0xFF808080),
            fontSize = 28.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp),
        )
    }
}

/** 文字横向滚过。用 Compose 文字而不是位图，滚动时始终是原生清晰度。 */
@Composable
private fun ScrollingTextView(spec: PatternSpec.ScrollingText, modifier: Modifier) {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(spec.periodMillis) {
        val period = spec.periodMillis * 1_000_000L
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> progress = ((now - start) % period).toFloat() / period }
        }
    }
    BoxWithConstraints(modifier = modifier.background(Color(spec.backgroundArgb))) {
        val travel = maxWidth
        Text(
            text = spec.content,
            color = Color(spec.foregroundArgb),
            fontSize = (spec.sizePx / 3).coerceIn(16, 96).sp,
            modifier = Modifier.offset(x = travel * progress),
        )
    }
}

/** 相机锚定实体。偏移相对头显，转身时面板始终在正前方。 */
private fun cameraAnchor(distanceMeters: Float): AnchorEntity =
    AnchorEntity(AnchorTarget.createCameraTarget()).apply {
        components.get<AnchorComponent>()?.apply {
            trackingMode = AnchorComponent.TrackingMode.CONTINUOUS
            positionOffset = Vector3(0f, 0f, -distanceMeters)
            rotationOffset = Quat.identity()
        }
    }

/** 在重组之间持有原生对象，避免把它们塞进 Compose 状态比较。 */
private class Tracked<T : Any> {
    var value: T? = null
}

/** 从 Compose 的 Context 找到真正承载应用的 Activity，用来主动退出。 */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
