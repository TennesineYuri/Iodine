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
    private var wallpaperBitmap: Bitmap? = null
    private var bitmapShader: BitmapShader? = null
    private var glowColorInt = Color.rgb(158, 140, 255)
    private var glowR = 0.62f
    private var glowG = 0.55f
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
        var delay: Float = 0f,
        var size: Float = 0f,
        var startRot: Float = 0f,
        var spinSpeed: Float = 0f
    )

    private data class BlastParticle(
        var angle: Float = 0f,
        var speed: Float = 0f,
        var size: Float = 0f,
        var spin: Float = 0f,
        var useRightSide: Boolean = false,
        var isSpark: Boolean = true
    )

    private var emojiParticles = Array(14) { EmojiParticle() }
    private var blastParticles = Array(18) { BlastParticle() }

    fun updateState(newConfig: IodineConfig, bitmap: Bitmap, materialAccentColor: Int? = null) {
        config = newConfig
        if (currentEffect != newConfig.effect || runtimeShader == null) {
            currentEffect = newConfig.effect
            runtimeShader = IodineShaders.createShader(newConfig.effect)
        }
        if (wallpaperBitmap !== bitmap) {
            wallpaperBitmap = bitmap
            bitmapShader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            updateShaderMatrix(width, height)
        }
        bitmapShader?.let { bs ->
            runtimeShader?.setInputShader("uWallpaper", bs)
        }

        val x1 = newConfig.bezierX1.coerceIn(0.01f, 0.99f)
        val y1 = newConfig.bezierY1.coerceIn(-0.25f, 1.25f)
        val x2 = newConfig.bezierX2.coerceIn(0.01f, 0.99f)
        val y2 = newConfig.bezierY2.coerceIn(-0.25f, 1.25f)
        if (cachedInterpolator == null || x1 != lastX1 || y1 != lastY1 || x2 != lastX2 || y2 != lastY2) {
            lastX1 = x1; lastY1 = y1; lastX2 = x2; lastY2 = y2
            cachedInterpolator = PathInterpolator(x1, y1, x2, y2)
        }

        val resolved = newConfig.glowPreset.fixedColor
            ?: materialAccentColor
            ?: context.getColor(android.R.color.system_accent1_300)

        glowColorInt = if (newConfig.glowPreset == GlowPreset.NONE) Color.WHITE else resolved
        glowR = ((resolved shr 16) and 0xFF) / 255f
        glowG = ((resolved shr 8) and 0xFF) / 255f
        glowB = (resolved and 0xFF) / 255f
    }

    private fun extractGraphemes(input: String): List<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return listOf("💧")
        val list = mutableListOf<String>()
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
        rawProgress = 0.01f
        isAnimating = true
        randomSeed = Random.nextFloat()

        if (config.effect == IodineEffect.EMOJI) {
            val glyphs = extractGraphemes(config.customEmoji)
            val count = config.emojiCount.coerceIn(4, 28)
            if (emojiParticles.size != count) {
                emojiParticles = Array(count) { EmojiParticle() }
            }
            val baseStep = (2.0 * PI / emojiParticles.size).toFloat()
            val sizeMult = if (centerOriginForPreview) 0.55f else 1.0f
            for (i in emojiParticles.indices) {
                val spinDir = if (Random.nextBoolean()) 1f else -1f
                emojiParticles[i].apply {
                    glyph = glyphs[i % glyphs.size]
                    angle = baseStep * i + (Random.nextFloat() - 0.5f) * 0.55f
                    speed = 0.55f + Random.nextFloat() * 0.78f
                    delay = Random.nextFloat() * 0.16f
                    size = (48f + Random.nextFloat() * 36f) * config.emojiSizeScale * sizeMult
                    startRot = Random.nextFloat() * 360f
                    spinSpeed = spinDir * (140f + Random.nextFloat() * 240f) * config.emojiSpinSpeed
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

            val count = config.explosionParticleCount.coerceIn(6, 32)
            if (blastParticles.size != count) {
                blastParticles = Array(count) { BlastParticle() }
            }
            val step = (2.0 * PI / blastParticles.size).toFloat()
            for (i in blastParticles.indices) {
                val dir = if (Random.nextBoolean()) 1f else -1f
                blastParticles[i].apply {
                    angle = step * i + (Random.nextFloat() - 0.5f) * 0.35f
                    speed = 0.45f + Random.nextFloat() * 0.95f
                    size = 7f + Random.nextFloat() * 12f
                    spin = dir * (120f + Random.nextFloat() * 220f)
                    useRightSide = (i % 2 == 1)
                    isSpark = when (config.explosionParticleMode) {
                        ExplosionParticleMode.SPARKS -> true
                        ExplosionParticleMode.COLLIDING_OBJECTS -> false
                        ExplosionParticleMode.MIXED -> (i % 2 == 0)
                    }
                }
            }
        }

        var wasCancelled = false
        animator = ValueAnimator.ofFloat(0.01f, 1f).apply {
            duration = config.durationMs
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                rawProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    wasCancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!wasCancelled) {
                        isAnimating = false
                        invalidate()
                        onFinished?.invoke()
                    }
                }
            })
            start()
        }
    }

    fun stopImmediately() {
        animator?.cancel()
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
        if (w <= 0 || h <= 0) return

        val scale = max(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
        val dx = (w - bmp.width * scale) * 0.5f
        val dy = (h - bmp.height * scale) * 0.5f
        shaderMatrix.reset()
        shaderMatrix.setScale(scale, scale)
        shaderMatrix.postTranslate(dx, dy)
        bs.setLocalMatrix(shaderMatrix)
        runtimeShader?.setInputShader("uWallpaper", bs)
    }

    private fun easedProgress(t: Float): Float {
        val interp = cachedInterpolator ?: return t
        return interp.getInterpolation(t.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    }

    override fun onDraw(canvas: Canvas) {
        if (!isAnimating || width <= 0 || height <= 0) return
        val shader = runtimeShader ?: return

        val w = width.toFloat()
        val h = height.toFloat()
        val ox = if (centerOriginForPreview) w * 0.5f else w * config.originX
        val oy = if (centerOriginForPreview) h * 0.5f else h * config.originY
        val maxR = min(w, h) * 0.82f * config.radiusScale
        val glow = if (config.glowPreset == GlowPreset.NONE) 0f else config.glowIntensity
        val masterAlpha = config.masterOpacity.coerceIn(0.2f, 1.0f)
        val shaderProgress = if (config.effect == IodineEffect.EXPLOSION) rawProgress else easedProgress(rawProgress)

        val drawShader = config.effect != IodineEffect.EMOJI || config.emojiBaseRipple
        if (drawShader) {
            var paramA = 0f
            var paramB = 0f
            var paramC = 0f
            when (config.effect) {
                IodineEffect.WATER_DROP -> {
                    paramA = config.waterUnevenness
                    paramB = config.waterPockets.toFloat()
                    paramC = config.waterLinger
                }
                IodineEffect.RIPPLE -> {
                    paramA = config.rippleRings.toFloat()
                    paramB = config.rippleSharpness
                    paramC = config.rippleSpacing
                }
                IodineEffect.EMOJI -> {
                    paramA = 2f
                    paramB = 0.45f
                    paramC = 0.14f
                }
                IodineEffect.CRYSTAL -> {
                    paramA = config.crystalAngle
                    paramB = config.crystalShardSize
                    paramC = config.crystalGlint
                }
                IodineEffect.CRACKGATE -> {
                    paramA = config.crackBranches.toFloat()
                    paramB = config.crackJaggedness
                    paramC = config.crackDepth
                }
                IodineEffect.VORTEX -> {
                    paramA = config.vortexTwist
                    val sign = if (config.vortexClockwise) 1f else -1f
                    paramB = sign * config.vortexFilaments.coerceIn(2, 10)
                    paramC = config.vortexPull
                }
                IodineEffect.SHOCKWAVE -> {
                    paramA = config.shockwaveZoom
                    paramB = config.shockwaveRebounds.toFloat()
                }
                IodineEffect.EXPLOSION -> {
                    paramA = config.explosionMeetPoint.coerceIn(0.20f, 0.58f)
                    paramB = if (centerOriginForPreview) 0.55f else 1.0f
                }
                IodineEffect.FULLSCREEN -> {
                    paramA = config.fullscreenMode.toFloat()
                    paramB = config.fullscreenStretch
                }
                IodineEffect.PRISM_SPLIT -> {
                    paramA = config.prismSplitRings.toFloat()
                    paramB = config.prismSplitShear
                    paramC = config.prismSplitBoost
                }
            }

            shader.setFloatUniform("uResolution", w, h)
            shader.setFloatUniform("uOrigin", ox, oy)
            shader.setFloatUniform("uProgress", shaderProgress)
            shader.setFloatUniform("uStrength", config.strength)
            shader.setFloatUniform("uRadius", maxR)
            shader.setFloatUniform("uThickness", config.waveThickness)
            shader.setFloatUniform("uChromatic", config.chromaticSplit)
            shader.setFloatUniform("uGlow", glow)
            shader.setFloatUniform("uGlowColor", glowR, glowG, glowB)
            shader.setFloatUniform("uSeed", randomSeed)
            shader.setFloatUniform("uParamA", paramA)
            shader.setFloatUniform("uParamB", paramB)
            shader.setFloatUniform("uParamC", paramC)

            shaderPaint.alpha = (masterAlpha * 255f).toInt().coerceIn(0, 255)
            shaderPaint.shader = shader
            canvas.drawRect(0f, 0f, w, h, shaderPaint)
        }

        if (config.effect == IodineEffect.EMOJI) {
            drawEmojiBurst(canvas, ox, oy, maxR, masterAlpha)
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
        val meet = config.explosionMeetPoint.coerceIn(0.20f, 0.58f)
        val previewScale = (if (centerOriginForPreview) 0.55f else 1.0f) * config.explosionObjectScale

        if (rawProgress < meet) {
            val t = (rawProgress / meet).coerceIn(0f, 1f)
            val accel = t * t * (0.45f + 0.55f * t)
            val entryFade = (t / 0.22f).coerceIn(0f, 1f)
            val alphaInt = (config.explosionOpacity * entryFade * masterAlpha * 255f).toInt().coerceIn(0, 255)
            val arcY = -sin(t * PI.toFloat()) * 38f * previewScale

            val leftX = -20f + (ox + 20f) * accel
            val rightX = (w + 20f) - ((w + 20f) - ox) * accel
            val objY = oy + arcY
            val rot = t * 180f

            drawExplosionObject(canvas, activeLeftExplosionStyle, activeLeftEmoji, leftX, objY, rot, alphaInt, previewScale)
            drawExplosionObject(canvas, activeRightExplosionStyle, activeRightEmoji, rightX, objY, -rot, alphaInt, previewScale)
        } else if (config.explosionSparks > 0.05f) {
            val blastP = ((rawProgress - meet) / (1f - meet)).coerceIn(0f, 1f)
            val ease = 1f - (1f - blastP).pow(2.5f)
            val fade = (1f - ((blastP - 0.35f) / 0.65f).coerceIn(0f, 1f))
            val alphaInt = (fade * config.explosionSparks * masterAlpha * 255f).toInt().coerceIn(0, 255)
            val shrink = (1f - blastP * 0.45f).coerceAtLeast(0.25f)

            for (p in blastParticles) {
                val dist = 20f + maxR * 0.80f * p.speed * ease
                val sx = ox + cos(p.angle) * dist
                val sy = oy + sin(p.angle) * dist

                if (p.isSpark) {
                    shapeFillPaint.color = glowColorInt
                    shapeFillPaint.alpha = alphaInt
                    val r = p.size * previewScale * (1f - blastP * 0.65f)
                    if (r > 0.5f) {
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
                        rotation = p.spin * blastP,
                        alphaInt = alphaInt,
                        scale = 0.62f * shrink * previewScale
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
        when (style) {
            ExplosionStyle.ORBS -> {
                shapeFillPaint.color = glowColorInt
                shapeFillPaint.alpha = (alphaInt * 0.35f).toInt()
                canvas.drawCircle(x, y, 42f * scale, shapeFillPaint)
                shapeFillPaint.alpha = alphaInt
                canvas.drawCircle(x, y, 22f * scale, shapeFillPaint)
            }
            ExplosionStyle.PRISMS -> {
                shapeFillPaint.color = glowColorInt
                shapeFillPaint.alpha = alphaInt
                shapePath.reset()
                shapePath.moveTo(0f, -34f * scale)
                shapePath.lineTo(24f * scale, 0f)
                shapePath.lineTo(0f, 34f * scale)
                shapePath.lineTo(-24f * scale, 0f)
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
                val outer = 36f * scale
                val inner = 11f * scale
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
                shapeStrokePaint.strokeWidth = 5f * scale
                canvas.drawCircle(x, y, 28f * scale, shapeStrokePaint)
                shapeStrokePaint.alpha = (alphaInt * 0.45f).toInt()
                canvas.drawCircle(x, y, 42f * scale, shapeStrokePaint)
            }
            ExplosionStyle.CUSTOM_EMOJI -> {
                emojiPaint.alpha = alphaInt
                emojiPaint.textSize = 58f * scale
                canvas.save()
                canvas.translate(x, y)
                canvas.rotate(rotation * 0.5f)
                canvas.drawText(emojiGlyph, 0f, emojiPaint.textSize * 0.35f, emojiPaint)
                canvas.restore()
            }
        }
    }

    private fun drawEmojiBurst(canvas: Canvas, ox: Float, oy: Float, maxR: Float, masterAlpha: Float) {
        val travelLift = if (centerOriginForPreview) 28f else 80f
        for (p in emojiParticles) {
            val localP = ((rawProgress - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
            if (localP <= 0f) continue

            val ease = easedProgress(localP)

            val px: Float
            val py: Float
            val scaleFactor: Float
            val alphaFloat: Float

            when (config.emojiMotion) {
                EmojiMotion.CLASSIC_RIPPLE -> {
                    val dist = 35f + maxR * 0.70f * p.speed * ease
                    px = ox + cos(p.angle) * dist
                    py = oy + sin(p.angle) * dist - (ease * travelLift)
                    scaleFactor = if (localP < 0.14f) localP / 0.14f else 1f - (localP - 0.14f) * 0.18f
                    alphaFloat = 1f - ((localP - 0.55f) / 0.45f).coerceIn(0f, 1f)
                }
                EmojiMotion.TWIRL -> {
                    val spinSign = if (p.spinSpeed >= 0f) 1f else -1f
                    val dist = 28f + maxR * 0.72f * p.speed * ease
                    val swirlAngle = p.angle + ease * 2.65f * spinSign
                    px = ox + cos(swirlAngle) * dist
                    py = oy + sin(swirlAngle) * dist - (ease * travelLift * 0.6f)
                    scaleFactor = if (localP < 0.15f) localP / 0.15f else 1f - (localP - 0.15f) * 0.22f
                    alphaFloat = 1f - ((localP - 0.55f) / 0.45f).coerceIn(0f, 1f)
                }
                EmojiMotion.BLACK_HOLE -> {
                    // Clumps inward into the fingerprint sensor like a gravitational black hole
                    val pull = localP * localP * (0.35f + 0.65f * localP)
                    val startDist = maxR * 0.75f * p.speed
                    val dist = startDist * (1f - pull)
                    val vortexAngle = p.angle + pull * 3.4f
                    px = ox + cos(vortexAngle) * dist
                    py = oy + sin(vortexAngle) * dist
                    val entryFade = (localP / 0.18f).coerceIn(0f, 1f)
                    val collapseFade = 1f - ((pull - 0.80f) / 0.20f).coerceIn(0f, 1f)
                    scaleFactor = entryFade * (1.05f - pull * 0.72f)
                    alphaFloat = entryFade * collapseFade
                }
            }

            emojiPaint.alpha = (alphaFloat * masterAlpha * 255f).toInt().coerceIn(0, 255)
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(p.startRot + p.spinSpeed * localP)
            emojiPaint.textSize = (p.size * scaleFactor).coerceAtLeast(1f)
            canvas.drawText(p.glyph, 0f, emojiPaint.textSize * 0.35f, emojiPaint)
            canvas.restore()
        }
    }
}