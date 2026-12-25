package com.iodine.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import java.text.BreakIterator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class UnlockOverlayView(context: Context) : View(context) {

    var centerOriginForPreview: Boolean = false

    private var config = IodineConfig()
    private var currentEffect: IodineEffect? = null
    private var runtimeShader: RuntimeShader? = null
    private var hasShaderInput = false
    private var wallpaperBitmap: Bitmap? = null
    private var bitmapShader: BitmapShader? = null
    private var glowColorInt = Color.rgb(176, 144, 255)
    private var glowR = 0.69f
    private var glowG = 0.56f
    private var glowB = 1.0f
    private var randomSeed = 0.37f

    private var cachedInterpolator: PathInterpolator? = null
    private var lastX1 = -1f
    private var lastY1 = -1f
    private var lastX2 = -1f
    private var lastY2 = -1f

    private val shaderMatrix = Matrix()
    private val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private var cachedHaloShader: RadialGradient? = null
    private var lastHaloColor = 0
    private val shapeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val shapeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    private val shapePath = Path()

    private var animator: ValueAnimator? = null
    private var rawProgress = 0f
    private var isAnimating = false

    private var activeLeftExplosionStyle = ExplosionStyle.ORBS
    private var activeRightExplosionStyle = ExplosionStyle.ORBS
    private var activeLeftEmoji = "⚡"
    private var activeRightEmoji = "💥"
    private val randomEmojiPool = listOf("💧", "✨", "⚡", "❄️", "🔥", "🫧", "💎", "🌙", "🌸", "🪐")

    private data class EmojiParticle(
        var glyph: String = "💧",
        var angle: Float = 0f,
        var speed: Float = 0f,
        var delayMs: Float = 0f,
        var delayFrac: Float = 0f,
        var exitJitter: Float = 0f,
        var size: Float = 0f,
        var startRot: Float = 0f,
        var spinSpeed: Float = 0f,
        var swayFreq: Float = 1f,
        var swayPhase: Float = 0f,
        var swayAmp: Float = 1f,
        var lateralBias: Float = 0f
    )

    private data class BlastParticle(
        var angle: Float = 0f,
        var speed: Float = 0f,
        var size: Float = 0f,
        var spin: Float = 0f,
        var useRightSide: Boolean = false,
        var isSpark: Boolean = true,
        var grainSoftness: Float = 1f
    )

    private var emojiParticles = Array(14) { EmojiParticle() }
    private var blastParticles = Array(20) { BlastParticle() }

    private fun Float.safeIn(minVal: Float, maxVal: Float, fallback: Float): Float {
        return if (this.isFinite()) this.coerceIn(minVal, maxVal) else fallback
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        isAnimating = false
        super.onDetachedFromWindow()
    }

    fun updateState(newConfig: IodineConfig, bitmap: Bitmap, materialAccentColor: Int? = null) {
        config = newConfig
        var needShaderRebind = false

        if (currentEffect != newConfig.effect || runtimeShader == null) {
            currentEffect = newConfig.effect
            runtimeShader = runCatching { IodineShaders.createShader(newConfig.effect) }.getOrNull()
            hasShaderInput = false
            needShaderRebind = true
        }

        if (!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
            if (wallpaperBitmap !== bitmap || bitmapShader == null) {
                wallpaperBitmap = bitmap
                bitmapShader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                updateShaderMatrix(width, height)
                needShaderRebind = true
            }
        }

        if (needShaderRebind) {
            val shader = runtimeShader
            val bs = bitmapShader
            if (shader != null && bs != null) {
                runCatching {
                    shader.setInputShader("uWallpaper", bs)
                    hasShaderInput = true
                }.onFailure {
                    hasShaderInput = false
                }
            } else {
                hasShaderInput = false
            }
        }

        val x1 = newConfig.bezierX1.safeIn(0.01f, 0.99f, 0.22f)
        val y1 = newConfig.bezierY1.safeIn(-0.25f, 1.25f, 0.90f)
        val x2 = newConfig.bezierX2.safeIn(0.01f, 0.99f, 0.30f)
        val y2 = newConfig.bezierY2.safeIn(-0.25f, 1.25f, 1.0f)
        if (cachedInterpolator == null || x1 != lastX1 || y1 != lastY1 || x2 != lastX2 || y2 != lastY2) {
            lastX1 = x1; lastY1 = y1; lastX2 = x2; lastY2 = y2
            cachedInterpolator = runCatching {
                PathInterpolator(x1, y1, x2, y2)
            }.getOrElse {
                PathInterpolator(0.22f, 0.90f, 0.30f, 1.0f)
            }
        }

        val fallbackAccent = Color.rgb(176, 144, 255)
        val resolved = newConfig.glowPreset.fixedColor
            ?: materialAccentColor
            ?: runCatching { context.getColor(android.R.color.system_accent1_300) }.getOrDefault(fallbackAccent)

        glowColorInt = if (newConfig.glowPreset == GlowPreset.NONE) Color.WHITE else resolved
        glowR = ((resolved shr 16) and 0xFF) / 255f
        glowG = ((resolved shr 8) and 0xFF) / 255f
        glowB = (resolved and 0xFF) / 255f

        if (lastHaloColor != glowColorInt || cachedHaloShader == null) {
            lastHaloColor = glowColorInt
            val center = Color.argb(102, Color.red(glowColorInt), Color.green(glowColorInt), Color.blue(glowColorInt))
            val edge = Color.argb(0, Color.red(glowColorInt), Color.green(glowColorInt), Color.blue(glowColorInt))
            cachedHaloShader = RadialGradient(0f, 0f, 1f, center, edge, Shader.TileMode.CLAMP)
            haloPaint.shader = cachedHaloShader
        }
    }

    private fun extractGraphemes(input: String): List<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return listOf("💧")
        val list = ArrayList<String>(8)
        val bi = BreakIterator.getCharacterInstance()
        bi.setText(trimmed)
        var start = bi.first()
        var end = bi.next()
        while (end != BreakIterator.DONE) {
            val g = trimmed.substring(start, end)
            if (g.isNotBlank()) list.add(g)
            start = end
            end = bi.next()
        }
        return if (list.isEmpty()) listOf("💧") else list
    }

    fun play(onFinished: (() -> Unit)? = null) {
        animator?.cancel()
        animator = null
        rawProgress = 0f
        isAnimating = true
        randomSeed = Random.nextFloat()

        val durMs = config.durationMs.coerceIn(450L, 1800L)

        if (config.effect == IodineEffect.EMOJI) {
            val glyphs = extractGraphemes(config.customEmoji)
            val count = config.emojiCount.coerceIn(4, 30)
            if (emojiParticles.size != count) {
                emojiParticles = Array(count) { EmojiParticle() }
            }
            val baseStep = (2.0 * PI / emojiParticles.size).toFloat()
            val sizeMult = if (centerOriginForPreview) 0.54f else 1.0f
            val isFloat = config.emojiMotion == EmojiMotion.FLOAT
            val isTwirl = config.emojiMotion == EmojiMotion.TWIRL
            val disappearAt = config.emojiDisappearAt.safeIn(0.18f, 0.98f, 0.62f)
            // Keep launch stagger gentle and bounded so emojis appear softly well before exit
            val maxDelayMs = min(durMs * disappearAt * 0.18f, 95f)
            val denomMs = max(durMs.toFloat(), 1f)

            for (i in emojiParticles.indices) {
                val spinDir = if (i % 2 == 0) 1f else -1f
                val normalizedIndex = if (count > 1) i.toFloat() / (count - 1).toFloat() else 0.5f
                val fanSpread = (normalizedIndex - 0.5f) * 2f + (Random.nextFloat() - 0.5f) * 0.30f
                val pDelayMs = when {
                    isFloat -> (i.toFloat() / count) * maxDelayMs
                    isTwirl -> (i.toFloat() / count) * min(maxDelayMs, 64f)
                    else -> Random.nextFloat() * (maxDelayMs * 0.65f)
                }
                emojiParticles[i].apply {
                    glyph = glyphs[i % glyphs.size]
                    angle = if (isTwirl) {
                        baseStep * i + (Random.nextFloat() - 0.5f) * 0.16f
                    } else {
                        baseStep * i + (Random.nextFloat() - 0.5f) * 0.34f
                    }
                    speed = when {
                        isFloat -> 0.82f + Random.nextFloat() * 0.36f
                        isTwirl -> 0.86f + Random.nextFloat() * 0.24f
                        else -> 0.68f + Random.nextFloat() * 0.56f
                    }
                    delayMs = pDelayMs
                    delayFrac = (pDelayMs / denomMs).coerceIn(0f, 0.25f)
                    exitJitter = Random.nextFloat() * 0.045f
                    size = (44f + Random.nextFloat() * 26f) * config.emojiSizeScale.safeIn(0.55f, 1.7f, 1f) * sizeMult
                    startRot = if (isFloat) (Random.nextFloat() - 0.5f) * 14f else Random.nextFloat() * 360f
                    spinSpeed = spinDir * (95f + Random.nextFloat() * 145f) * config.emojiSpinSpeed.safeIn(0f, 2.5f, 0.65f)
                    swayFreq = 1.45f + Random.nextFloat() * 1.05f
                    swayPhase = Random.nextFloat() * (2.0 * PI).toFloat()
                    swayAmp = 0.68f + Random.nextFloat() * 0.60f
                    lateralBias = fanSpread
                }
            }
        } else if (config.effect == IodineEffect.EXPLOSION) {
            if (config.explosionRandom) {
                val styles = ExplosionStyle.entries
                activeLeftExplosionStyle = styles[Random.nextInt(styles.size)]
                activeRightExplosionStyle = styles[Random.nextInt(styles.size)]
                activeLeftEmoji = randomEmojiPool[Random.nextInt(randomEmojiPool.size)]
                activeRightEmoji = randomEmojiPool[Random.nextInt(randomEmojiPool.size)]
            } else {
                activeLeftExplosionStyle = config.explosionStyle
                activeRightExplosionStyle = config.explosionStyle
                val glyphs = extractGraphemes(config.explosionCustomEmojis)
                activeLeftEmoji = glyphs[0]
                activeRightEmoji = glyphs[1 % glyphs.size]
            }
            val count = config.explosionParticleCount.coerceIn(6, 36)
            if (blastParticles.size != count) {
                blastParticles = Array(count) { BlastParticle() }
            }
            val step = (2.0 * PI / blastParticles.size).toFloat()
            for (i in blastParticles.indices) {
                val dir = if (Random.nextBoolean()) 1f else -1f
                blastParticles[i].apply {
                    angle = step * i + (Random.nextFloat() - 0.5f) * 0.24f
                    speed = 0.52f + Random.nextFloat() * 0.80f
                    size = 6f + Random.nextFloat() * 10f
                    spin = dir * (90f + Random.nextFloat() * 145f)
                    useRightSide = (i % 2 == 1)
                    grainSoftness = 0.5f + Random.nextFloat() * 0.5f
                    isSpark = when (config.explosionParticleMode) {
                        ExplosionParticleMode.SPARKS -> true
                        ExplosionParticleMode.COLLIDING_OBJECTS -> false
                        ExplosionParticleMode.MIXED -> (i % 2 == 0)
                    }
                }
            }
        }

        val newAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durMs
            interpolator = LinearInterpolator()
            var wasCancelled = false
            addUpdateListener { anim ->
                val v = anim.animatedValue
                if (v is Float && v.isFinite()) {
                    rawProgress = v.coerceIn(0f, 1f)
                    invalidate()
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    wasCancelled = true
                    if (animator === animation) animator = null
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!wasCancelled && animator === animation) {
                        animator = null
                        isAnimating = false
                        invalidate()
                        onFinished?.invoke()
                    }
                }
            })
        }
        animator = newAnimator
        newAnimator.start()
    }

    fun stopImmediately() {
        animator?.cancel()
        animator = null
        isAnimating = false
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShaderMatrix(w, h)
        if (isAnimating) invalidate()
    }

    private fun updateShaderMatrix(w: Int, h: Int) {
        val bmp = wallpaperBitmap ?: return
        val bs = bitmapShader ?: return
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0 || w <= 0 || h <= 0) return
        val scale = max(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
        val dx = (w - bmp.width * scale) * 0.5f
        val dy = (h - bmp.height * scale) * 0.5f
        shaderMatrix.reset()
        shaderMatrix.setScale(scale, scale)
        shaderMatrix.postTranslate(dx, dy)
        bs.setLocalMatrix(shaderMatrix)
        runtimeShader?.let { shader ->
            runCatching {
                shader.setInputShader("uWallpaper", bs)
                hasShaderInput = true
            }
        }
    }

    private fun easedProgress(t: Float): Float {
        val safeT = t.safeIn(0f, 1f, 0f)
        val interp = cachedInterpolator ?: return safeT
        val out = interp.getInterpolation(safeT)
        return out.safeIn(0f, 1f, safeT)
    }

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / max(edge1 - edge0, 0.0001f)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    override fun onDraw(canvas: Canvas) {
        if (!isAnimating || width <= 0 || height <= 0) return
        val bmp = wallpaperBitmap
        if (bmp == null || bmp.isRecycled) return

        val w = width.toFloat()
        val h = height.toFloat()
        val ox = if (centerOriginForPreview) w * 0.5f else w * config.originX.safeIn(0.1f, 0.9f, 0.5f)
        val oy = if (centerOriginForPreview) h * 0.5f else h * config.originY.safeIn(0.5f, 0.98f, 0.815f)
        val maxR = min(w, h) * 0.84f * config.radiusScale.safeIn(0.55f, 1.8f, 1.14f)
        val glow = if (config.glowPreset == GlowPreset.NONE) 0f else config.glowIntensity.safeIn(0f, 1f, 0.30f)
        val masterAlpha = config.masterOpacity.safeIn(0.25f, 1.0f, 1.0f)
        val shaderProgress = if (config.effect == IodineEffect.EXPLOSION) rawProgress else easedProgress(rawProgress)
        val drawShader = (config.effect != IodineEffect.EMOJI || config.emojiBaseRipple) &&
                runtimeShader != null && hasShaderInput

        if (drawShader) {
            val shader = runtimeShader!!
            var paramA = 0f
            var paramB = 0f
            var paramC = 0f
            var paramD = 0f

            when (config.effect) {
                IodineEffect.WATER_DROP -> {
                    paramA = config.waterUnevenness.safeIn(0f, 1.3f, 0.36f)
                    paramB = config.waterPockets.coerceIn(0, 8).toFloat()
                    paramC = config.waterLinger.safeIn(0.2f, 1.0f, 0.74f)
                    paramD = config.waterGloss.safeIn(0f, 1.4f, 0.95f)
                }
                IodineEffect.RIPPLE -> {
                    paramA = config.rippleRings.coerceIn(1, 6).toFloat()
                    paramB = config.rippleSharpness.safeIn(0f, 1f, 0.52f)
                    paramC = config.rippleSpacing.safeIn(0.06f, 0.24f, 0.14f)
                    paramD = config.rippleDamping.safeIn(0f, 1f, 0.65f)
                }
                IodineEffect.EMOJI -> {
                    paramA = if (config.emojiMotion == EmojiMotion.FLOAT) 2f else 3f
                    paramB = 0.34f
                    paramC = 0.15f
                    paramD = 0.58f
                }
                IodineEffect.CRYSTAL -> {
                    paramA = config.crystalAngle.safeIn(0f, 6.2832f, 0f)
                    paramB = config.crystalShardSize.safeIn(14f, 60f, 38f)
                    paramC = config.crystalGlint.safeIn(0f, 1.2f, 0.90f)
                    paramD = config.crystalFrost.safeIn(0f, 1f, 0.40f)
                }
                IodineEffect.VORTEX -> {
                    paramA = config.vortexTwist.safeIn(0.4f, 3.0f, 1.10f)
                    val sign = if (config.vortexClockwise) 1f else -1f
                    paramB = sign * config.vortexFilaments.coerceIn(2, 10)
                    paramC = config.vortexPull.safeIn(-1f, 1f, 0.16f)
                }
                IodineEffect.SHOCKWAVE -> {
                    paramA = config.shockwaveZoom.safeIn(0f, 1.3f, 0.68f)
                    paramB = config.shockwaveRebounds.coerceIn(0, 3).toFloat()
                    paramD = config.shockwaveClarity.safeIn(0f, 1f, 0.80f)
                }
                IodineEffect.EXPLOSION -> {
                    paramA = config.explosionMeetPoint.safeIn(0.22f, 0.54f, 0.34f)
                    paramB = if (centerOriginForPreview) 0.52f else 1.0f
                    paramD = config.explosionFlash.safeIn(0f, 1.2f, 0.65f)
                }
                IodineEffect.FULLSCREEN -> {
                    paramA = config.fullscreenMode.coerceIn(0, 3).toFloat()
                    paramB = config.fullscreenStretch.safeIn(0.55f, 2.2f, 1.08f)
                    paramD = config.fullscreenShimmer.safeIn(0f, 1f, 0.52f)
                }
            }

            val grainTime = if (config.grainShimmer) {
                (rawProgress * 12f).toInt().toFloat()
            } else {
                0f
            }

            shader.setFloatUniform("uResolution", w, h)
            shader.setFloatUniform("uOrigin", ox, oy)
            shader.setFloatUniform("uProgress", shaderProgress)
            shader.setFloatUniform("uStrength", config.strength.safeIn(0.3f, 2.2f, 1.0f))
            shader.setFloatUniform("uRadius", maxR)
            shader.setFloatUniform("uThickness", config.waveThickness.safeIn(0.5f, 1.8f, 1.0f))
            shader.setFloatUniform("uChromatic", config.chromaticSplit.safeIn(0f, 0.75f, 0.12f))
            shader.setFloatUniform("uGlow", glow)
            shader.setFloatUniform("uGlowColor", glowR, glowG, glowB)
            shader.setFloatUniform("uSeed", randomSeed)
            shader.setFloatUniform("uGrain", config.grainIntensity.safeIn(0f, 1f, 0.15f))
            shader.setFloatUniform("uGrainScale", config.grainScale.safeIn(0.7f, 3.0f, 1.15f))
            shader.setFloatUniform("uGrainTime", grainTime)
            shader.setFloatUniform("uParamA", paramA)
            shader.setFloatUniform("uParamB", paramB)
            shader.setFloatUniform("uParamC", paramC)
            shader.setFloatUniform("uParamD", paramD)

            shaderPaint.alpha = (masterAlpha * 255f).toInt().coerceIn(0, 255)
            shaderPaint.shader = shader
            canvas.drawRect(0f, 0f, w, h, shaderPaint)
        }

        if (config.effect == IodineEffect.EMOJI) {
            drawEmojiBurst(canvas, w, h, ox, oy, maxR, masterAlpha)
        } else if (config.effect == IodineEffect.EXPLOSION) {
            drawExplosionForeground(canvas, w, ox, oy, maxR, masterAlpha)
        }
    }

    private fun drawExplosionForeground(
        canvas: Canvas,
        w: Float,
        ox: Float,
        oy: Float,
        maxR: Float,
        masterAlpha: Float
    ) {
        val meet = config.explosionMeetPoint.safeIn(0.22f, 0.54f, 0.34f)
        val objScale = config.explosionObjectScale.safeIn(0.6f, 1.6f, 1.0f)
        val previewScale = (if (centerOriginForPreview) 0.54f else 1.0f) * objScale

        if (rawProgress < meet) {
            val t = (rawProgress / meet).coerceIn(0f, 1f)
            val accel = t * t * (1.35f - 0.35f * t)
            val entryFade = smoothStep(0f, 0.22f, t)
            val alphaInt = (config.explosionOpacity.safeIn(0.15f, 0.95f, 0.78f) * entryFade * masterAlpha * 255f)
                .toInt().coerceIn(0, 255)
            if (alphaInt <= 1) return

            val arcY = -sin(t * PI.toFloat()) * 38f * previewScale
            val leftX = -20f + (ox + 20f) * accel
            val rightX = (w + 20f) - ((w + 20f) - ox) * accel
            val objY = oy + arcY
            val rot = t * 155f

            drawExplosionObject(canvas, activeLeftExplosionStyle, activeLeftEmoji, leftX, objY, rot, alphaInt, previewScale)
            drawExplosionObject(canvas, activeRightExplosionStyle, activeRightEmoji, rightX, objY, -rot, alphaInt, previewScale)
        } else if (config.explosionSparks > 0.04f) {
            val blastP = ((rawProgress - meet) / max(1f - meet, 0.01f)).coerceIn(0f, 1f)
            val ease = 1f - (1f - blastP).pow(2.5f)
            val fade = 1f - smoothStep(0.32f, 1f, blastP)
            val alphaInt = (fade * config.explosionSparks.safeIn(0f, 1f, 0.88f) * masterAlpha * 255f)
                .toInt().coerceIn(0, 255)
            if (alphaInt <= 1) return

            val shrink = (1f - blastP * 0.38f).coerceAtLeast(0.30f)
            for (p in blastParticles) {
                val dist = 16f + maxR * 0.76f * p.speed * ease
                val sx = ox + cos(p.angle) * dist
                val sy = oy + sin(p.angle) * dist
                if (p.isSpark) {
                    val r = p.size * previewScale * (1f - blastP * 0.52f)
                    if (r > 0.6f) {
                        shapeFillPaint.color = glowColorInt
                        shapeFillPaint.alpha = (alphaInt * 0.26f * p.grainSoftness).toInt().coerceIn(0, 255)
                        canvas.drawCircle(sx, sy, r * 1.9f, shapeFillPaint)
                        shapeFillPaint.alpha = alphaInt
                        canvas.drawCircle(sx, sy, r, shapeFillPaint)
                    }
                } else {
                    val style = if (p.useRightSide) activeRightExplosionStyle else activeLeftExplosionStyle
                    val glyph = if (p.useRightSide) activeRightEmoji else activeLeftEmoji
                    drawExplosionObject(
                        canvas = canvas,
                        style = style,
                        emojiGlyph = glyph,
                        x = sx,
                        y = sy,
                        rotation = p.spin * ease,
                        alphaInt = alphaInt,
                        scale = 0.60f * shrink * previewScale
                    )
                }
            }
        }
    }

    private fun drawExplosionObject(
        canvas: Canvas,
        style: ExplosionStyle,
        emojiGlyph: String,
        x: Float,
        y: Float,
        rotation: Float,
        alphaInt: Int,
        scale: Float
    ) {
        val safeScale = scale.coerceAtLeast(0.05f)
        when (style) {
            ExplosionStyle.ORBS -> {
                shapeFillPaint.color = glowColorInt
                shapeFillPaint.alpha = (alphaInt * 0.28f).toInt().coerceIn(0, 255)
                canvas.drawCircle(x, y, 40f * safeScale, shapeFillPaint)
                shapeFillPaint.alpha = alphaInt
                canvas.drawCircle(x, y, 20f * safeScale, shapeFillPaint)
            }
            ExplosionStyle.PRISMS -> {
                shapeFillPaint.color = glowColorInt
                shapeFillPaint.alpha = alphaInt
                shapePath.reset()
                shapePath.moveTo(0f, -34f * safeScale)
                shapePath.lineTo(24f * safeScale, 0f)
                shapePath.lineTo(0f, 34f * safeScale)
                shapePath.lineTo(-24f * safeScale, 0f)
                shapePath.close()
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation)
                canvas.drawPath(shapePath, shapeFillPaint)
                canvas.restore()
            }
            ExplosionStyle.STARS -> {
                shapeFillPaint.color = glowColorInt
                shapeFillPaint.alpha = alphaInt
                shapePath.reset()
                val outer = 34f * safeScale
                val inner = 11f * safeScale
                for (i in 0 until 8) {
                    val r = if (i % 2 == 0) outer else inner
                    val a = i * (PI / 4.0).toFloat()
                    val px = cos(a) * r
                    val py = sin(a) * r
                    if (i == 0) shapePath.moveTo(px, py) else shapePath.lineTo(px, py)
                }
                shapePath.close()
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation)
                canvas.drawPath(shapePath, shapeFillPaint)
                canvas.restore()
            }
            ExplosionStyle.RINGS -> {
                shapeStrokePaint.color = glowColorInt
                shapeStrokePaint.alpha = alphaInt
                shapeStrokePaint.strokeWidth = 5f * safeScale
                canvas.drawCircle(x, y, 26f * safeScale, shapeStrokePaint)
                shapeStrokePaint.alpha = (alphaInt * 0.38f).toInt().coerceIn(0, 255)
                canvas.drawCircle(x, y, 40f * safeScale, shapeStrokePaint)
            }
            ExplosionStyle.CUSTOM_EMOJI -> {
                emojiPaint.alpha = alphaInt
                emojiPaint.textSize = (56f * safeScale).coerceAtLeast(1f)
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation * 0.42f)
                canvas.drawText(emojiGlyph, 0f, emojiPaint.textSize * 0.35f, emojiPaint)
                canvas.restore()
            }
        }
    }

    private fun drawEmojiBurst(
        canvas: Canvas,
        w: Float,
        h: Float,
        ox: Float,
        oy: Float,
        maxR: Float,
        masterAlpha: Float
    ) {
        val durMs = config.durationMs.coerceIn(450L, 1800L).toFloat()
        val elapsedMs = rawProgress * durMs
        // Disappear timing is strictly separated from physical travel speed:
        // Emojis ALWAYS move at a calm natural pace and simply vanish by disappearAt.
        val disappearAt = config.emojiDisappearAt.safeIn(0.18f, 0.98f, 0.62f)
        val fadeLen = config.emojiFadeLength.safeIn(0.05f, 0.45f, 0.22f)
        val spread = config.emojiSpread.safeIn(0.4f, 1.8f, 1.0f)
        val swayScale = config.emojiFloatSway.safeIn(0f, 2.0f, 0.90f)
        val floatHeightMult = config.emojiFloatHeight.safeIn(0.4f, 1.8f, 0.95f)
        val travelLift = if (centerOriginForPreview) 24f else 68f

        // Physical reference durations keep motion calm even if durationMs or disappearAt is lowered
        val floatTravelMs = max(durMs, 1150f)
        val twirlTravelMs = max(durMs, 1080f)
        val burstTravelMs = max(durMs, 900f)

        val piF = PI.toFloat()
        val haloShader = cachedHaloShader

        for (p in emojiParticles) {
            val endT = (disappearAt - p.exitJitter).coerceAtLeast(0.12f)
            if (rawProgress >= endT || rawProgress < p.delayFrac) continue

            val activeMs = elapsedMs - p.delayMs
            if (activeMs < 0f) continue

            val startFadeT = (endT - fadeLen).coerceAtLeast(p.delayFrac + 0.02f)
            val exitT = ((rawProgress - startFadeT) / max(endT - startFadeT, 0.04f)).coerceIn(0f, 1f)
            val exitSmooth = exitT * exitT * (3f - 2f * exitT)
            val enterFade = smoothStep(p.delayFrac, p.delayFrac + 0.085f, rawProgress)

            var px: Float
            var py: Float
            var rotDeg: Float
            var scaleX = 1f
            var scaleY = 1f
            var alphaFloat: Float

            when (config.emojiMotion) {
                EmojiMotion.FLOAT -> {
                    // Calm physical float progress — NEVER compressed by disappearAt
                    val motionP = (activeMs / floatTravelMs).coerceIn(0f, 1f)
                    val riseSpan = (if (centerOriginForPreview) h * 0.70f else h * 0.46f) * floatHeightMult
                    val riseEase = 1f - (1f - motionP).pow(1.65f)
                    val swayPhase = p.swayPhase + motionP * p.swayFreq * piF * 1.45f
                    val previewScale = if (centerOriginForPreview) 0.54f else 1f
                    val swayX = sin(swayPhase) * (32f * p.swayAmp * swayScale * previewScale)
                    val swayX2 = sin(swayPhase * 0.52f + 1.2f) * (13f * swayScale * previewScale)
                    val fanX = p.lateralBias * (if (centerOriginForPreview) w * 0.27f else w * 0.29f) * spread * (0.24f + 0.76f * riseEase)

                    val swayVel = cos(swayPhase) * p.swayAmp * swayScale
                    rotDeg = p.startRot + swayVel * 17f + (p.spinSpeed * 0.14f) * motionP
                    val breath = sin(motionP * piF * 2.1f + p.swayPhase) * 0.04f
                    val popIn = smoothStep(0f, 0.14f, motionP)
                    scaleX = (popIn * (1f - breath)).coerceAtLeast(0.01f)
                    scaleY = (popIn * (1f + breath)).coerceAtLeast(0.01f)

                    px = ox + fanX + swayX + swayX2
                    py = oy - riseSpan * p.speed * riseEase
                    alphaFloat = enterFade
                }

                EmojiMotion.CLASSIC_RIPPLE -> {
                    val motionP = (activeMs / burstTravelMs).coerceIn(0f, 1f)
                    val ease = easedProgress(motionP)
                    val dist = 26f + maxR * 0.64f * spread * p.speed * ease
                    val drift = sin(motionP * piF * 1.9f + p.swayPhase) * 11f * swayScale
                    px = ox + cos(p.angle) * dist + drift
                    py = oy + sin(p.angle) * dist - (ease * travelLift)
                    rotDeg = p.startRot + p.spinSpeed * motionP * 0.75f
                    val popIn = smoothStep(0f, 0.13f, motionP)
                    val s = popIn * (1f - motionP * 0.08f)
                    scaleX = s
                    scaleY = s
                    alphaFloat = enterFade
                }

                EmojiMotion.TWIRL -> {
                    // Blooms directly from the center (dist = 0) into a cohesive silky spiral
                    val motionP = (activeMs / twirlTravelMs).coerceIn(0f, 1f)
                    val launch = motionP * motionP * (3f - 2f * motionP)
                    val settle = 1f - (1f - motionP).pow(2.0f)
                    val radialEase = (0.48f * launch + 0.52f * settle).coerceIn(0f, 1f)
                    val dist = maxR * 0.64f * spread * p.speed * radialEase
                    val swirlEase = 1f - (1f - motionP).pow(1.60f)
                    val swirlAngle = p.angle + swirlEase * 2.75f
                    px = ox + cos(swirlAngle) * dist
                    py = oy + sin(swirlAngle) * dist - (radialEase * travelLift * 0.30f)
                    rotDeg = p.startRot + p.spinSpeed * motionP * 0.85f
                    val bloomIn = smoothStep(0f, 0.30f, motionP)
                    val s = (0.04f + 0.96f * bloomIn) * (1f - motionP * 0.10f)
                    scaleX = s
                    scaleY = s
                    alphaFloat = smoothStep(0f, 0.10f, motionP) * enterFade
                }
            }

            when (config.emojiFadeStyle) {
                EmojiFadeStyle.SOFT -> {
                    alphaFloat *= (1f - exitSmooth)
                }
                EmojiFadeStyle.SHRINK -> {
                    val shrink = 1f - exitSmooth
                    scaleX *= shrink
                    scaleY *= shrink
                    alphaFloat *= (1f - exitT * exitT)
                }
                EmojiFadeStyle.POP -> {
                    val swell = 1f + sin(exitT * piF * 0.65f) * 0.24f - exitT * exitT * 0.18f
                    scaleX *= swell.coerceAtLeast(0.05f)
                    scaleY *= swell.coerceAtLeast(0.05f)
                    alphaFloat *= (1f - smoothStep(0.18f, 1f, exitT))
                }
                EmojiFadeStyle.DRIFT_OUT -> {
                    py -= exitSmooth * (if (centerOriginForPreview) 22f else 52f)
                    val widen = 1f + exitSmooth * 0.10f
                    scaleX *= widen
                    scaleY *= widen
                    alphaFloat *= (1f - exitSmooth)
                }
            }

            val finalAlpha = (alphaFloat * masterAlpha * 255f).toInt().coerceIn(0, 255)
            if (finalAlpha <= 1) continue

            val safeScaleX = scaleX.safeIn(0.01f, 3.0f, 1f)
            val safeScaleY = scaleY.safeIn(0.01f, 3.0f, 1f)
            val drawSize = (p.size * max(safeScaleX, safeScaleY)).coerceAtLeast(1f)

            if (config.emojiGlowHalo && haloShader != null) {
                val haloR = drawSize * 0.88f
                haloPaint.alpha = (finalAlpha * 0.46f).toInt().coerceIn(0, 255)
                canvas.save()
                canvas.translate(px, py)
                canvas.scale(haloR, haloR)
                canvas.drawCircle(0f, 0f, 1f, haloPaint)
                canvas.restore()
            }

            emojiPaint.alpha = finalAlpha
            emojiPaint.textSize = p.size.coerceAtLeast(1f)
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(rotDeg)
            canvas.scale(safeScaleX, safeScaleY)
            canvas.drawText(p.glyph, 0f, emojiPaint.textSize * 0.35f, emojiPaint)
            canvas.restore()
        }
    }
}