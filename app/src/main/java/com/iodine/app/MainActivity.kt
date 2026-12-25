package com.iodine.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ctx = LocalContext.current
            val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            MaterialTheme(colorScheme = scheme) { IodineControlCenter() }
        }
    }
}

private enum class ControlTab(val label: String) { STYLES("Styles"), MOTION("Feel"), SYSTEM("System") }
private enum class ExpressiveForm { COOKIE_7, CIRCLE, SQUIRCLE, HEXAGON, FLOWER_4 }

private data class ExpressiveHarmonicShape(
    val wCookie: Float, val wCircle: Float, val wSquircle: Float, val wHex: Float, val wFlower: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val baseR = min(size.width, size.height) * 0.44f
        val steps = 64
        val sumW = (wCookie + wCircle + wSquircle + wHex + wFlower).coerceAtLeast(0.001f)
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2.0 * PI).toFloat() - (PI / 2.0).toFloat()
            val r = baseR * (
                    wCookie * (0.96f + 0.088f * cos(7f * theta)) +
                            wCircle +
                            wSquircle * (0.94f + 0.072f * cos(4f * theta) + 0.011f * cos(8f * theta)) +
                            wHex * (0.96f + 0.058f * cos(6f * theta) + 0.011f * cos(12f * theta)) +
                            wFlower * (0.94f + 0.125f * cos(4f * theta))
                    ) / sumW
            val x = cx + r * cos(theta)
            val y = cy + r * sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

private fun isIodineServiceEnabled(context: Context): Boolean = runCatching {
    val expected = ComponentName(context, IodineAccessibilityService::class.java)
    val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    val splitter = TextUtils.SimpleStringSplitter(':').apply { setString(enabled) }
    while (splitter.hasNext()) {
        if (ComponentName.unflattenFromString(splitter.next()) == expected) return true
    }
    false
}.getOrDefault(false)

