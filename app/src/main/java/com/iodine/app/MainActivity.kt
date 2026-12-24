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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
            val context = LocalContext.current
            val darkTheme = isSystemInDarkTheme()
            val colorScheme = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }

            MaterialTheme(colorScheme = colorScheme) {
                IodineControlCenter()
            }
        }
    }
}

private enum class ControlTab(val label: String) {
    STYLES("Styles"),
    MOTION("Motion"),
    SYSTEM("System")
}

private enum class ExpressiveForm {
    COOKIE_7,
    CIRCLE,
    SQUIRCLE,
    HEXAGON,
    FLOWER_4
}

private data class ExpressiveHarmonicShape(
    val wCookie: Float,
    val wCircle: Float,
    val wSquircle: Float,
    val wHex: Float,
    val wFlower: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val baseR = min(size.width, size.height) * 0.44f
        val steps = 72
        val sumW = (wCookie + wCircle + wSquircle + wHex + wFlower).coerceAtLeast(0.001f)

        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2.0 * PI).toFloat() - (PI / 2.0).toFloat()
            val rCookie = 0.96f + 0.088f * cos(7f * theta)
            val rCircle = 1.0f
            val rSquircle = 0.94f + 0.072f * cos(4f * theta) + 0.011f * cos(8f * theta)
            val rHex = 0.96f + 0.058f * cos(6f * theta) + 0.011f * cos(12f * theta)
            val rFlower = 0.94f + 0.125f * cos(4f * theta)

            val r = baseR * (
                    wCookie * rCookie +
                            wCircle * rCircle +
                            wSquircle * rSquircle +
                            wHex * rHex +
                            wFlower * rFlower
                    ) / sumW

            val x = cx + r * cos(theta)
            val y = cy + r * sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

private fun isIodineServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context, IodineAccessibilityService::class.java)
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    while (splitter.hasNext()) {
        val component = ComponentName.unflattenFromString(splitter.next())
        if (component == expected) return true
    }
    return false
}

@Composable
fun IodineControlCenter() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val accentArgb = colors.primary.toArgb()

    var config by remember { mutableStateOf(IodinePrefs.load(context)) }
    var activeTab by remember { mutableStateOf(ControlTab.STYLES) }
    var gpuBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var hasCustomWallpaper by remember { mutableStateOf(WallpaperStore.hasCustomWallpaper(context)) }
    var showSensorMarker by remember { mutableStateOf(false) }
    var fullscreenOverlayRef by remember { mutableStateOf<UnlockOverlayView?>(null) }
    var miniOverlayRef by remember { mutableStateOf<UnlockOverlayView?>(null) }
    var isSavingWallpaper by remember { mutableStateOf(false) }
    var serviceEnabled by remember { mutableStateOf(isIodineServiceEnabled(context)) }
    var serviceDiag by remember { mutableStateOf(IodineAccessibilityService.lastDiagnostic) }
    var isDraggingBezier by remember { mutableStateOf(false) }

    // Morphs purely on its own gentle automatic timer
    var heroForm by remember { mutableStateOf(ExpressiveForm.COOKIE_7) }
    var heroTargetRotation by remember { mutableStateOf(0f) }
    var heroScaleTarget by remember { mutableStateOf(1f) }

    val morphSpec = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessVeryLow)
    }
    val wCookie by animateFloatAsState(if (heroForm == ExpressiveForm.COOKIE_7) 1f else 0f, morphSpec, label = "hc")
    val wCircle by animateFloatAsState(if (heroForm == ExpressiveForm.CIRCLE) 1f else 0f, morphSpec, label = "hci")
    val wSquircle by animateFloatAsState(if (heroForm == ExpressiveForm.SQUIRCLE) 1f else 0f, morphSpec, label = "hsq")
    val wHex by animateFloatAsState(if (heroForm == ExpressiveForm.HEXAGON) 1f else 0f, morphSpec, label = "hhx")
    val wFlower by animateFloatAsState(if (heroForm == ExpressiveForm.FLOWER_4) 1f else 0f, morphSpec, label = "hfl")
    val heroRot by animateFloatAsState(heroTargetRotation, morphSpec, label = "hrot")
    val heroScale by animateFloatAsState(
        targetValue = heroScaleTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "hscale"
    )
    val heroShape = remember(wCookie, wCircle, wSquircle, wHex, wFlower) {
        ExpressiveHarmonicShape(wCookie, wCircle, wSquircle, wHex, wFlower)
    }
    val badgeShape = remember { ExpressiveHarmonicShape(1f, 0f, 0f, 0f, 0f) }

    LaunchedEffect(Unit) {
        val forms = ExpressiveForm.entries
        while (isActive) {
            delay(3800L)
            val nextChoices = forms.filter { it != heroForm }
            heroForm = nextChoices[Random.nextInt(nextChoices.size)]
            heroTargetRotation += listOf(-26f, -18f, 18f, 26f).random()
        }
    }

    DisposableEffect(context) {
        val activity = context as? ComponentActivity
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                serviceEnabled = isIodineServiceEnabled(context)
                serviceDiag = IodineAccessibilityService.lastDiagnostic
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose {
            activity?.lifecycle?.removeObserver(observer)
        }
    }

    LaunchedEffect(config.wallpaperVersion) {
        gpuBitmap = withContext(Dispatchers.IO) {
            WallpaperStore.loadGpuBitmap(context)
        }
    }

    LaunchedEffect(config, gpuBitmap) {
        val bmp = gpuBitmap ?: return@LaunchedEffect
        fullscreenOverlayRef?.updateState(config, bmp, accentArgb)
        miniOverlayRef?.updateState(config, bmp, accentArgb)
        delay(120L)
        while (isActive) {
            miniOverlayRef?.play()
            delay(config.durationMs + 750L)
        }
    }

    fun updateConfig(newConfig: IodineConfig) {
        config = newConfig
        IodinePrefs.save(context, newConfig)
    }

    fun triggerFullscreenPreview() {
        val bmp = gpuBitmap ?: return
        val view = fullscreenOverlayRef ?: return
        view.updateState(config, bmp, accentArgb)
        view.play()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingWallpaper = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    WallpaperStore.saveWallpaperFromUri(context, uri)
                }
                isSavingWallpaper = false
                if (ok) {
                    hasCustomWallpaper = true
                    updateConfig(config.copy(wallpaperVersion = System.currentTimeMillis()))
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState(), enabled = !isDraggingBezier)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Flat Pixel Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = badgeShape,
                        color = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "I",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "53",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 5.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Iodine",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onBackground
                        )
                        Text(
                            text = if (serviceEnabled) serviceDiag else "Accessibility service off",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = config.enabled,
                    onCheckedChange = { updateConfig(config.copy(enabled = it)) }
                )
            }

            // Realistic Morphing Expressive Showcase
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = colors.surfaceColorAtElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(214.dp)
                            .graphicsLayer {
                                scaleX = heroScale
                                scaleY = heroScale
                                rotationZ = heroRot
                            }
                            .clip(heroShape)
                            .clickable {
                                scope.launch {
                                    heroScaleTarget = 0.92f
                                    delay(90)
                                    heroScaleTarget = 1f
                                }
                                triggerFullscreenPreview()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = -heroRot }
                        ) {
                            gpuBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            AndroidView(
                                factory = { ctx ->
                                    UnlockOverlayView(ctx).apply {
                                        centerOriginForPreview = true
                                        miniOverlayRef = this
                                        gpuBitmap?.let { updateState(config, it, accentArgb) }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.56f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = config.effect.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Tap for full-screen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Bouncy Segmented Pixel Tab Bar
                    Surface(
                        shape = CircleShape,
                        color = colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ControlTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val tabBg by animateColorAsState(
                                    targetValue = if (selected) colors.primaryContainer else Color.Transparent,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "tabBg"
                                )
                                val tabScale by animateFloatAsState(
                                    targetValue = if (selected) 1f else 0.96f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "tabScale"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = tabScale
                                            scaleY = tabScale
                                        }
                                        .clip(CircleShape)
                                        .background(tabBg)
                                        .clickable { activeTab = tab }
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
                        onSelectEffect = { eff -> updateConfig(config.copy(effect = eff)) },
                        onUpdate = { updateConfig(it) },
                        onPreview = { triggerFullscreenPreview() }
                    )

                    ControlTab.MOTION -> MotionTabContent(
                        config = config,
                        onDragStateChange = { isDraggingBezier = it },
                        onUpdate = { updateConfig(it) },
                        onPreview = { triggerFullscreenPreview() }
                    )

                    ControlTab.SYSTEM -> SystemTabContent(
                        config = config,
                        serviceEnabled = serviceEnabled,
                        serviceDiag = serviceDiag,
                        hasCustomWallpaper = hasCustomWallpaper,
                        isSavingWallpaper = isSavingWallpaper,
                        showSensorMarker = showSensorMarker,
                        onToggleMarker = { showSensorMarker = it },
                        onPickWallpaper = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPreview = { triggerFullscreenPreview() },
                        onOpenAccessibility = {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        onTestOverlay = {
                            val ok = IodineAccessibilityService.testSystemOverlay()
                            scope.launch {
                                delay(120)
                                serviceDiag = if (ok) IodineAccessibilityService.lastDiagnostic else "Waiting for bind..."
                            }
                        },
                        onTestLockscreen = {
                            IodineAccessibilityService.testLockscreenOverlayDelayed()
                            serviceDiag = "Lock phone now! Testing in 3.5s..."
                        },
                        onUpdate = { updateConfig(it) },
                        onReset = {
                            updateConfig(IodineConfig(wallpaperVersion = config.wallpaperVersion))
                            triggerFullscreenPreview()
                        }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        // Fullscreen interactive preview layer
        AndroidView(
            factory = { ctx ->
                UnlockOverlayView(ctx).also {
                    fullscreenOverlayRef = it
                    gpuBitmap?.let { bmp -> it.updateState(config, bmp, accentArgb) }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (showSensorMarker) {
            val markerColor = colors.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * config.originX
                val cy = size.height * config.originY
                drawCircle(
                    color = markerColor,
                    radius = 52f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 4f)
                )
                drawCircle(
                    color = markerColor.copy(alpha = 0.45f),
                    radius = 12f,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

@Composable
private fun StylesTabContent(
    config: IodineConfig,
    onSelectEffect: (IodineEffect) -> Unit,
    onUpdate: (IodineConfig) -> Unit,
    onPreview: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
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
        ExpressiveSectionCard(title = "Pick Style") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(IodineEffect.entries) { idx, effect ->
                    val selected = config.effect == effect
                    val shape = if (selected) cachedShapes[0] else cachedShapes[idx % cachedShapes.size]
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) colors.primaryContainer else colors.surface,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "cookieBg"
                    )
                    val itemScale by animateFloatAsState(
                        targetValue = if (selected) 1.07f else 0.96f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "itemScale"
                    )
                    val itemRot by animateFloatAsState(
                        targetValue = if (selected) 26f else 0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "itemRot"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(94.dp)
                            .clickable { onSelectEffect(effect) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .graphicsLayer {
                                    scaleX = itemScale
                                    scaleY = itemScale
                                    rotationZ = itemRot
                                }
                                .clip(shape)
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = effect.label.take(2).uppercase(Locale.US),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { rotationZ = -itemRot }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = effect.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colors.primary else colors.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = config.effect,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "effectSettings"
        ) { effect ->
            ExpressiveSectionCard(title = "${effect.label} Customization") {
                when (effect) {
                    IodineEffect.WATER_DROP -> {
                        TuningSlider(
                            label = "Splash Unevenness",
                            valueText = "${(config.waterUnevenness * 100).roundToInt()}%",
                            value = config.waterUnevenness,
                            range = 0f..1.3f,
                            onValueChange = { onUpdate(config.copy(waterUnevenness = it)) }
                        )
                        TuningSlider(
                            label = "Water Beads / Droplets",
                            valueText = "${config.waterPockets}",
                            value = config.waterPockets.toFloat(),
                            range = 0f..8f,
                            onValueChange = { onUpdate(config.copy(waterPockets = it.roundToInt())) }
                        )
                        TuningSlider(
                            label = "Droplet Evaporation Linger",
                            valueText = "${(config.waterLinger * 100).roundToInt()}%",
                            value = config.waterLinger,
                            range = 0.2f..1.0f,
                            onValueChange = { onUpdate(config.copy(waterLinger = it)) }
                        )
                    }

                    IodineEffect.RIPPLE -> {
                        TuningSlider(
                            label = "Ripple Rings",
                            valueText = "${config.rippleRings}",
                            value = config.rippleRings.toFloat(),
                            range = 1f..6f,
                            onValueChange = { onUpdate(config.copy(rippleRings = it.roundToInt())) }
                        )
                        TuningSlider(
                            label = "Ring Spacing",
                            valueText = "${(config.rippleSpacing * 100).roundToInt()}%",
                            value = config.rippleSpacing,
                            range = 0.05f..0.24f,
                            onValueChange = { onUpdate(config.copy(rippleSpacing = it)) }
                        )
                        TuningSlider(
                            label = "Crest Sharpness",
                            valueText = "${(config.rippleSharpness * 100).roundToInt()}%",
                            value = config.rippleSharpness,
                            range = 0f..1f,
                            onValueChange = { onUpdate(config.copy(rippleSharpness = it)) }
                        )
                    }

                    IodineEffect.CRYSTAL -> {
                        TuningSlider(
                            label = "Voronoi Shard Size",
                            valueText = "${config.crystalShardSize.roundToInt()} px",
                            value = config.crystalShardSize,
                            range = 12f..60f,
                            onValueChange = { onUpdate(config.copy(crystalShardSize = it)) }
                        )
                        TuningSlider(
                            label = "Shard Rotation",
                            valueText = "${Math.toDegrees(config.crystalAngle.toDouble()).roundToInt()}°",
                            value = config.crystalAngle,
                            range = 0f..(2f * PI.toFloat()),
                            onValueChange = { onUpdate(config.copy(crystalAngle = it)) }
                        )
                        TuningSlider(
                            label = "Diamond Bevel Glint",
                            valueText = "${(config.crystalGlint * 100).roundToInt()}%",
                            value = config.crystalGlint,
                            range = 0f..1.2f,
                            onValueChange = { onUpdate(config.copy(crystalGlint = it)) }
                        )
                    }

                    IodineEffect.CRACKGATE -> {
                        TuningSlider(
                            label = "Crack Branches",
                            valueText = "${config.crackBranches}",
                            value = config.crackBranches.toFloat(),
                            range = 6f..20f,
                            onValueChange = { onUpdate(config.copy(crackBranches = it.roundToInt())) }
                        )
                        TuningSlider(
                            label = "Fracture Jaggedness",
                            valueText = "${(config.crackJaggedness * 100).roundToInt()}%",
                            value = config.crackJaggedness,
                            range = 0f..1.5f,
                            onValueChange = { onUpdate(config.copy(crackJaggedness = it)) }
                        )
                        TuningSlider(
                            label = "Crack Width & Depth",
                            valueText = "${String.format(Locale.US, "%.1f", config.crackDepth)}x",
                            value = config.crackDepth,
                            range = 0.4f..2.0f,
                            onValueChange = { onUpdate(config.copy(crackDepth = it)) }
                        )
                    }

                    IodineEffect.VORTEX -> {
                        TuningSlider(
                            label = "Twist Tightness",
                            valueText = "${String.format(Locale.US, "%.1f", config.vortexTwist)}x",
                            value = config.vortexTwist,
                            range = 0.4f..3.2f,
                            onValueChange = { onUpdate(config.copy(vortexTwist = it)) }
                        )
                        TuningSlider(
                            label = "Spiral Filaments",
                            valueText = "${config.vortexFilaments}",
                            value = config.vortexFilaments.toFloat(),
                            range = 2f..10f,
                            onValueChange = { onUpdate(config.copy(vortexFilaments = it.roundToInt())) }
                        )
                        TuningSlider(
                            label = "Radial Pull / Push",
                            valueText = "${(config.vortexPull * 100).roundToInt()}%",
                            value = config.vortexPull,
                            range = -1.0f..1.0f,
                            onValueChange = { onUpdate(config.copy(vortexPull = it)) }
                        )
                        ToggleRow(
                            label = "Clockwise Swirl",
                            checked = config.vortexClockwise,
                            onCheckedChange = { onUpdate(config.copy(vortexClockwise = it)) }
                        )
                    }

                    IodineEffect.SHOCKWAVE -> {
                        TuningSlider(
                            label = "Center Zoom Punch",
                            valueText = "${(config.shockwaveZoom * 100).roundToInt()}%",
                            value = config.shockwaveZoom,
                            range = 0f..1.3f,
                            onValueChange = { onUpdate(config.copy(shockwaveZoom = it)) }
                        )
                        TuningSlider(
                            label = "Rebound Rings",
                            valueText = "${config.shockwaveRebounds}",
                            value = config.shockwaveRebounds.toFloat(),
                            range = 0f..3f,
                            onValueChange = { onUpdate(config.copy(shockwaveRebounds = it.roundToInt())) }
                        )
                    }

                    IodineEffect.EXPLOSION -> {
                        ToggleRow(
                            label = "Randomize Objects Every Unlock",
                            checked = config.explosionRandom,
                            onCheckedChange = { onUpdate(config.copy(explosionRandom = it)) }
                        )
                        if (!config.explosionRandom) {
                            Spacer(Modifier.height(8.dp))
                            ChipRow(
                                items = ExplosionStyle.entries.map { it to it.label },
                                selectedKey = config.explosionStyle,
                                onSelect = { onUpdate(config.copy(explosionStyle = it)) }
                            )
                            if (config.explosionStyle == ExplosionStyle.CUSTOM_EMOJI) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = config.explosionCustomEmojis,
                                    onValueChange = { onUpdate(config.copy(explosionCustomEmojis = it)) },
                                    label = { Text("Left & Right Emojis — e.g. ⚡💥") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Explosion Burst Particles",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        ChipRow(
                            items = ExplosionParticleMode.entries.map { it to it.label },
                            selectedKey = config.explosionParticleMode,
                            onSelect = { onUpdate(config.copy(explosionParticleMode = it)) }
                        )
                        Spacer(Modifier.height(10.dp))
                        TuningSlider(
                            label = "Object Size",
                            valueText = "${(config.explosionObjectScale * 100).roundToInt()}%",
                            value = config.explosionObjectScale,
                            range = 0.6f..1.6f,
                            onValueChange = { onUpdate(config.copy(explosionObjectScale = it)) }
                        )
                        TuningSlider(
                            label = "Object Faintness (Opacity)",
                            valueText = "${(config.explosionOpacity * 100).roundToInt()}%",
                            value = config.explosionOpacity,
                            range = 0.15f..0.95f,
                            onValueChange = { onUpdate(config.copy(explosionOpacity = it)) }
                        )
                        TuningSlider(
                            label = "Collision Meet Time",
                            valueText = "${(config.explosionMeetPoint * 100).roundToInt()}%",
                            value = config.explosionMeetPoint,
                            range = 0.22f..0.55f,
                            onValueChange = { onUpdate(config.copy(explosionMeetPoint = it)) }
                        )
                        TuningSlider(
                            label = "Burst Particle Strength",
                            valueText = "${(config.explosionSparks * 100).roundToInt()}%",
                            value = config.explosionSparks,
                            range = 0f..1f,
                            onValueChange = { onUpdate(config.copy(explosionSparks = it)) }
                        )
                        TuningSlider(
                            label = "Burst Particle Count",
                            valueText = "${config.explosionParticleCount}",
                            value = config.explosionParticleCount.toFloat(),
                            range = 6f..32f,
                            onValueChange = { onUpdate(config.copy(explosionParticleCount = it.roundToInt())) }
                        )
                    }

                    IodineEffect.FULLSCREEN -> {
                        ChipRow(
                            items = listOf(
                                0 to "Radial Up",
                                1 to "Tidal Up",
                                2 to "Radial All",
                                3 to "Top-Down"
                            ),
                            selectedKey = config.fullscreenMode,
                            onSelect = { onUpdate(config.copy(fullscreenMode = it)) }
                        )
                        Spacer(Modifier.height(10.dp))
                        TuningSlider(
                            label = "Fluid Streak Stretch",
                            valueText = "${(config.fullscreenStretch * 100).roundToInt()}%",
                            value = config.fullscreenStretch,
                            range = 0.5f..2.2f,
                            onValueChange = { onUpdate(config.copy(fullscreenStretch = it)) }
                        )
                    }

                    IodineEffect.PRISM_SPLIT -> {
                        TuningSlider(
                            label = "Prism Rings",
                            valueText = "${config.prismSplitRings}",
                            value = config.prismSplitRings.toFloat(),
                            range = 1f..3f,
                            onValueChange = { onUpdate(config.copy(prismSplitRings = it.roundToInt())) }
                        )
                        TuningSlider(
                            label = "Dispersion Angle",
                            valueText = "${(config.prismSplitShear * 100).roundToInt()}%",
                            value = config.prismSplitShear,
                            range = -1.0f..1.0f,
                            onValueChange = { onUpdate(config.copy(prismSplitShear = it)) }
                        )
                        TuningSlider(
                            label = "RGB Split Power",
                            valueText = "${(config.prismSplitBoost * 100).roundToInt()}%",
                            value = config.prismSplitBoost,
                            range = 0.4f..1.8f,
                            onValueChange = { onUpdate(config.copy(prismSplitBoost = it)) }
                        )
                    }

                    IodineEffect.EMOJI -> {
                        Text(
                            text = "Emoji Motion",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        ChipRow(
                            items = EmojiMotion.entries.map { it to it.label },
                            selectedKey = config.emojiMotion,
                            onSelect = { onUpdate(config.copy(emojiMotion = it)) }
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = config.customEmoji,
                            onValueChange = { onUpdate(config.copy(customEmoji = it)) },
                            label = { Text("Custom Emoji(s) — e.g. 💧✨🫧") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        TuningSlider(
                            label = "Emoji Count",
                            valueText = "${config.emojiCount}",
                            value = config.emojiCount.toFloat(),
                            range = 4f..28f,
                            onValueChange = { onUpdate(config.copy(emojiCount = it.roundToInt())) }
                        )
                        TuningSlider(
                            label = "Emoji Size",
                            valueText = "${(config.emojiSizeScale * 100).roundToInt()}%",
                            value = config.emojiSizeScale,
                            range = 0.6f..1.7f,
                            onValueChange = { onUpdate(config.copy(emojiSizeScale = it)) }
                        )
                        TuningSlider(
                            label = "Spin Speed",
                            valueText = "${String.format(Locale.US, "%.1f", config.emojiSpinSpeed)}x",
                            value = config.emojiSpinSpeed,
                            range = 0f..2.5f,
                            onValueChange = { onUpdate(config.copy(emojiSpinSpeed = it)) }
                        )
                        ToggleRow(
                            label = "Distort Wallpaper Underneath",
                            checked = config.emojiBaseRipple,
                            onCheckedChange = { onUpdate(config.copy(emojiBaseRipple = it)) }
                        )
                    }
                }
            }
        }

        Button(
            onClick = onPreview,
            shape = CircleShape,
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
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
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ExpressiveSectionCard(title = "Cubic Bezier Curve") {
            ChipRow(
                items = EasingStyle.entries.map { it to it.label },
                selectedKey = config.easingStyle,
                onSelect = { style ->
                    if (style == EasingStyle.CUSTOM) {
                        onUpdate(config.copy(easingStyle = style))
                    } else {
                        onUpdate(
                            config.copy(
                                easingStyle = style,
                                bezierX1 = style.x1,
                                bezierY1 = style.y1,
                                bezierX2 = style.x2,
                                bezierY2 = style.y2
                            )
                        )
                    }
                }
            )

            Spacer(Modifier.height(14.dp))
            BezierCurveEditor(
                x1 = config.bezierX1,
                y1 = config.bezierY1,
                x2 = config.bezierX2,
                y2 = config.bezierY2,
                durationMs = config.durationMs,
                onDragStateChange = onDragStateChange,
                onChange = { nx1, ny1, nx2, ny2 ->
                    onUpdate(
                        config.copy(
                            easingStyle = EasingStyle.CUSTOM,
                            bezierX1 = nx1,
                            bezierY1 = ny1,
                            bezierX2 = nx2,
                            bezierY2 = ny2
                        )
                    )
                }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = String.format(
                    Locale.US,
                    "cubic-bezier(%.2f, %.2f, %.2f, %.2f) • Drag handles smoothly",
                    config.bezierX1,
                    config.bezierY1,
                    config.bezierX2,
                    config.bezierY2
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }

        ExpressiveSectionCard(title = "Global Physics & Tint") {
            TuningSlider(
                label = "Master Opacity",
                valueText = "${(config.masterOpacity * 100).roundToInt()}%",
                value = config.masterOpacity,
                range = 0.25f..1.0f,
                onValueChange = { onUpdate(config.copy(masterOpacity = it)) }
            )

            TuningSlider(
                label = "Distortion Strength",
                valueText = "${(config.strength * 100).roundToInt()}%",
                value = config.strength,
                range = 0.3f..2.5f,
                onValueChange = { onUpdate(config.copy(strength = it)) }
            )

            TuningSlider(
                label = "Speed (Duration)",
                valueText = "${config.durationMs} ms",
                value = config.durationMs.toFloat(),
                range = 240f..1150f,
                onValueChange = { onUpdate(config.copy(durationMs = it.roundToLong())) }
            )

            TuningSlider(
                label = "Spread Size",
                valueText = "${(config.radiusScale * 100).roundToInt()}%",
                value = config.radiusScale,
                range = 0.5f..1.8f,
                onValueChange = { onUpdate(config.copy(radiusScale = it)) }
            )

            TuningSlider(
                label = "Wave Thickness",
                valueText = "${(config.waveThickness * 100).roundToInt()}%",
                value = config.waveThickness,
                range = 0.45f..1.8f,
                onValueChange = { onUpdate(config.copy(waveThickness = it)) }
            )

            TuningSlider(
                label = "Prism RGB Split",
                valueText = "${(config.chromaticSplit * 100).roundToInt()}%",
                value = config.chromaticSplit,
                range = 0f..1.0f,
                onValueChange = { onUpdate(config.copy(chromaticSplit = it)) }
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Edge Glow & Tint",
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlowPreset.entries.forEach { preset ->
                    val selected = config.glowPreset == preset
                    Surface(
                        shape = CircleShape,
                        color = if (selected) colors.primary else colors.surface,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onUpdate(config.copy(glowPreset = preset)) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dotColor = when {
                                preset == GlowPreset.NONE -> colors.outline
                                preset.fixedColor != null -> Color(preset.fixedColor)
                                else -> colors.primary
                            }
                            if (!selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(dotColor, CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) colors.onPrimary else colors.onSurface
                            )
                        }
                    }
                }
            }

            if (config.glowPreset != GlowPreset.NONE) {
                Spacer(Modifier.height(10.dp))
                TuningSlider(
                    label = "Glow Intensity",
                    valueText = "${(config.glowIntensity * 100).roundToInt()}%",
                    value = config.glowIntensity,
                    range = 0f..1f,
                    onValueChange = { onUpdate(config.copy(glowIntensity = it)) }
                )
            }
        }

        Button(
            onClick = onPreview,
            shape = CircleShape,
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Play Full-Screen Preview", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun BezierCurveEditor(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    durationMs: Long,
    onDragStateChange: (Boolean) -> Unit,
    onChange: (Float, Float, Float, Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val latestX1 by rememberUpdatedState(x1)
    val latestY1 by rememberUpdatedState(y1)
    val latestX2 by rememberUpdatedState(x2)
    val latestY2 by rememberUpdatedState(y2)

    val ax1 by animateFloatAsState(x1, spring(stiffness = Spring.StiffnessMedium), label = "bx1")
    val ay1 by animateFloatAsState(y1, spring(stiffness = Spring.StiffnessMedium), label = "by1")
    val ax2 by animateFloatAsState(x2, spring(stiffness = Spring.StiffnessMedium), label = "bx2")
    val ay2 by animateFloatAsState(y2, spring(stiffness = Spring.StiffnessMedium), label = "by2")

    val dotProgress = remember { Animatable(0f) }

    LaunchedEffect(durationMs) {
        while (isActive) {
            dotProgress.snapTo(0f)
            dotProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs.toInt().coerceIn(250, 1200), easing = LinearEasing)
            )
            delay(450L)
        }
    }

    val curvePath = remember { Path() }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        onDragStateChange(true)
                        var curX1 = latestX1
                        var curY1 = latestY1
                        var curX2 = latestX2
                        var curY2 = latestY2
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val p1Pos = Offset(curX1 * w, (1f - curY1) * h)
                        val p2Pos = Offset(curX2 * w, (1f - curY2) * h)
                        val d1 = hypot(down.position.x - p1Pos.x, down.position.y - p1Pos.y)
                        val d2 = hypot(down.position.x - p2Pos.x, down.position.y - p2Pos.y)
                        val activeHandle = if (d1 <= d2) 1 else 2

                        try {
                            drag(down.id) { change ->
                                change.consume()
                                val nx = (change.position.x / w).coerceIn(0.02f, 0.98f)
                                val ny = (1f - (change.position.y / h)).coerceIn(-0.20f, 1.20f)
                                if (activeHandle == 1) {
                                    curX1 = nx
                                    curY1 = ny
                                } else {
                                    curX2 = nx
                                    curY2 = ny
                                }
                                onChange(curX1, curY1, curX2, curY2)
                            }
                        } finally {
                            onDragStateChange(false)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            for (i in 1..3) {
                val gx = w * (i / 4f)
                val gy = h * (i / 4f)
                drawLine(colors.outlineVariant.copy(alpha = 0.35f), Offset(gx, 0f), Offset(gx, h), 1.5f)
                drawLine(colors.outlineVariant.copy(alpha = 0.35f), Offset(0f, gy), Offset(w, gy), 1.5f)
            }

            drawLine(colors.outline.copy(alpha = 0.35f), Offset(0f, h), Offset(w, 0f), 2f)

            val p0 = Offset(0f, h)
            val p1 = Offset(ax1 * w, (1f - ay1) * h)
            val p2 = Offset(ax2 * w, (1f - ay2) * h)
            val p3 = Offset(w, 0f)

            drawLine(colors.secondary.copy(alpha = 0.7f), p0, p1, 3f)
            drawLine(colors.tertiary.copy(alpha = 0.7f), p3, p2, 3f)

            curvePath.reset()
            curvePath.moveTo(p0.x, p0.y)
            curvePath.cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
            drawPath(
                path = curvePath,
                color = colors.primary,
                style = Stroke(width = 7f, cap = StrokeCap.Round)
            )

            val t = dotProgress.value
            val u = 1f - t
            val bx = u * u * u * p0.x + 3 * u * u * t * p1.x + 3 * u * t * t * p2.x + t * t * t * p3.x
            val by = u * u * u * p0.y + 3 * u * u * t * p1.y + 3 * u * t * t * p2.y + t * t * t * p3.y
            drawCircle(colors.onSurface, radius = 8f, center = Offset(bx, by))

            drawCircle(colors.secondary, radius = 17f, center = p1)
            drawCircle(colors.surface, radius = 7f, center = p1)

            drawCircle(colors.tertiary, radius = 17f, center = p2)
            drawCircle(colors.surface, radius = 7f, center = p2)
        }
    }
}

@Composable
private fun SystemTabContent(
    config: IodineConfig,
    serviceEnabled: Boolean,
    serviceDiag: String,
    hasCustomWallpaper: Boolean,
    isSavingWallpaper: Boolean,
    showSensorMarker: Boolean,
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
        ExpressiveSectionCard(title = "Unlock Engine") {
            Text(
                text = if (serviceEnabled) "Active • $serviceDiag" else "Disabled • Enable Iodine in Accessibility Settings",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenAccessibility,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (serviceEnabled) "Accessibility" else "Enable Service", fontSize = 13.sp)
                }
                if (serviceEnabled) {
                    FilledTonalButton(
                        onClick = onTestOverlay,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Test Overlay", fontSize = 13.sp)
                    }
                }
            }
            if (serviceEnabled) {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onTestLockscreen,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Test on Lockscreen (3.5s Delay)", fontSize = 13.sp)
                }
            }
        }

        ExpressiveSectionCard(title = "Wallpaper Source") {
            Text(
                text = if (hasCustomWallpaper)
                    "Wallpaper cached in GPU memory for instant 0ms response."
                else
                    "Pick your Pixel wallpaper so distortions blend with your screen.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = onPickWallpaper,
                    enabled = !isSavingWallpaper,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isSavingWallpaper) "Caching..." else if (hasCustomWallpaper) "Change Wallpaper" else "Pick Wallpaper")
                }
                Button(
                    onClick = onPreview,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Preview")
                }
            }
        }

        ExpressiveSectionCard(title = "Kill Switch & Sensor") {
            ToggleRow(
                label = "Instant 0ms Lockscreen Touch",
                checked = config.instantTouchEnabled,
                onCheckedChange = { onUpdate(config.copy(instantTouchEnabled = it)) }
            )
            ToggleRow(
                label = "Kill Switch in PIN, Quick Settings & Apps",
                checked = config.autoPauseProtected,
                onCheckedChange = { onUpdate(config.copy(autoPauseProtected = it)) }
            )
            ToggleRow(
                label = "Swipe & Scroll Kill Switch",
                checked = config.swipeKillSwitch,
                onCheckedChange = { onUpdate(config.copy(swipeKillSwitch = it)) }
            )
            ToggleRow(
                label = "Show Sensor Target",
                checked = showSensorMarker,
                onCheckedChange = onToggleMarker
            )
            TuningSlider(
                label = "Sensor Height (Pixel 8 ≈ 81%)",
                valueText = "${(config.originY * 100).roundToInt()}%",
                value = config.originY,
                range = 0.68f..0.92f,
                onValueChange = { onUpdate(config.copy(originY = it)) }
            )
            TuningSlider(
                label = "Sensor Horizontal (Center = 50%)",
                valueText = "${(config.originX * 100).roundToInt()}%",
                value = config.originX,
                range = 0.30f..0.70f,
                onValueChange = { onUpdate(config.copy(originX = it)) }
            )
        }

        OutlinedButton(
            onClick = onReset,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset Settings to Defaults")
        }
    }
}

@Composable
private fun <T> ChipRow(
    items: List<Pair<T, String>>,
    selectedKey: T,
    onSelect: (T) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (key, label) ->
            val selected = key == selectedKey
            Surface(
                shape = CircleShape,
                color = if (selected) colors.primary else colors.surface,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelect(key) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) colors.onPrimary else colors.onSurface,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ExpressiveSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceColorAtElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun TuningSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.surfaceVariant
            )
        )
    }
}