private fun norm(v: Float, lo: Float, hi: Float): Float = ((v - lo) / (hi - lo).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
private fun lerpRange(t: Float, lo: Float, hi: Float): Float = lo + t.coerceIn(0f, 1f) * (hi - lo)

private fun rollCuratedVibe(current: IodineConfig): IodineConfig {
    val vibes = listOf(
        current.copy(
            effect = IodineEffect.WATER_DROP, easingStyle = EasingStyle.SILK,
            bezierX1 = EasingStyle.SILK.x1, bezierY1 = EasingStyle.SILK.y1, bezierX2 = EasingStyle.SILK.x2, bezierY2 = EasingStyle.SILK.y2,
            durationMs = 940L, glowPreset = GlowPreset.ICE_CYAN, glowIntensity = 0.34f,
            grainIntensity = 0.16f, waterUnevenness = 0.42f, waterGloss = 1.05f, waterPockets = 5
        ),
        current.copy(
            effect = IodineEffect.EMOJI, emojiMotion = EmojiMotion.FLOAT, emojiFadeStyle = EmojiFadeStyle.SOFT,
            customEmoji = "🎈✨🫧", emojiDisappearAt = 0.62f, emojiFadeLength = 0.22f,
            easingStyle = EasingStyle.FLUID,
            bezierX1 = EasingStyle.FLUID.x1, bezierY1 = EasingStyle.FLUID.y1, bezierX2 = EasingStyle.FLUID.x2, bezierY2 = EasingStyle.FLUID.y2,
            durationMs = 1120L, glowPreset = GlowPreset.MATERIAL_YOU, glowIntensity = 0.28f,
            grainIntensity = 0.12f, emojiFloatSway = 1.05f, emojiFloatHeight = 1.0f
        ),
        current.copy(
            effect = IodineEffect.EMOJI, emojiMotion = EmojiMotion.TWIRL, emojiFadeStyle = EmojiFadeStyle.DRIFT_OUT,
            customEmoji = "🌸✨🦋", emojiDisappearAt = 0.68f, emojiFadeLength = 0.22f,
            easingStyle = EasingStyle.SILK,
            bezierX1 = EasingStyle.SILK.x1, bezierY1 = EasingStyle.SILK.y1, bezierX2 = EasingStyle.SILK.x2, bezierY2 = EasingStyle.SILK.y2,
            durationMs = 1080L, glowPreset = GlowPreset.ROSE, glowIntensity = 0.30f,
            grainIntensity = 0.14f, emojiSpinSpeed = 0.72f, emojiSpread = 1.08f
        ),
        current.copy(
            effect = IodineEffect.RIPPLE, easingStyle = EasingStyle.FLUID,
            bezierX1 = EasingStyle.FLUID.x1, bezierY1 = EasingStyle.FLUID.y1, bezierX2 = EasingStyle.FLUID.x2, bezierY2 = EasingStyle.FLUID.y2,
            durationMs = 980L, glowPreset = GlowPreset.NEON_MINT, glowIntensity = 0.28f,
            grainIntensity = 0.18f, rippleRings = 4, rippleSpacing = 0.13f, rippleSharpness = 0.56f
        ),
        current.copy(
            effect = IodineEffect.CRYSTAL, easingStyle = EasingStyle.EXPRESSIVE,
            bezierX1 = EasingStyle.EXPRESSIVE.x1, bezierY1 = EasingStyle.EXPRESSIVE.y1, bezierX2 = EasingStyle.EXPRESSIVE.x2, bezierY2 = EasingStyle.EXPRESSIVE.y2,
            durationMs = 860L, glowPreset = GlowPreset.PURE_WHITE, glowIntensity = 0.36f,
            grainIntensity = 0.22f, crystalShardSize = 36f, crystalGlint = 0.98f, crystalFrost = 0.48f
        ),
        current.copy(
            effect = IodineEffect.VORTEX, easingStyle = EasingStyle.SETTLE,
            bezierX1 = EasingStyle.SETTLE.x1, bezierY1 = EasingStyle.SETTLE.y1, bezierX2 = EasingStyle.SETTLE.x2, bezierY2 = EasingStyle.SETTLE.y2,
            durationMs = 960L, glowPreset = GlowPreset.IODINE_VIOLET, glowIntensity = 0.34f,
            grainIntensity = 0.15f, vortexTwist = 1.25f, vortexFilaments = 6, vortexPull = 0.18f
        ),
        current.copy(
            effect = IodineEffect.SHOCKWAVE, easingStyle = EasingStyle.EXPRESSIVE,
            bezierX1 = EasingStyle.EXPRESSIVE.x1, bezierY1 = EasingStyle.EXPRESSIVE.y1, bezierX2 = EasingStyle.EXPRESSIVE.x2, bezierY2 = EasingStyle.EXPRESSIVE.y2,
            durationMs = 880L, glowPreset = GlowPreset.AMBER, glowIntensity = 0.32f,
            grainIntensity = 0.14f, shockwaveZoom = 0.76f, shockwaveRebounds = 2, shockwaveClarity = 0.84f
        )
    )
    val candidates = vibes.filter {
        it.effect != current.effect || (it.effect == IodineEffect.EMOJI && it.emojiMotion != current.emojiMotion)
    }
    return if (candidates.isNotEmpty()) candidates[Random.nextInt(candidates.size)] else vibes.first()
}

@Composable
fun IodineControlCenter() {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val accentArgb = colors.primary.toArgb()

    var config by remember { mutableStateOf(IodinePrefs.load(context)) }
    var previousConfig by remember { mutableStateOf<IodineConfig?>(null) }
    var activeTab by remember { mutableStateOf(ControlTab.STYLES) }
    var gpuBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var hasCustomWallpaper by remember { mutableStateOf(WallpaperStore.hasCustomWallpaper(context)) }
    var showSensorMarker by remember { mutableStateOf(false) }
    var fullscreenOverlayRef by remember { mutableStateOf<UnlockOverlayView?>(null) }
    var miniOverlayRef by remember { mutableStateOf<UnlockOverlayView?>(null) }
    var isSavingWallpaper by remember { mutableStateOf(false) }
    var serviceEnabled by remember { mutableStateOf(isIodineServiceEnabled(context)) }
    var serviceDiag by remember { mutableStateOf(IodineAccessibilityService.lastDiagnostic) }
    var isDraggingPad by remember { mutableStateOf(false) }
    val latestConfig by rememberUpdatedState(config)
    val heroImageBitmap = remember(gpuBitmap) { gpuBitmap?.takeIf { !it.isRecycled }?.asImageBitmap() }
    val heroScrimBrush = remember { Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f))) }

    var heroForm by remember { mutableStateOf(ExpressiveForm.COOKIE_7) }
    var heroTargetRotation by remember { mutableStateOf(0f) }
    var heroScaleTarget by remember { mutableStateOf(1f) }

    val morphSpec = remember { spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessVeryLow) }
    val wCookie by animateFloatAsState(if (heroForm == ExpressiveForm.COOKIE_7) 1f else 0f, morphSpec, label = "hc")
    val wCircle by animateFloatAsState(if (heroForm == ExpressiveForm.CIRCLE) 1f else 0f, morphSpec, label = "hci")
    val wSquircle by animateFloatAsState(if (heroForm == ExpressiveForm.SQUIRCLE) 1f else 0f, morphSpec, label = "hsq")
    val wHex by animateFloatAsState(if (heroForm == ExpressiveForm.HEXAGON) 1f else 0f, morphSpec, label = "hhx")
    val wFlower by animateFloatAsState(if (heroForm == ExpressiveForm.FLOWER_4) 1f else 0f, morphSpec, label = "hfl")
    val heroRot by animateFloatAsState(heroTargetRotation, morphSpec, label = "hrot")
    val heroScale by animateFloatAsState(heroScaleTarget, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "hscale")
    val heroShape = remember(wCookie, wCircle, wSquircle, wHex, wFlower) { ExpressiveHarmonicShape(wCookie, wCircle, wSquircle, wHex, wFlower) }
    val badgeShape = remember { ExpressiveHarmonicShape(1f, 0f, 0f, 0f, 0f) }

    LaunchedEffect(Unit) {
        val forms = ExpressiveForm.entries
        while (isActive) {
            delay(4200L)
            val next = forms.filter { it != heroForm }
            heroForm = next[Random.nextInt(next.size)]
            heroTargetRotation += listOf(-22f, -15f, 15f, 22f).random()
        }
    }

    DisposableEffect(context) {
        val activity = context as? ComponentActivity
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    serviceEnabled = isIodineServiceEnabled(context)
                    serviceDiag = IodineAccessibilityService.lastDiagnostic
                }
                Lifecycle.Event.ON_PAUSE -> IodinePrefs.save(context, latestConfig)
                else -> Unit
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(config.wallpaperVersion) {
        gpuBitmap = withContext(Dispatchers.IO) { WallpaperStore.loadGpuBitmap(context) }
    }

    LaunchedEffect(config) {
        delay(160L)
        IodinePrefs.save(context, config)
    }

    LaunchedEffect(config, gpuBitmap) {
        val bmp = gpuBitmap ?: return@LaunchedEffect
        if (bmp.isRecycled) return@LaunchedEffect
        fullscreenOverlayRef?.updateState(config, bmp, accentArgb)
        miniOverlayRef?.updateState(config, bmp, accentArgb)
        delay(120L)
        while (isActive) {
            miniOverlayRef?.play()
            delay(config.durationMs + 760L)
        }
    }

    LaunchedEffect(activeTab) { isDraggingPad = false }

    fun updateConfig(newConfig: IodineConfig, saveImmediately: Boolean = false, recordUndo: Boolean = false) {
        if (recordUndo && newConfig != config) previousConfig = config
        config = newConfig
        if (saveImmediately) IodinePrefs.save(context, newConfig)
    }

    fun triggerFullscreenPreview(overrideConfig: IodineConfig = config) {
        val bmp = gpuBitmap ?: return
        if (bmp.isRecycled) return
        val view = fullscreenOverlayRef ?: return
        view.updateState(overrideConfig, bmp, accentArgb)
        view.play()
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isSavingWallpaper = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) { WallpaperStore.saveWallpaperFromUri(context, uri) }
                isSavingWallpaper = false
                if (ok) {
                    hasCustomWallpaper = true
                    updateConfig(config.copy(wallpaperVersion = System.currentTimeMillis()), saveImmediately = true)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState(), enabled = !isDraggingPad)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(shape = badgeShape, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer, modifier = Modifier.size(54.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("I", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            Text("53", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Iodine", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = colors.onBackground)
                        Text(
                            text = if (serviceEnabled) serviceDiag else "Accessibility service off",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (serviceEnabled) colors.primary else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(checked = config.enabled, onCheckedChange = { updateConfig(config.copy(enabled = it), saveImmediately = true) })
            }

            // Expressive Morphing Showcase Card
            Surface(shape = RoundedCornerShape(32.dp), color = colors.surfaceColorAtElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(214.dp)
                            .graphicsLayer { scaleX = heroScale; scaleY = heroScale; rotationZ = heroRot }
                            .clip(heroShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val forms = ExpressiveForm.entries
                                val next = forms.filter { it != heroForm }
                                heroForm = next[Random.nextInt(next.size)]
                                heroTargetRotation += listOf(-24f, -16f, 16f, 24f).random()
                                scope.launch { heroScaleTarget = 0.91f; delay(95); heroScaleTarget = 1f }
                                triggerFullscreenPreview()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = -heroRot }) {
                            heroImageBitmap?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                            AndroidView(
                                factory = { ctx ->
                                    UnlockOverlayView(ctx).apply {
                                        centerOriginForPreview = true
                                        miniOverlayRef = this
                                        gpuBitmap?.takeIf { !it.isRecycled }?.let { updateState(config, it, accentArgb) }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(Modifier.fillMaxSize().background(heroScrimBrush))
                            Column(
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp, start = 16.dp, end = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(config.effect.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Tap to preview full-screen", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.84f))
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = colors.surface.copy(alpha = 0.78f)) {
                            Text(
                                text = "${config.durationMs} ms  •  ${config.easingStyle.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryContainer,
                            modifier = Modifier.clip(CircleShape).clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextVibe = rollCuratedVibe(config)
                                val forms = ExpressiveForm.entries
                                heroForm = forms.filter { it != heroForm }.random()
                                heroTargetRotation += 28f
                                updateConfig(nextVibe, saveImmediately = true, recordUndo = true)
                                triggerFullscreenPreview(nextVibe)
                            }
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SparkleGlyph(colors.onSecondaryContainer, Modifier.size(13.dp))
                                Text("Vibe", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onSecondaryContainer)
                            }
                        }
                        AnimatedVisibility(visible = previousConfig != null) {
                            Surface(
                                shape = CircleShape,
                                color = colors.tertiaryContainer,
                                modifier = Modifier.clip(CircleShape).clickable {
                                    val prev = previousConfig ?: return@clickable
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    previousConfig = null
                                    updateConfig(prev, saveImmediately = true)
                                    triggerFullscreenPreview(prev)
                                }
                            ) {
                                Text("Undo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onTertiaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Surface(shape = CircleShape, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ControlTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val tabBg by animateColorAsState(if (selected) colors.primaryContainer else Color.Transparent, spring(Spring.DampingRatioMediumBouncy), label = "tabBg")
                                val tabScale by animateFloatAsState(if (selected) 1f else 0.96f, spring(Spring.DampingRatioMediumBouncy), label = "tabScale")
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer { scaleX = tabScale; scaleY = tabScale }
                                        .clip(CircleShape)
                                        .background(tabBg)
                                        .clickable {
                                            if (activeTab != tab) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                activeTab = tab
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    ControlTab.STYLES -> StylesTabContent(
                        config = config,
                        onDragStateChange = { isDraggingPad = it },
                        onSelectEffect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            updateConfig(config.copy(effect = it), saveImmediately = true, recordUndo = true)
                        },
                        onUpdate = { updateConfig(it) },
                        onPreview = { triggerFullscreenPreview() }
                    )
                    ControlTab.MOTION -> MotionTabContent(
                        config = config,
                        onDragStateChange = { isDraggingPad = it },
                        onUpdate = { updateConfig(it) },
                        onPreview = { triggerFullscreenPreview() }
                    )
                    ControlTab.SYSTEM -> SystemTabContent(
                        config = config,
                        heroImageBitmap = heroImageBitmap,
                        serviceEnabled = serviceEnabled,
                        serviceDiag = serviceDiag,
                        hasCustomWallpaper = hasCustomWallpaper,
                        isSavingWallpaper = isSavingWallpaper,
                        showSensorMarker = showSensorMarker,
                        onDragStateChange = { isDraggingPad = it },
                        onToggleMarker = { showSensorMarker = it },
                        onPickWallpaper = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onPreview = { triggerFullscreenPreview() },
                        onOpenAccessibility = { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } },
                        onTestOverlay = {
                            val ok = runCatching { IodineAccessibilityService.testSystemOverlay() }.getOrDefault(false)
                            scope.launch { delay(120); serviceDiag = if (ok) IodineAccessibilityService.lastDiagnostic else "Waiting for bind..." }
                        },
                        onTestLockscreen = {
                            val started = runCatching { IodineAccessibilityService.testLockscreenOverlayDelayed(); true }.getOrDefault(false)
                            serviceDiag = if (started) "Lock phone now! Testing in 3.5s..." else "Enable service first"
                        },
                        onUpdate = { updateConfig(it) },
                        onReset = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val defaults = IodineConfig(wallpaperVersion = config.wallpaperVersion)
                            updateConfig(defaults, saveImmediately = true, recordUndo = true)
                            triggerFullscreenPreview(defaults)
                        }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        AndroidView(
            factory = { ctx ->
                UnlockOverlayView(ctx).also {
                    fullscreenOverlayRef = it
                    gpuBitmap?.takeIf { bmp -> !bmp.isRecycled }?.let { bmp -> it.updateState(config, bmp, accentArgb) }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (showSensorMarker) {
            val markerColor = colors.primary
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width * config.originX, size.height * config.originY)
                drawCircle(markerColor, radius = 52f, center = c, style = Stroke(4f))
                drawCircle(markerColor.copy(alpha = 0.45f), radius = 12f, center = c)
            }
        }
    }
}

@Composable
private fun StylesTabContent(
    config: IodineConfig,
    onDragStateChange: (Boolean) -> Unit,
    onSelectEffect: (IodineEffect) -> Unit,
    onUpdate: (IodineConfig) -> Unit,
    onPreview: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showExact by remember(config.effect) { mutableStateOf(false) }
    val cachedShapes = remember {
        listOf(
            ExpressiveHarmonicShape(1f, 0f, 0f, 0f, 0f),
            ExpressiveHarmonicShape(0f, 0f, 0f, 0f, 1f),
            ExpressiveHarmonicShape(0f, 0f, 0f, 1f, 0f),
            ExpressiveHarmonicShape(0f, 0f, 1f, 0f, 0f),
            ExpressiveHarmonicShape(0f, 1f, 0f, 0f, 0f)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ExpressiveSectionCard(title = "Pick a Style", subtitle = config.effect.subtitle) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(IodineEffect.entries) { idx, effect ->
                    val selected = config.effect == effect
                    val shape = if (selected) cachedShapes[0] else cachedShapes[idx % cachedShapes.size]
                    val bg by animateColorAsState(if (selected) colors.primaryContainer else colors.surface, spring(Spring.DampingRatioMediumBouncy), label = "cookieBg")
                    val scale by animateFloatAsState(if (selected) 1.06f else 0.96f, spring(Spring.DampingRatioMediumBouncy), label = "itemScale")
                    val rot by animateFloatAsState(if (selected) 20f else 0f, spring(Spring.DampingRatioMediumBouncy), label = "itemRot")

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(90.dp).clip(RoundedCornerShape(20.dp)).clickable { onSelectEffect(effect) }.padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(74.dp).graphicsLayer { scaleX = scale; scaleY = scale; rotationZ = rot }.clip(shape).background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(effect.monogram, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant, modifier = Modifier.graphicsLayer { rotationZ = -rot })
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(effect.label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) colors.primary else colors.onSurface, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }

        AnimatedContent(targetState = config.effect, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) }, label = "effectSettings") { effect ->
            ExpressiveSectionCard(
                title = "Tune ${effect.label}",
                subtitle = if (effect == IodineEffect.EMOJI) "Pick a motion style and drag the fade bar" else "Drag the glowing dot to shape the feel visually"
            ) {
                when (effect) {
                    IodineEffect.WATER_DROP -> {
                        val wobblePath = remember { Path() }
                        XYTouchPad(
                            xNorm = norm(config.waterUnevenness, 0f, 1.3f), yNorm = norm(config.waterGloss, 0f, 1.4f),
                            leftLabel = "Smooth", rightLabel = "Organic", topLabel = "Glossy", bottomLabel = "Soft",
                            readoutText = "Wobble ${(config.waterUnevenness * 100).roundToInt()}%  •  Gloss ${(config.waterGloss * 100).roundToInt()}%",
                            onDragStateChange = onDragStateChange,
                            onChange = { nx, ny -> onUpdate(config.copy(waterUnevenness = lerpRange(nx, 0f, 1.3f), waterGloss = lerpRange(ny, 0f, 1.4f))) }
                        ) { w, h, nx, ny ->
                            val cx = w * 0.5f; val cy = h * 0.5f; val rBase = min(w, h) * 0.30f; val wob = nx * 0.16f
                            wobblePath.reset()
                            for (i in 0..64) {
                                val a = (i / 64f) * (2.0 * PI).toFloat()
                                val r = rBase * (1f + wob * sin(a * 3f) + wob * 0.5f * cos(a * 5f))
                                if (i == 0) wobblePath.moveTo(cx + cos(a) * r, cy + sin(a) * r) else wobblePath.lineTo(cx + cos(a) * r, cy + sin(a) * r)
                            }
                            wobblePath.close()
                            drawPath(wobblePath, colors.primary.copy(alpha = 0.22f + ny * 0.45f), style = Stroke(3f + ny * 5f))
                            val beads = config.waterPockets.coerceIn(0, 8)
                            for (i in 0 until beads) {
                                val a = i * (2.0 * PI / beads.coerceAtLeast(1)).toFloat()
                                drawCircle(colors.tertiary.copy(alpha = 0.25f + ny * 0.40f), 5f + ny * 4f, Offset(cx + cos(a) * rBase * 1.30f, cy + sin(a) * rBase * 1.30f))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        StepperPillRow("Dew Beads", "${config.waterPockets}", config.waterPockets > 0, config.waterPockets < 8,
                            { onUpdate(config.copy(waterPockets = (config.waterPockets - 1).coerceIn(0, 8))) },
                            { onUpdate(config.copy(waterPockets = (config.waterPockets + 1).coerceIn(0, 8))) })
                        Spacer(Modifier.height(10.dp))
                        FineTuneDrawer("Fine Details", showExact, { showExact = !showExact }) {
                            TuningSlider("Surface Settle", "${(config.waterLinger * 100).roundToInt()}%", config.waterLinger, 0.2f..1.0f) { onUpdate(config.copy(waterLinger = it)) }
                        }
                    }

                    IodineEffect.RIPPLE -> {
                        XYTouchPad(
                            xNorm = norm(config.rippleSpacing, 0.06f, 0.24f), yNorm = norm(config.rippleSharpness, 0f, 1f),
                            leftLabel = "Tight", rightLabel = "Wide", topLabel = "Crisp", bottomLabel = "Gentle",
                            readoutText = "Spacing ${(config.rippleSpacing * 100).roundToInt()}%  •  Sharpness ${(config.rippleSharpness * 100).roundToInt()}%",
                            onDragStateChange = onDragStateChange,
                            onChange = { nx, ny -> onUpdate(config.copy(rippleSpacing = lerpRange(nx, 0.06f, 0.24f), rippleSharpness = lerpRange(ny, 0f, 1f))) }
                        ) { w, h, nx, ny ->
                            val cx = w * 0.5f; val cy = h * 0.5f; val count = config.rippleRings.coerceIn(1, 6)
                            val gap = 14f + nx * 24f; val sw = (8f - ny * 5f).coerceAtLeast(2f)
                            for (i in 0 until count) {
                                val r = 18f + i * gap
                                if (r < min(w, h) * 0.48f) drawCircle(colors.primary.copy(alpha = (0.55f - i * 0.07f).coerceAtLeast(0.15f)), r, Offset(cx, cy), style = Stroke(sw))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        StepperPillRow("Ripple Rings", "${config.rippleRings}", config.rippleRings > 1, config.rippleRings < 6,
                            { onUpdate(config.copy(rippleRings = (config.rippleRings - 1).coerceIn(1, 6))) },
                            { onUpdate(config.copy(rippleRings = (config.rippleRings + 1).coerceIn(1, 6))) })
                        Spacer(Modifier.height(10.dp))
                        FineTuneDrawer("Fine Details", showExact, { showExact = !showExact }) {
                            TuningSlider("Tail Persistence", "${(config.rippleDamping * 100).roundToInt()}%", config.rippleDamping, 0f..1f) { onUpdate(config.copy(rippleDamping = it)) }
                        }
                    }

                    IodineEffect.CRYSTAL -> {
                        val facetPath = remember { Path() }
                        XYTouchPad(
                            xNorm = norm(config.crystalShardSize, 14f, 60f), yNorm = norm(config.crystalGlint, 0f, 1.2f),
                            leftLabel = "Fine", rightLabel = "Bold", topLabel = "Bright", bottomLabel = "Subtle",
                            readoutText = "Shard ${config.crystalShardSize.roundToInt()} px  •  Glint ${(config.crystalGlint * 100).roundToInt()}%",
                            onDragStateChange = onDragStateChange,
                            onChange = { nx, ny -> onUpdate(config.copy(crystalShardSize = lerpRange(nx, 14f, 60f), crystalGlint = lerpRange(ny, 0f, 1.2f))) }
                        ) { w, h, nx, ny ->
                            val cx = w * 0.5f; val cy = h * 0.5f; val r = 28f + nx * 42f
                            val ca = cos(config.crystalAngle); val sa = sin(config.crystalAngle)
                            listOf(Offset(-r * 0.7f, -r * 0.25f), Offset(r * 0.65f, -r * 0.2f), Offset(0f, r * 0.55f)).forEachIndexed { idx, off ->
                                val ox = cx + off.x * ca - off.y * sa; val oy = cy + off.x * sa + off.y * ca; val sz = r * (0.72f - idx * 0.08f)
                                facetPath.reset(); facetPath.moveTo(ox, oy - sz); facetPath.lineTo(ox + sz * 0.7f, oy); facetPath.lineTo(ox, oy + sz); facetPath.lineTo(ox - sz * 0.7f, oy); facetPath.close()
                                drawPath(facetPath, colors.primary.copy(alpha = 0.08f + ny * 0.16f))
                                drawPath(facetPath, colors.primary.copy(alpha = 0.25f + ny * 0.50f), style = Stroke(2.5f))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        FineTuneDrawer("Frost & Angle", showExact, { showExact = !showExact }) {
                            TuningSlider("Frosted Grain", "${(config.crystalFrost * 100).roundToInt()}%", config.crystalFrost, 0f..1f) { onUpdate(config.copy(crystalFrost = it)) }
                            TuningSlider("Shard Rotation", "${Math.toDegrees(config.crystalAngle.toDouble()).roundToInt()}°", config.crystalAngle, 0f..(2f * PI.toFloat())) { onUpdate(config.copy(crystalAngle = it)) }
                        }
                    }

                    IodineEffect.VORTEX -> {
                        val armPath = remember { Path() }
                        XYTouchPad(
                            xNorm = norm(config.vortexTwist, 0.4f, 3.0f), yNorm = norm(config.vortexPull, -1.0f, 1.0f),
                            leftLabel = "Gentle", rightLabel = "Twisted", topLabel = "Push Out", bottomLabel = "Pull In",
                            readoutText = "Twist ${String.format(Locale.US, "%.1f", config.vortexTwist)}x  •  Pull ${(config.vortexPull * 100).roundToInt()}%",
                            onDragStateChange = onDragStateChange,
                            onChange = { nx, ny -> onUpdate(config.copy(vortexTwist = lerpRange(nx, 0.4f, 3.0f), vortexPull = lerpRange(ny, -1.0f, 1.0f))) }
                        ) { w, h, nx, _ ->
                            val cx = w * 0.5f; val cy = h * 0.5f; val maxR = min(w, h) * 0.42f
                            val sign = if (config.vortexClockwise) 1f else -1f; val arms = config.vortexFilaments.coerceIn(2, 10)
                            val twistAmt = 0.6f + nx * 2.8f
                            for (aIdx in 0 until arms) {
                                val baseA = aIdx * (2.0 * PI / arms).toFloat()
                                armPath.reset()
                                for (s in 0..24) {
                                    val t = s / 24f; val r = 10f + t * maxR; val ang = baseA + t * twistAmt * sign
                                    if (s == 0) armPath.moveTo(cx + cos(ang) * r, cy + sin(ang) * r) else armPath.lineTo(cx + cos(ang) * r, cy + sin(ang) * r)
                                }
                                drawPath(armPath, colors.primary.copy(alpha = 0.36f), style = Stroke(3f, cap = StrokeCap.Round))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                StepperPillRow("Arms", "${config.vortexFilaments}", config.vortexFilaments > 2, config.vortexFilaments < 10,
                                    { onUpdate(config.copy(vortexFilaments = (config.vortexFilaments - 1).coerceIn(2, 10))) },
                                    { onUpdate(config.copy(vortexFilaments = (config.vortexFilaments + 1).coerceIn(2, 10))) })
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (config.vortexClockwise) colors.primaryContainer else colors.surface,
                                modifier = Modifier.clip(CircleShape).clickable { onUpdate(config.copy(vortexClockwise = !config.vortexClockwise)) }
                            ) {
                                Text(if (config.vortexClockwise) "↻ CW" else "↺ CCW", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (config.vortexClockwise) colors.onPrimaryContainer else colors.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
                            }
                        }
                    }

                    IodineEffect.SHOCKWAVE -> {
                        XYTouchPad(
                            xNorm = norm(config.shockwaveZoom, 0f, 1.3f), yNorm = norm(config.shockwaveClarity, 0f, 1f),
                            leftLabel = "Flat", rightLabel = "Air Punch", topLabel = "Sharp", bottomLabel = "Hazy",
                            readoutText = "Punch ${(config.shockwaveZoom * 100).roundToInt()}%  •  Clarity ${(config.shockwaveClarity * 100).roundToInt()}%",
                            onDragStateChange = onDragStateChange,
                            onChange = { nx, ny -> onUpdate(config.copy(shockwaveZoom = lerpRange(nx, 0f, 1.3f), shockwaveClarity = lerpRange(ny, 0f, 1f))) }
                        ) { w, h, nx, ny ->
                            val cx = w * 0.5f; val cy = h * 0.5f; val wallR = 26f + nx * (min(w, h) * 0.34f)
                            drawCircle(colors.primary.copy(alpha = 0.25f + ny * 0.45f), wallR, Offset(cx, cy), style = Stroke(3f + (1f - ny) * 8f))
                            for (i in 1..config.shockwaveRebounds.coerceIn(0, 3)) {
                                drawCircle(colors.tertiary.copy(alpha = (0.48f - i * 0.12f).coerceAtLeast(0.14f)), wallR * (1f - i * 0.22f), Offset(cx, cy), style = Stroke(2.5f))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        StepperPillRow("Echo Rings", "${config.shockwaveRebounds}", config.shockwaveRebounds > 0, config.shockwaveRebounds < 3,
                            { onUpdate(config.copy(shockwaveRebounds = (config.shockwaveRebounds - 1).coerceIn(0, 3))) },
                            { onUpdate(config.copy(shockwaveRebounds = (config.shockwaveRebounds + 1).coerceIn(0, 3))) })
                    }

                    IodineEffect.EXPLOSION -> {
                        XYTouchPad(
                            xNorm = norm(config.explosionSparks, 0f, 1f), yNorm = norm(config.explosionFlash, 0f, 1.2f),
                            leftLabel = "Clean", rightLabel = "Sparky", topLabel = "Bright", bottomLabel = "Calm",
                            readoutText = "Sparks ${(config.explosionSparks * 100).roundToInt()}%  •  Flash ${(config.explosionFlash * 100).roundToInt()}%",
                            onDragStateChange = onDragStateChange,
                            onChange = { nx, ny -> onUpdate(config.copy(explosionSparks = lerpRange(nx, 0f, 1f), explosionFlash = lerpRange(ny, 0f, 1.2f))) }
                        ) { w, h, nx, ny ->
                            val cx = w * 0.5f; val cy = h * 0.5f
                            drawCircle(colors.primary.copy(alpha = 0.12f + ny * 0.28f), 24f + ny * 60f, Offset(cx, cy))
                            val count = 4 + (nx * 16).roundToInt()
                            for (i in 0 until count) {
                                val a = i * (2.0 * PI / count).toFloat(); val r = 24f + nx * (min(w, h) * 0.34f)
                                drawCircle(colors.tertiary.copy(alpha = 0.28f + nx * 0.45f), 4f, Offset(cx + cos(a) * r, cy + sin(a) * r))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        CollisionTimingBar(config.explosionMeetPoint, onDragStateChange) { onUpdate(config.copy(explosionMeetPoint = it)) }
                        Spacer(Modifier.height(10.dp))
                        TuckedGroup("Incoming Objects") {
                            ToggleRow("Randomize Every Unlock", config.explosionRandom) { onUpdate(config.copy(explosionRandom = it)) }
                            AnimatedVisibility(!config.explosionRandom) {
                                Column {
                                    Spacer(Modifier.height(6.dp))
                                    ChipRow(ExplosionStyle.entries.map { it to it.label }, config.explosionStyle) { onUpdate(config.copy(explosionStyle = it)) }
                                    if (config.explosionStyle == ExplosionStyle.CUSTOM_EMOJI) {
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedTextField(config.explosionCustomEmojis, { onUpdate(config.copy(explosionCustomEmojis = it)) }, label = { Text("Left & Right Emojis") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        FineTuneDrawer("More Controls", showExact, { showExact = !showExact }) {
                            ChipRow(ExplosionParticleMode.entries.map { it to it.label }, config.explosionParticleMode) { onUpdate(config.copy(explosionParticleMode = it)) }
                            Spacer(Modifier.height(8.dp))
                            TuningSlider("Object Size", "${(config.explosionObjectScale * 100).roundToInt()}%", config.explosionObjectScale, 0.6f..1.6f) { onUpdate(config.copy(explosionObjectScale = it)) }
                            TuningSlider("Object Opacity", "${(config.explosionOpacity * 100).roundToInt()}%", config.explosionOpacity, 0.15f..0.95f) { onUpdate(config.copy(explosionOpacity = it)) }
                            TuningSlider("Burst Particle Count", "${config.explosionParticleCount}", config.explosionParticleCount.toFloat(), 6f..36f) { onUpdate(config.copy(explosionParticleCount = it.roundToInt())) }
                        }
                    }

                    IodineEffect.FULLSCREEN -> {
                        val modes = listOf(0 to "Radial Up", 1 to "Tidal Up", 2 to "Radial All", 3 to "Top-Down")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                modes.take(2).forEach { (id, label) -> DirectionTile(id, label, config.fullscreenMode == id, { onUpdate(config.copy(fullscreenMode = id)) }, Modifier.weight(1f)) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                modes.drop(2).forEach { (id, label) -> DirectionTile(id, label, config.fullscreenMode == id, { onUpdate(config.copy(fullscreenMode = id)) }, Modifier.weight(1f)) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        XYTouchPad(
                            xNorm = norm(config.fullscreenStretch, 0.55f, 2.2f), yNorm = norm(config.fullscreenShimmer, 0f, 1f),
                            leftLabel = "Crisp Band", rightLabel = "Wide Sweep", topLabel = "Shimmer", bottomLabel = "Clean",
                            readoutText = "Stretch ${(config.fullscreenStretch * 100).roundToInt()}%  •  Shimmer ${(config.fullscreenShimmer * 100).roundToInt()}%",
                            onDragStateChange = onDragStateChange,
                            onChange = { nx, ny -> onUpdate(config.copy(fullscreenStretch = lerpRange(nx, 0.55f, 2.2f), fullscreenShimmer = lerpRange(ny, 0f, 1f))) }
                        ) { w, h, nx, ny ->
                            val bh = 18f + nx * 46f
                            drawRoundRect(colors.primary.copy(alpha = 0.14f + ny * 0.25f), Offset(18f, h * 0.5f - bh * 0.5f), Size(w - 36f, bh), CornerRadius(bh * 0.5f, bh * 0.5f))
                        }
                    }

                    IodineEffect.EMOJI -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EmojiMotion.entries.forEach { m ->
                                EmojiMotionTile(m, config.emojiMotion == m, { onUpdate(config.copy(emojiMotion = m)) }, Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        EmojiLifecycleBar(config.emojiDisappearAt, config.emojiFadeLength, config.durationMs, onDragStateChange) { disappear, fadeLen ->
                            onUpdate(config.copy(emojiDisappearAt = disappear, emojiFadeLength = fadeLen))
                        }
                        Spacer(Modifier.height(10.dp))
                        TuckedGroup("Emojis") {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("💧✨🫧", "🎈🎉", "🌸🦋", "🌙⭐", "🔥⚡", "❄️💎").forEach { preset ->
                                    val selected = config.customEmoji == preset
                                    Surface(shape = CircleShape, color = if (selected) colors.primaryContainer else colors.surfaceColorAtElevation(3.dp), modifier = Modifier.clip(CircleShape).clickable { onUpdate(config.copy(customEmoji = preset)) }) {
                                        Text(preset, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(config.customEmoji, { onUpdate(config.copy(customEmoji = it)) }, label = { Text("Custom emoji(s)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(10.dp))
                        FineTuneDrawer("More Controls", showExact, { showExact = !showExact }) {
                            ChipRow(EmojiFadeStyle.entries.map { it to it.label }, config.emojiFadeStyle) { onUpdate(config.copy(emojiFadeStyle = it)) }
                            Spacer(Modifier.height(10.dp))
                            TuningSlider("Emoji Count", "${config.emojiCount}", config.emojiCount.toFloat(), 4f..30f) { onUpdate(config.copy(emojiCount = it.roundToInt())) }
                            TuningSlider("Emoji Size", "${(config.emojiSizeScale * 100).roundToInt()}%", config.emojiSizeScale, 0.55f..1.7f) { onUpdate(config.copy(emojiSizeScale = it)) }
                            TuningSlider("Horizontal Spread", "${(config.emojiSpread * 100).roundToInt()}%", config.emojiSpread, 0.4f..1.8f) { onUpdate(config.copy(emojiSpread = it)) }
                            TuningSlider(if (config.emojiMotion == EmojiMotion.FLOAT) "Balloon Sway & Twist" else "Gentle Drift", "${(config.emojiFloatSway * 100).roundToInt()}%", config.emojiFloatSway, 0f..2.0f) { onUpdate(config.copy(emojiFloatSway = it)) }
                            AnimatedVisibility(config.emojiMotion == EmojiMotion.FLOAT) {
                                TuningSlider("Float Height", "${(config.emojiFloatHeight * 100).roundToInt()}%", config.emojiFloatHeight, 0.4f..1.8f) { onUpdate(config.copy(emojiFloatHeight = it)) }
                            }
                            TuningSlider("Twist / Spin Speed", "${String.format(Locale.US, "%.1f", config.emojiSpinSpeed)}x", config.emojiSpinSpeed, 0f..2.5f) { onUpdate(config.copy(emojiSpinSpeed = it)) }
                            ToggleRow("Soft Glow Halo Behind Emojis", config.emojiGlowHalo) { onUpdate(config.copy(emojiGlowHalo = it)) }
                            ToggleRow("Distort Wallpaper Underneath", config.emojiBaseRipple) { onUpdate(config.copy(emojiBaseRipple = it)) }
                        }
                    }
                }
            }
        }

        Button(onPreview, shape = CircleShape, contentPadding = PaddingValues(vertical = 15.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Play Full-Screen Preview", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun MotionTabContent(
    config: IodineConfig,
    onDragStateChange: (Boolean) -> Unit,
    onUpdate: (IodineConfig) -> Unit,
    onPreview: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showOptics by remember { mutableStateOf(false) }
    val grainDots = remember { List(70) { i -> Offset(((i * 37 + 13) % 100) / 100f, ((i * 61 + 29) % 100) / 100f) } }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ExpressiveSectionCard("Motion Playground", "Drag the handles to shape the glide, then dial duration") {
            TuckedGroup("Curve") {
                ChipRow(EasingStyle.entries.map { it to it.label }, config.easingStyle) { style ->
                    if (style == EasingStyle.CUSTOM) onUpdate(config.copy(easingStyle = style))
                    else onUpdate(config.copy(easingStyle = style, bezierX1 = style.x1, bezierY1 = style.y1, bezierX2 = style.x2, bezierY2 = style.y2))
                }
                Spacer(Modifier.height(12.dp))
                BezierCurveEditor(config.bezierX1, config.bezierY1, config.bezierX2, config.bezierY2, config.durationMs, onDragStateChange) { x1, y1, x2, y2 ->
                    onUpdate(config.copy(easingStyle = EasingStyle.CUSTOM, bezierX1 = x1, bezierY1 = y1, bezierX2 = x2, bezierY2 = y2))
                }
                Spacer(Modifier.height(10.dp))
                TuningSlider("Duration", "${config.durationMs} ms", config.durationMs.toFloat(), 450f..1800f) { onUpdate(config.copy(durationMs = it.roundToLong())) }
            }
        }

        ExpressiveSectionCard("Grain & Glow Pad", "Drag right for richer film grain, up for brighter glass glow") {
            val activeGlowColor = when {
                config.glowPreset == GlowPreset.NONE -> colors.outline
                config.glowPreset.fixedColor != null -> Color(config.glowPreset.fixedColor)
                else -> colors.primary
            }
            XYTouchPad(
                xNorm = norm(config.grainIntensity, 0f, 1f),
                yNorm = if (config.glowPreset == GlowPreset.NONE) 0f else norm(config.glowIntensity, 0f, 1f),
                leftLabel = "Clean", rightLabel = "Film Grain", topLabel = "Bright Glow", bottomLabel = "Subtle",
                readoutText = "Grain ${(config.grainIntensity * 100).roundToInt()}%  •  Glow ${if (config.glowPreset == GlowPreset.NONE) "Off" else "${(config.glowIntensity * 100).roundToInt()}%"}",
                onDragStateChange = onDragStateChange,
                onChange = { nx, ny ->
                    val nextPreset = if (config.glowPreset == GlowPreset.NONE && ny > 0.08f) GlowPreset.MATERIAL_YOU else config.glowPreset
                    onUpdate(config.copy(grainIntensity = lerpRange(nx, 0f, 1f), glowIntensity = lerpRange(ny, 0f, 1f), glowPreset = nextPreset))
                }
            ) { w, h, nx, ny ->
                val puck = Offset(24f + nx * (w - 48f), (h - 24f) - ny * (h - 48f))
                if (ny > 0.02f) drawCircle(activeGlowColor.copy(alpha = ny * 0.28f), 30f + ny * 96f, puck)
                if (nx > 0.02f) {
                    val alpha = (nx * 0.55f).coerceIn(0f, 0.55f)
                    val dotR = 1.6f + config.grainScale * 1.1f
                    grainDots.forEach { d -> drawCircle(colors.onSurface.copy(alpha = alpha), dotR, Offset(d.x * w, d.y * h)) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                GlowPreset.entries.forEach { preset ->
                    val selected = config.glowPreset == preset
                    val swatch = when {
                        preset == GlowPreset.NONE -> colors.surfaceVariant
                        preset.fixedColor != null -> Color(preset.fixedColor)
                        else -> colors.primary
                    }
                    Surface(shape = CircleShape, color = if (selected) colors.primaryContainer else colors.surface, modifier = Modifier.clip(CircleShape).clickable { onUpdate(config.copy(glowPreset = preset)) }) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(swatch).border(if (selected) 2.5.dp else 1.dp, if (selected) colors.onPrimaryContainer else colors.outline.copy(alpha = 0.35f), CircleShape))
                            if (selected) {
                                Spacer(Modifier.width(7.dp))
                                Text(preset.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            ToggleRow("Animated Film Grain Shimmer", config.grainShimmer) { onUpdate(config.copy(grainShimmer = it)) }
            Spacer(Modifier.height(6.dp))
            FineTuneDrawer("Optics & Size", showOptics, { showOptics = !showOptics }) {
                TuningSlider("Grain Softness (Size)", "${String.format(Locale.US, "%.2f", config.grainScale)}x", config.grainScale, 0.7f..3.0f) { onUpdate(config.copy(grainScale = it)) }
                TuningSlider("Master Opacity", "${(config.masterOpacity * 100).roundToInt()}%", config.masterOpacity, 0.25f..1.0f) { onUpdate(config.copy(masterOpacity = it)) }
                TuningSlider("Refraction Strength", "${(config.strength * 100).roundToInt()}%", config.strength, 0.3f..2.2f) { onUpdate(config.copy(strength = it)) }
                TuningSlider("Spread Size", "${(config.radiusScale * 100).roundToInt()}%", config.radiusScale, 0.55f..1.8f) { onUpdate(config.copy(radiusScale = it)) }
                TuningSlider("Wave Thickness", "${(config.waveThickness * 100).roundToInt()}%", config.waveThickness, 0.5f..1.8f) { onUpdate(config.copy(waveThickness = it)) }
                TuningSlider("Subtle Edge Fringing", "${(config.chromaticSplit * 100).roundToInt()}%", config.chromaticSplit, 0f..0.75f) { onUpdate(config.copy(chromaticSplit = it)) }
            }
        }

        Button(onPreview, shape = CircleShape, contentPadding = PaddingValues(vertical = 15.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Play Full-Screen Preview", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SystemTabContent(
    config: IodineConfig,
    heroImageBitmap: ImageBitmap?,
    serviceEnabled: Boolean,
    serviceDiag: String,
    hasCustomWallpaper: Boolean,
    isSavingWallpaper: Boolean,
    showSensorMarker: Boolean,
    onDragStateChange: (Boolean) -> Unit,
    onToggleMarker: (Boolean) -> Unit,
    onPickWallpaper: () -> Unit,
    onPreview: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onTestOverlay: () -> Unit,
    onTestLockscreen: () -> Unit,
    onUpdate: (IodineConfig) -> Unit,
    onReset: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ExpressiveSectionCard("Unlock Engine", if (serviceEnabled) "Active • $serviceDiag" else "Enable Iodine in Accessibility Settings") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onOpenAccessibility, shape = CircleShape, modifier = Modifier.weight(1f)) { Text(if (serviceEnabled) "Accessibility" else "Enable Service", fontSize = 13.sp) }
                if (serviceEnabled) FilledTonalButton(onTestOverlay, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Test Overlay", fontSize = 13.sp) }
            }
            if (serviceEnabled) {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onTestLockscreen, shape = CircleShape, modifier = Modifier.fillMaxWidth()) { Text("Test on Lockscreen (3.5s Delay)", fontSize = 13.sp) }
            }
        }

        ExpressiveSectionCard("Wallpaper Source", if (hasCustomWallpaper) "Cached in GPU memory for instant 0ms response" else "Pick your Pixel wallpaper so refractions blend naturally") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onPickWallpaper, enabled = !isSavingWallpaper, shape = CircleShape, modifier = Modifier.weight(1f)) {
                    Text(if (isSavingWallpaper) "Caching..." else if (hasCustomWallpaper) "Change Wallpaper" else "Pick Wallpaper")
                }
                Button(onPreview, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Preview") }
            }
        }

        ExpressiveSectionCard("Sensor Position", "Magnetically snaps to dead center and Pixel sensor heights") {
            SensorPlacementPad(config.originX, config.originY, heroImageBitmap, onDragStateChange) { ox, oy -> onUpdate(config.copy(originX = ox, originY = oy)) }
            Spacer(Modifier.height(8.dp))
            ToggleRow("Show Target on Full Screen", showSensorMarker, onToggleMarker)
        }

        ExpressiveSectionCard("Safety Guards") {
            TuckedGroup("Smart Protection") {
                ToggleRow("Instant 0ms Lockscreen Touch", config.instantTouchEnabled) { onUpdate(config.copy(instantTouchEnabled = it)) }
                ToggleRow("Pause in PIN, Quick Settings & Apps", config.autoPauseProtected) { onUpdate(config.copy(autoPauseProtected = it)) }
                ToggleRow("Swipe & Scroll Kill Switch", config.swipeKillSwitch) { onUpdate(config.copy(swipeKillSwitch = it)) }
            }
        }

        OutlinedButton(onReset, shape = CircleShape, modifier = Modifier.fillMaxWidth()) { Text("Reset Settings to Defaults") }

        Box(Modifier.fillMaxWidth().padding(top = 2.dp), contentAlignment = Alignment.Center) {
            Surface(shape = CircleShape, color = colors.surfaceColorAtElevation(2.dp)) {
                Text("Iodine  •  v1.0.2", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun XYTouchPad(
    xNorm: Float, yNorm: Float,
    leftLabel: String, rightLabel: String, topLabel: String, bottomLabel: String,
    readoutText: String,
    onDragStateChange: (Boolean) -> Unit,
    onChange: (Float, Float) -> Unit,
    decoration: DrawScope.(w: Float, h: Float, nx: Float, ny: Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val latestOnChange by rememberUpdatedState(onChange)
    val latestOnDrag by rememberUpdatedState(onDragStateChange)
    val sx by animateFloatAsState(xNorm.coerceIn(0f, 1f), spring(stiffness = Spring.StiffnessMediumLow), label = "xyX")
    val sy by animateFloatAsState(yNorm.coerceIn(0f, 1f), spring(stiffness = Spring.StiffnessMediumLow), label = "xyY")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, modifier = Modifier.fillMaxWidth().height(194.dp)) {
            Box(Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            latestOnDrag(true)
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val pad = 22f
                            fun emit(pos: Offset) {
                                val nx = ((pos.x - pad) / (w - pad * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val ny = (1f - (pos.y - pad) / (h - pad * 2f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                latestOnChange(nx, ny)
                            }
                            emit(down.position)
                            try { drag(down.id) { c -> c.consume(); emit(c.position) } } finally { latestOnDrag(false) }
                        }
                    }
                ) {
                    val w = size.width; val h = size.height; val pad = 22f
                    drawLine(colors.outlineVariant.copy(alpha = 0.35f), Offset(w * 0.5f, pad), Offset(w * 0.5f, h - pad), 2f)
                    drawLine(colors.outlineVariant.copy(alpha = 0.35f), Offset(pad, h * 0.5f), Offset(w - pad, h * 0.5f), 2f)
                    decoration(w, h, sx, sy)
                    val px = pad + sx * (w - pad * 2f); val py = (h - pad) - sy * (h - pad * 2f)
                    drawLine(colors.primary.copy(alpha = 0.22f), Offset(px, pad), Offset(px, h - pad), 2f)
                    drawLine(colors.primary.copy(alpha = 0.22f), Offset(pad, py), Offset(w - pad, py), 2f)
                    drawCircle(colors.primary.copy(alpha = 0.22f), 30f, Offset(px, py))
                    drawCircle(colors.primary, 16f, Offset(px, py))
                    drawCircle(colors.onPrimary, 6f, Offset(px, py))
                }
                Text(topLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant.copy(alpha = 0.72f), modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
                Text(bottomLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant.copy(alpha = 0.72f), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
                Text(leftLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant.copy(alpha = 0.72f), modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp))
                Text(rightLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant.copy(alpha = 0.72f), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp))
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(shape = CircleShape, color = colors.primaryContainer.copy(alpha = 0.50f)) {
                Text(readoutText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.onPrimaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
            }
        }
    }
}

@Composable
private fun EmojiLifecycleBar(
    disappearAt: Float, fadeLength: Float, durationMs: Long,
    onDragStateChange: (Boolean) -> Unit, onChange: (Float, Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val latestDisappear by rememberUpdatedState(disappearAt)
    val latestFadeLen by rememberUpdatedState(fadeLength)
    val latestOnChange by rememberUpdatedState(onChange)
    val latestOnDrag by rememberUpdatedState(onDragStateChange)
    val floatPath = remember { Path() }
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }

    TuckedGroup("When Emojis Fade Out", "Drag handles — float speed stays calm no matter where they vanish") {
        Surface(shape = RoundedCornerShape(18.dp), color = colors.surfaceColorAtElevation(3.dp), modifier = Modifier.fillMaxWidth().height(106.dp)) {
            Canvas(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp).pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        latestOnDrag(true)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val endPos = latestDisappear * w
                        val startPos = (latestDisappear - latestFadeLen).coerceAtLeast(0.05f) * w
                        val dragFadeStart = abs(down.position.x - startPos) < abs(down.position.x - endPos) - 18f
                        try {
                            drag(down.id) { c ->
                                c.consume()
                                val nx = (c.position.x / w).coerceIn(0.05f, 0.98f)
                                if (dragFadeStart) {
                                    latestOnChange(latestDisappear, (latestDisappear - nx).coerceIn(0.05f, 0.45f))
                                } else {
                                    val newEnd = nx.coerceIn(0.18f, 0.98f)
                                    val clamped = latestFadeLen.coerceIn(0.05f, min(0.45f, (newEnd - 0.08f).coerceAtLeast(0.05f)))
                                    latestOnChange(newEnd, clamped)
                                }
                            }
                        } finally { latestOnDrag(false) }
                    }
                }
            ) {
                val w = size.width; val h = size.height; val baseY = h * 0.66f
                val endX = disappearAt.coerceIn(0.18f, 0.98f) * w
                val startFadeX = (disappearAt - fadeLength).coerceIn(0.05f, disappearAt - 0.05f) * w

                drawRoundRect(colors.surfaceVariant.copy(alpha = 0.65f), Offset(0f, baseY - 10f), Size(w, 20f), CornerRadius(10f, 10f))
                drawRoundRect(colors.primary.copy(alpha = 0.85f), Offset(0f, baseY - 10f), Size(startFadeX.coerceAtLeast(8f), 20f), CornerRadius(10f, 10f))
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(colors.primary.copy(alpha = 0.85f), Color.Transparent), startFadeX, endX.coerceAtLeast(startFadeX + 4f)),
                    topLeft = Offset(startFadeX, baseY - 10f),
                    size = Size((endX - startFadeX).coerceAtLeast(4f), 20f),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                floatPath.reset()
                floatPath.moveTo(0f, h * 0.36f)
                floatPath.cubicTo(w * 0.30f, h * 0.06f, w * 0.65f, h * 0.28f, w, h * 0.08f)
                drawPath(floatPath, colors.onSurfaceVariant.copy(alpha = 0.25f), style = Stroke(3f, cap = StrokeCap.Round, pathEffect = dash))
                listOf(0.18f, 0.38f, 0.56f, 0.74f, 0.88f).forEach { t ->
                    val bx = t * w
                    if (bx <= endX + 4f) {
                        val vis = if (bx <= startFadeX) 1f else (1f - (bx - startFadeX) / (endX - startFadeX).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val by = h * (0.34f - t * 0.22f) + sin(t * 9f) * 6f
                        drawCircle(colors.primary.copy(alpha = 0.25f + vis * 0.60f), 4f + vis * 4.5f, Offset(bx, by))
                    }
                }

                drawCircle(colors.secondary, 12f, Offset(startFadeX, baseY))
                drawCircle(colors.surface, 4.5f, Offset(startFadeX, baseY))
                drawCircle(colors.primary.copy(alpha = 0.26f), 22f, Offset(endX, baseY))
                drawCircle(colors.primary, 14f, Offset(endX, baseY))
                drawCircle(colors.onPrimary, 5f, Offset(endX, baseY))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Fade starts ${((disappearAt - fadeLength).coerceAtLeast(0f) * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Surface(shape = CircleShape, color = colors.primaryContainer.copy(alpha = 0.55f)) {
                Text("Gone by ${(disappearAt * 100).roundToInt()}% (${(durationMs * disappearAt).roundToInt()} ms)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun CollisionTimingBar(meetPoint: Float, onDragStateChange: (Boolean) -> Unit, onChange: (Float) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val latestOnChange by rememberUpdatedState(onChange)
    val latestOnDrag by rememberUpdatedState(onDragStateChange)

    TuckedGroup("Impact Timing", "Drag where the two objects collide") {
        Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceColorAtElevation(3.dp), modifier = Modifier.fillMaxWidth().height(60.dp)) {
            Canvas(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp).pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        latestOnDrag(true)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        fun emit(x: Float) = latestOnChange((x / w).coerceIn(0.22f, 0.54f))
                        emit(down.position.x)
                        try { drag(down.id) { c -> c.consume(); emit(c.position.x) } } finally { latestOnDrag(false) }
                    }
                }
            ) {
                val w = size.width; val cy = size.height * 0.5f; val mx = meetPoint.coerceIn(0.22f, 0.54f) * w
                drawRoundRect(colors.secondary.copy(alpha = 0.45f), Offset(0f, cy - 6f), Size(mx, 12f), CornerRadius(6f, 6f))
                drawRoundRect(colors.primary.copy(alpha = 0.35f), Offset(mx, cy - 6f), Size((w - mx).coerceAtLeast(4f), 12f), CornerRadius(6f, 6f))
                drawCircle(colors.primary.copy(alpha = 0.24f), 22f, Offset(mx, cy))
                drawCircle(colors.primary, 12f, Offset(mx, cy))
                drawCircle(colors.onPrimary, 4.5f, Offset(mx, cy))
            }
        }
    }
}

@Composable
private fun SensorPlacementPad(originX: Float, originY: Float, wallpaper: ImageBitmap?, onDragStateChange: (Boolean) -> Unit, onChange: (Float, Float) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val latestOnChange by rememberUpdatedState(onChange)
    val latestOnDrag by rememberUpdatedState(onDragStateChange)
    var lockCenterX by remember { mutableStateOf(abs(originX - 0.50f) < 0.008f) }
    val latestLockX by rememberUpdatedState(lockCenterX)
    var lastSnapTag by remember { mutableStateOf("") }
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }
    val pulseTransition = rememberInfiniteTransition(label = "fpPulse")
    val pulse by pulseTransition.animateFloat(0f, 1f, infiniteRepeatable(tween(1550, easing = LinearEasing), RepeatMode.Restart), label = "fpRing")
    val yDetents = remember { listOf(0.780f to "6 / 7 / 8", 0.815f to "9 / Pro", 0.845f to "Pro XL") }
    val isCentered = abs(originX - 0.50f) < 0.004f
    val activeDetent = yDetents.firstOrNull { abs(originY - it.first) < 0.006f }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .width(172.dp)
                .aspectRatio(0.46f)
                .clip(RoundedCornerShape(30.dp))
                .background(colors.surface)
                .border(3.dp, if (isCentered) colors.primary.copy(alpha = 0.60f) else colors.outlineVariant, RoundedCornerShape(30.dp))
        ) {
            if (wallpaper != null) Image(wallpaper, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.42f })
            Canvas(
                modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        latestOnDrag(true)
                        val w = size.width.toFloat().coerceAtLeast(1f); val h = size.height.toFloat().coerceAtLeast(1f)
                        fun emit(pos: Offset) {
                            val rawX = (pos.x / w).coerceIn(0.30f, 0.70f)
                            val rawY = (pos.y / h).coerceIn(0.68f, 0.92f)
                            val snappedX = when {
                                latestLockX -> 0.50f
                                abs(rawX - 0.50f) < 0.048f -> 0.50f
                                else -> rawX
                            }
                            val matchedDetent = yDetents.firstOrNull { abs(rawY - it.first) < 0.013f }
                            val snappedY = matchedDetent?.first ?: rawY
                            val snapTag = "${if (snappedX == 0.50f) "C" else "F"}_${matchedDetent?.second ?: "N"}"
                            if (snapTag != lastSnapTag) {
                                if ((snappedX == 0.50f && !latestLockX) || matchedDetent != null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                lastSnapTag = snapTag
                            }
                            latestOnChange(snappedX, snappedY)
                        }
                        emit(down.position)
                        try { drag(down.id) { c -> c.consume(); emit(c.position) } } finally { latestOnDrag(false); lastSnapTag = "" }
                    }
                }
            ) {
                val w = size.width; val h = size.height
                val p = Offset(originX.coerceIn(0.30f, 0.70f) * w, originY.coerceIn(0.68f, 0.92f) * h)
                drawLine(
                    color = if (isCentered) colors.primary.copy(alpha = 0.78f) else colors.outline.copy(alpha = 0.25f),
                    start = Offset(w * 0.5f, h * 0.60f),
                    end = Offset(w * 0.5f, h * 0.95f),
                    strokeWidth = if (isCentered) 3.5f else 2f,
                    pathEffect = if (isCentered) null else dash
                )
                yDetents.forEach { (dy, _) ->
                    val hit = abs(originY - dy) < 0.006f
                    val yPx = dy * h
                    drawLine(
                        color = if (hit) colors.tertiary.copy(alpha = 0.85f) else colors.outlineVariant.copy(alpha = 0.35f),
                        start = Offset(w * 0.22f, yPx),
                        end = Offset(w * 0.78f, yPx),
                        strokeWidth = if (hit) 3f else 1.5f,
                        pathEffect = if (hit) null else dash
                    )
                }
                drawRoundRect(colors.primary.copy(alpha = 0.14f), Offset(w * 0.22f, h * 0.64f), Size(w * 0.56f, h * 0.31f), CornerRadius(18f, 18f), style = Stroke(2f, pathEffect = dash))
                drawCircle(colors.onSurface.copy(alpha = 0.32f), 7f, Offset(w * 0.5f, 22f))
                drawCircle(colors.primary.copy(alpha = (1f - pulse) * 0.36f), 18f + pulse * 34f, p, style = Stroke(3f))
                drawCircle(colors.primary.copy(alpha = 0.24f), 32f, p)
                drawCircle(colors.primary, 21f, p, style = Stroke(4f))
                drawCircle(colors.primary.copy(alpha = 0.65f), 11f, p, style = Stroke(2.5f))
                drawCircle(colors.onPrimary, 4f, p)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = colors.surface) {
                val xText = if (isCentered) "Center" else "X ${(originX * 100).roundToInt()}%"
                val yText = String.format(Locale.US, "%.1f%%", originY * 100f)
                val suffix = activeDetent?.let { " • ${it.second}" } ?: ""
                Text("$xText  •  Y $yText$suffix", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
            Surface(
                shape = CircleShape,
                color = if (lockCenterX) colors.primaryContainer else colors.surface,
                modifier = Modifier.clip(CircleShape).clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val nextLock = !lockCenterX
                    lockCenterX = nextLock
                    if (nextLock) onChange(0.50f, originY)
                }
            ) {
                Text(if (lockCenterX) "X Locked" else "Free X", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (lockCenterX) colors.onPrimaryContainer else colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            yDetents.forEach { (dy, label) ->
                val hit = isCentered && abs(originY - dy) < 0.005f
                Surface(
                    shape = CircleShape,
                    color = if (hit) colors.primary else colors.surface,
                    modifier = Modifier.weight(1f).clip(CircleShape).clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        lockCenterX = true
                        onChange(0.50f, dy)
                    }
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, color = if (hit) colors.onPrimary else colors.onSurface, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onChange(if (lockCenterX) 0.50f else originX, (originY - 0.005f).coerceIn(0.68f, 0.92f))
                }
            ) { Box(contentAlignment = Alignment.Center) { Text("▲", fontSize = 10.sp, color = colors.onSecondaryContainer) } }
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onChange(if (lockCenterX) 0.50f else originX, (originY + 0.005f).coerceIn(0.68f, 0.92f))
                }
            ) { Box(contentAlignment = Alignment.Center) { Text("▼", fontSize = 10.sp, color = colors.onSecondaryContainer) } }
        }
    }
}

@Composable
private fun SparkleGlyph(color: Color, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    Canvas(modifier) {
        val cx = size.width * 0.5f; val cy = size.height * 0.5f; val r = min(size.width, size.height) * 0.5f; val ri = r * 0.28f
        path.reset()
        path.moveTo(cx, cy - r); path.lineTo(cx + ri, cy - ri); path.lineTo(cx + r, cy); path.lineTo(cx + ri, cy + ri)
        path.lineTo(cx, cy + r); path.lineTo(cx - ri, cy + ri); path.lineTo(cx - r, cy); path.lineTo(cx - ri, cy - ri); path.close()
        drawPath(path, color)
    }
}

@Composable
private fun EmojiMotionTile(motion: EmojiMotion, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val bg by animateColorAsState(if (selected) colors.primaryContainer else colors.surface, spring(Spring.DampingRatioMediumBouncy), label = "motionTileBg")
    val doodle = remember { Path() }
    val phase = if (selected) {
        val inf = rememberInfiniteTransition(label = "tileLoop")
        inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart), label = "tileP").value
    } else 0.72f
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bg,
        modifier = modifier.clip(RoundedCornerShape(22.dp)).clickable {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(54.dp, 36.dp)) {
                val c = if (selected) colors.onPrimaryContainer else colors.primary; val w = size.width; val h = size.height
                when (motion) {
                    EmojiMotion.FLOAT -> {
                        val b1 = sin(phase * (2.0 * PI).toFloat()) * 4f
                        val b2 = cos(phase * (2.0 * PI).toFloat()) * 3.5f
                        doodle.reset(); doodle.moveTo(w * 0.30f, h * 0.92f); doodle.cubicTo(w * 0.14f, h * 0.56f, w * 0.54f, h * 0.44f, w * 0.35f, h * 0.22f + b1)
                        drawPath(doodle, c.copy(alpha = 0.55f), style = Stroke(2.8f, cap = StrokeCap.Round)); drawCircle(c, 5.5f, Offset(w * 0.35f, h * 0.20f + b1))
                        doodle.reset(); doodle.moveTo(w * 0.70f, h * 0.92f); doodle.cubicTo(w * 0.86f, h * 0.60f, w * 0.52f, h * 0.48f, w * 0.69f, h * 0.28f + b2)
                        drawPath(doodle, c.copy(alpha = 0.55f), style = Stroke(2.8f, cap = StrokeCap.Round)); drawCircle(c, 4.6f, Offset(w * 0.69f, h * 0.26f + b2))
                    }
                    EmojiMotion.CLASSIC_RIPPLE -> {
                        val center = Offset(w * 0.5f, h * 0.5f)
                        val rWave = 4f + phase * 14f
                        drawCircle(c.copy(alpha = (1f - phase * 0.65f).coerceIn(0.15f, 0.7f)), rWave, center, style = Stroke(2.5f))
                        for (i in 0 until 6) {
                            val a = i * (PI / 3.0).toFloat()
                            val dist = 6f + phase * 13f
                            drawCircle(c.copy(alpha = (1f - phase * 0.35f).coerceIn(0.3f, 1f)), 3.2f, Offset(center.x + cos(a) * dist, center.y + sin(a) * dist * 0.72f))
                        }
                    }
                    EmojiMotion.TWIRL -> {
                        val cx = w * 0.5f; val cy = h * 0.5f; doodle.reset()
                        for (s in 0..22) {
                            val t = s / 22f; val a = t * 5.2f; val r = t * 17f
                            if (s == 0) doodle.moveTo(cx + cos(a) * r, cy + sin(a) * r * 0.74f) else doodle.lineTo(cx + cos(a) * r, cy + sin(a) * r * 0.74f)
                        }
                        drawPath(doodle, c.copy(alpha = 0.45f), style = Stroke(2.5f, cap = StrokeCap.Round))
                        for (i in 0 until 3) {
                            val t = (phase + i * 0.33f) % 1f
                            val ang = i * (2.0 * PI / 3.0).toFloat() + t * 3.4f
                            val rad = t * 17f
                            drawCircle(c.copy(alpha = (1f - t * 0.55f).coerceIn(0.25f, 1f)), 2.2f + t * 2.2f, Offset(cx + cos(ang) * rad, cy + sin(ang) * rad * 0.74f))
                        }
                        drawCircle(c, 2.5f, Offset(cx, cy))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(motion.label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, color = if (selected) colors.onPrimaryContainer else colors.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun DirectionTile(mode: Int, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) colors.primaryContainer else colors.surface, spring(Spring.DampingRatioMediumBouncy), label = "dirBg")
    Surface(shape = RoundedCornerShape(22.dp), color = bg, modifier = modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick)) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(34.dp)) {
                val c = if (selected) colors.onPrimaryContainer else colors.primary; val w = size.width; val h = size.height
                when (mode) {
                    0 -> { drawLine(c, Offset(w * 0.5f, h * 0.85f), Offset(w * 0.5f, h * 0.18f), 4f, StrokeCap.Round); drawLine(c, Offset(w * 0.25f, h * 0.42f), Offset(w * 0.5f, h * 0.18f), 4f, StrokeCap.Round); drawLine(c, Offset(w * 0.75f, h * 0.42f), Offset(w * 0.5f, h * 0.18f), 4f, StrokeCap.Round) }
                    1 -> { drawLine(c, Offset(w * 0.15f, h * 0.65f), Offset(w * 0.85f, h * 0.65f), 4f, StrokeCap.Round); drawLine(c, Offset(w * 0.15f, h * 0.35f), Offset(w * 0.85f, h * 0.35f), 4f, StrokeCap.Round) }
                    2 -> { drawCircle(c, w * 0.36f, Offset(w * 0.5f, h * 0.5f), style = Stroke(3.5f)); drawCircle(c, w * 0.14f, Offset(w * 0.5f, h * 0.5f)) }
                    else -> { drawLine(c, Offset(w * 0.5f, h * 0.15f), Offset(w * 0.5f, h * 0.82f), 4f, StrokeCap.Round); drawLine(c, Offset(w * 0.25f, h * 0.58f), Offset(w * 0.5f, h * 0.82f), 4f, StrokeCap.Round); drawLine(c, Offset(w * 0.75f, h * 0.58f), Offset(w * 0.5f, h * 0.82f), 4f, StrokeCap.Round) }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) colors.onPrimaryContainer else colors.onSurface)
        }
    }
}

@Composable
private fun StepperPillRow(label: String, valueText: String, canDec: Boolean, canInc: Boolean, onDec: () -> Unit, onInc: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Surface(shape = CircleShape, color = colors.surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = CircleShape, color = if (canDec) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(34.dp).clip(CircleShape).clickable(enabled = canDec) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onDec() }) {
                    Box(contentAlignment = Alignment.Center) { Text("−", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.onPrimaryContainer) }
                }
                Text(valueText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Surface(shape = CircleShape, color = if (canInc) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(34.dp).clip(CircleShape).clickable(enabled = canInc) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onInc() }) {
                    Box(contentAlignment = Alignment.Center) { Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.onPrimaryContainer) }
                }
            }
        }
    }
}

@Composable
private fun BezierCurveEditor(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long, onDragStateChange: (Boolean) -> Unit, onChange: (Float, Float, Float, Float) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val latestX1 by rememberUpdatedState(x1); val latestY1 by rememberUpdatedState(y1)
    val latestX2 by rememberUpdatedState(x2); val latestY2 by rememberUpdatedState(y2)
    val latestOnDrag by rememberUpdatedState(onDragStateChange); val latestOnChange by rememberUpdatedState(onChange)
    val ax1 by animateFloatAsState(x1, spring(stiffness = Spring.StiffnessMedium), label = "bx1")
    val ay1 by animateFloatAsState(y1, spring(stiffness = Spring.StiffnessMedium), label = "by1")
    val ax2 by animateFloatAsState(x2, spring(stiffness = Spring.StiffnessMedium), label = "bx2")
    val ay2 by animateFloatAsState(y2, spring(stiffness = Spring.StiffnessMedium), label = "by2")
    val dotProgress = remember { Animatable(0f) }
    val curvePath = remember { Path() }

    LaunchedEffect(durationMs) {
        while (isActive) {
            dotProgress.snapTo(0f)
            dotProgress.animateTo(1f, tween(durationMs.toInt().coerceIn(450, 1800), easing = LinearEasing))
            delay(480L)
        }
    }

    Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceColorAtElevation(3.dp), modifier = Modifier.fillMaxWidth().height(206.dp)) {
        Canvas(
            modifier = Modifier.fillMaxSize().padding(22.dp).pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    latestOnDrag(true)
                    var cX1 = latestX1; var cY1 = latestY1; var cX2 = latestX2; var cY2 = latestY2
                    val w = size.width.toFloat().coerceAtLeast(1f); val h = size.height.toFloat().coerceAtLeast(1f)
                    val active = if (hypot(down.position.x - cX1 * w, down.position.y - (1f - cY1) * h) <= hypot(down.position.x - cX2 * w, down.position.y - (1f - cY2) * h)) 1 else 2
                    try {
                        drag(down.id) { c ->
                            c.consume()
                            val nx = (c.position.x / w).coerceIn(0.02f, 0.98f); val ny = (1f - c.position.y / h).coerceIn(-0.20f, 1.20f)
                            if (active == 1) { cX1 = nx; cY1 = ny } else { cX2 = nx; cY2 = ny }
                            latestOnChange(cX1, cY1, cX2, cY2)
                        }
                    } finally { latestOnDrag(false) }
                }
            }
        ) {
            val w = size.width; val h = size.height
            for (i in 1..3) {
                drawLine(colors.outlineVariant.copy(alpha = 0.35f), Offset(w * (i / 4f), 0f), Offset(w * (i / 4f), h), 1.5f)
                drawLine(colors.outlineVariant.copy(alpha = 0.35f), Offset(0f, h * (i / 4f)), Offset(w, h * (i / 4f)), 1.5f)
            }
            drawLine(colors.outline.copy(alpha = 0.30f), Offset(0f, h), Offset(w, 0f), 2f)
            val p0 = Offset(0f, h); val p1 = Offset(ax1 * w, (1f - ay1) * h); val p2 = Offset(ax2 * w, (1f - ay2) * h); val p3 = Offset(w, 0f)
            drawLine(colors.secondary.copy(alpha = 0.7f), p0, p1, 3f)
            drawLine(colors.tertiary.copy(alpha = 0.7f), p3, p2, 3f)
            curvePath.reset(); curvePath.moveTo(p0.x, p0.y); curvePath.cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
            drawPath(curvePath, colors.primary, style = Stroke(7f, cap = StrokeCap.Round))
            val t = dotProgress.value; val u = 1f - t
            drawCircle(colors.onSurface, 8f, Offset(u * u * u * p0.x + 3 * u * u * t * p1.x + 3 * u * t * t * p2.x + t * t * t * p3.x, u * u * u * p0.y + 3 * u * u * t * p1.y + 3 * u * t * t * p2.y + t * t * t * p3.y))
            drawCircle(colors.secondary, 17f, p1); drawCircle(colors.surface, 7f, p1)
            drawCircle(colors.tertiary, 17f, p2); drawCircle(colors.surface, 7f, p2)
        }
    }
}

@Composable
private fun <T> ChipRow(items: List<Pair<T, String>>, selectedKey: T, onSelect: (T) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (key, label) ->
            val selected = key == selectedKey
            val bg by animateColorAsState(if (selected) colors.primary else colors.surfaceColorAtElevation(3.dp), spring(Spring.DampingRatioMediumBouncy), label = "chipBg")
            Surface(shape = CircleShape, color = bg, modifier = Modifier.clip(CircleShape).clickable { onSelect(key) }) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = if (selected) colors.onPrimary else colors.onSurface, modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp))
            }
        }
    }
}

@Composable
private fun TuckedGroup(label: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(22.dp), color = colors.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurface)
            if (subtitle != null) { Spacer(Modifier.height(2.dp)); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun FineTuneDrawer(label: String = "More Controls", expanded: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(22.dp), color = colors.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Surface(shape = CircleShape, color = colors.primaryContainer.copy(alpha = 0.65f)) {
                    Text(if (expanded) "Hide" else "Show", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                }
            }
            AnimatedVisibility(expanded, enter = expandVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp), content = content)
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ExpressiveSectionCard(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceColorAtElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.primary)
            if (subtitle != null) { Spacer(Modifier.height(2.dp)); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun TuningSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
            Surface(shape = CircleShape, color = colors.primaryContainer.copy(alpha = 0.55f)) {
                Text(valueText, style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
            }
        }
        Slider(value.coerceIn(range.start, range.endInclusive), onValueChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary, inactiveTrackColor = colors.surfaceVariant))
    }
}