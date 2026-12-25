package com.iodine.app

import android.content.Context
import android.graphics.Color

enum class EasingStyle(
    val label: String,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float
) {
    SILK("Silk", 0.22f, 0.90f, 0.30f, 1.0f),
    FLUID("Fluid", 0.28f, 0.78f, 0.30f, 1.0f),
    EXPRESSIVE("Crisp", 0.18f, 0.96f, 0.28f, 1.0f),
    SETTLE("Settle", 0.20f, 1.06f, 0.34f, 1.0f),
    LINEAR("Linear", 0.25f, 0.25f, 0.75f, 0.75f),
    CUSTOM("Custom", 0.22f, 0.90f, 0.30f, 1.0f)
}

enum class GlowPreset(val label: String, val fixedColor: Int?) {
    MATERIAL_YOU("Material You", null),
    ICE_CYAN("Ice Water", Color.rgb(125, 232, 255)),
    PURE_WHITE("Glass White", Color.rgb(255, 255, 255)),
    IODINE_VIOLET("Iodine", Color.rgb(176, 144, 255)),
    NEON_MINT("Mint", Color.rgb(115, 248, 202)),
    AMBER("Amber", Color.rgb(255, 198, 120)),
    ROSE("Rose", Color.rgb(255, 142, 186)),
    NONE("Pure Glass", Color.BLACK)
}

enum class ExplosionStyle(val label: String) {
    ORBS("Glowing Orbs"),
    PRISMS("Crystal Shards"),
    STARS("Starburst"),
    RINGS("Energy Rings"),
    CUSTOM_EMOJI("Custom Emoji")
}

enum class ExplosionParticleMode(val label: String) {
    MIXED("Objects + Sparks"),
    COLLIDING_OBJECTS("Objects Only"),
    SPARKS("Sparks Only")
}

enum class EmojiMotion(val label: String, val subtitle: String) {
    FLOAT("Float", "Calm buoyant balloon rise with gentle sway & twist"),
    CLASSIC_RIPPLE("Ripple", "Smooth outward burst riding a glass wave"),
    TWIRL("Twirl", "Silky spiral blooming smoothly from the center")
}

enum class EmojiFadeStyle(val label: String) {
    SOFT("Soft Fade"),
    SHRINK("Shrink Out"),
    POP("Gentle Pop"),
    DRIFT_OUT("Drift & Fade")
}

data class IodineConfig(
    val enabled: Boolean = true,
    val instantTouchEnabled: Boolean = true,
    val autoPauseProtected: Boolean = true,
    val swipeKillSwitch: Boolean = true,
    val originX: Float = 0.50f,
    val originY: Float = 0.815f,

    // Core feel — regular, balanced, crisp and silky out of the box
    val effect: IodineEffect = IodineEffect.WATER_DROP,
    val masterOpacity: Float = 1.0f,
    val strength: Float = 1.0f,
    val durationMs: Long = 920L,
    val radiusScale: Float = 1.14f,
    val waveThickness: Float = 1.0f,
    val chromaticSplit: Float = 0.12f,
    val easingStyle: EasingStyle = EasingStyle.SILK,
    val bezierX1: Float = 0.22f,
    val bezierY1: Float = 0.90f,
    val bezierX2: Float = 0.30f,
    val bezierY2: Float = 1.0f,
    val glowPreset: GlowPreset = GlowPreset.MATERIAL_YOU,
    val glowIntensity: Float = 0.30f,

    // Fine OLED micro-grain — crisp & subtle, never muddy
    val grainIntensity: Float = 0.15f,
    val grainScale: Float = 1.15f,
    val grainShimmer: Boolean = true,

    // Water Drop
    val waterUnevenness: Float = 0.36f,
    val waterPockets: Int = 5,
    val waterLinger: Float = 0.74f,
    val waterGloss: Float = 0.95f,

    // Liquid Ripple
    val rippleRings: Int = 3,
    val rippleSpacing: Float = 0.14f,
    val rippleSharpness: Float = 0.52f,
    val rippleDamping: Float = 0.65f,

    // Crystal
    val crystalAngle: Float = 0.0f,
    val crystalShardSize: Float = 38f,
    val crystalGlint: Float = 0.90f,
    val crystalFrost: Float = 0.40f,

    // Vortex
    val vortexTwist: Float = 1.10f,
    val vortexFilaments: Int = 5,
    val vortexClockwise: Boolean = true,
    val vortexPull: Float = 0.16f,

    // Shockwave
    val shockwaveZoom: Float = 0.68f,
    val shockwaveRebounds: Int = 2,
    val shockwaveClarity: Float = 0.80f,

    // Explosion
    val explosionRandom: Boolean = true,
    val explosionStyle: ExplosionStyle = ExplosionStyle.CUSTOM_EMOJI,
    val explosionCustomEmojis: String = "⚡💥",
    val explosionOpacity: Float = 0.78f,
    val explosionMeetPoint: Float = 0.34f,
    val explosionObjectScale: Float = 1.0f,
    val explosionParticleMode: ExplosionParticleMode = ExplosionParticleMode.MIXED,
    val explosionSparks: Float = 0.88f,
    val explosionParticleCount: Int = 20,
    val explosionFlash: Float = 0.65f,

    // Fullscreen
    val fullscreenMode: Int = 0,
    val fullscreenStretch: Float = 1.08f,
    val fullscreenShimmer: Float = 0.52f,

    // Emoji — calm physical float speed decoupled from disappear timing
    val emojiMotion: EmojiMotion = EmojiMotion.FLOAT,
    val emojiFadeStyle: EmojiFadeStyle = EmojiFadeStyle.SOFT,
    val emojiDisappearAt: Float = 0.62f,
    val emojiFadeLength: Float = 0.22f,
    val customEmoji: String = "💧✨🫧",
    val emojiCount: Int = 14,
    val emojiSizeScale: Float = 1.0f,
    val emojiSpinSpeed: Float = 0.65f,
    val emojiFloatSway: Float = 0.90f,
    val emojiFloatHeight: Float = 0.95f,
    val emojiSpread: Float = 1.0f,
    val emojiGlowHalo: Boolean = true,
    val emojiBaseRipple: Boolean = true,

    val wallpaperVersion: Long = 0L
)

object IodinePrefs {
    private const val PREFS_NAME = "iodine_prefs"

    private fun Float.safeIn(minVal: Float, maxVal: Float, fallback: Float): Float {
        return if (this.isFinite()) this.coerceIn(minVal, maxVal) else fallback
    }

    fun load(context: Context): IodineConfig {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Safely migrates away from any removed effect (e.g. PRISM_SPLIT / CRACKGATE)
        val effect = IodineEffect.entries.firstOrNull {
            it.name == sp.getString("effect", null)
        } ?: IodineEffect.WATER_DROP

        val easingStyle = EasingStyle.entries.firstOrNull {
            it.name == sp.getString("easingStyle", null)
        } ?: EasingStyle.SILK

        val glowPreset = GlowPreset.entries.firstOrNull {
            it.name == sp.getString("glowPreset", null)
        } ?: GlowPreset.MATERIAL_YOU

        val explosionStyle = ExplosionStyle.entries.firstOrNull {
            it.name == sp.getString("explosionStyle", null)
        } ?: ExplosionStyle.CUSTOM_EMOJI

        val explosionParticleMode = ExplosionParticleMode.entries.firstOrNull {
            it.name == sp.getString("explosionParticleMode", null)
        } ?: ExplosionParticleMode.MIXED

        // Safely migrates away from any removed motion (e.g. BLACK_HOLE -> FLOAT)
        val emojiMotion = EmojiMotion.entries.firstOrNull {
            it.name == sp.getString("emojiMotion", null)
        } ?: EmojiMotion.FLOAT

        val emojiFadeStyle = EmojiFadeStyle.entries.firstOrNull {
            it.name == sp.getString("emojiFadeStyle", null)
        } ?: EmojiFadeStyle.SOFT

        // Safe migration if upgrading from an earlier build that used emojiFadeStart
        val defaultDisappear = if (sp.contains("emojiDisappearAt")) {
            sp.getFloat("emojiDisappearAt", 0.62f)
        } else if (sp.contains("emojiFadeStart")) {
            (sp.getFloat("emojiFadeStart", 0.42f) + 0.22f)
        } else {
            0.62f
        }

        return IodineConfig(
            enabled = sp.getBoolean("enabled", true),
            instantTouchEnabled = sp.getBoolean("instantTouchEnabled", true),
            autoPauseProtected = sp.getBoolean("autoPauseProtected", true),
            swipeKillSwitch = sp.getBoolean("swipeKillSwitch", true),
            originX = sp.getFloat("originX", 0.50f).safeIn(0.20f, 0.80f, 0.50f),
            originY = sp.getFloat("originY", 0.815f).safeIn(0.60f, 0.96f, 0.815f),

            effect = effect,
            masterOpacity = sp.getFloat("masterOpacity", 1.0f).safeIn(0.25f, 1.0f, 1.0f),
            strength = sp.getFloat("strength", 1.0f).safeIn(0.3f, 2.2f, 1.0f),
            durationMs = sp.getLong("durationMs", 920L).coerceIn(450L, 1800L),
            radiusScale = sp.getFloat("radiusScale", 1.14f).safeIn(0.55f, 1.8f, 1.14f),
            waveThickness = sp.getFloat("waveThickness", 1.0f).safeIn(0.5f, 1.8f, 1.0f),
            chromaticSplit = sp.getFloat("chromaticSplit", 0.12f).safeIn(0f, 0.75f, 0.12f),
            easingStyle = easingStyle,
            bezierX1 = sp.getFloat("bezierX1", easingStyle.x1).safeIn(0.02f, 0.98f, easingStyle.x1),
            bezierY1 = sp.getFloat("bezierY1", easingStyle.y1).safeIn(-0.20f, 1.20f, easingStyle.y1),
            bezierX2 = sp.getFloat("bezierX2", easingStyle.x2).safeIn(0.02f, 0.98f, easingStyle.x2),
            bezierY2 = sp.getFloat("bezierY2", easingStyle.y2).safeIn(-0.20f, 1.20f, easingStyle.y2),
            glowPreset = glowPreset,
            glowIntensity = sp.getFloat("glowIntensity", 0.30f).safeIn(0f, 1f, 0.30f),

            grainIntensity = sp.getFloat("grainIntensity", 0.15f).safeIn(0f, 1f, 0.15f),
            grainScale = sp.getFloat("grainScale", 1.15f).safeIn(0.7f, 3.0f, 1.15f),
            grainShimmer = sp.getBoolean("grainShimmer", true),

            waterUnevenness = sp.getFloat("waterUnevenness", 0.36f).safeIn(0f, 1.3f, 0.36f),
            waterPockets = sp.getInt("waterPockets", 5).coerceIn(0, 8),
            waterLinger = sp.getFloat("waterLinger", 0.74f).safeIn(0.2f, 1.0f, 0.74f),
            waterGloss = sp.getFloat("waterGloss", 0.95f).safeIn(0f, 1.4f, 0.95f),

            rippleRings = sp.getInt("rippleRings", 3).coerceIn(1, 6),
            rippleSpacing = sp.getFloat("rippleSpacing", 0.14f).safeIn(0.06f, 0.24f, 0.14f),
            rippleSharpness = sp.getFloat("rippleSharpness", 0.52f).safeIn(0f, 1f, 0.52f),
            rippleDamping = sp.getFloat("rippleDamping", 0.65f).safeIn(0f, 1f, 0.65f),

            crystalAngle = sp.getFloat("crystalAngle", 0.0f).safeIn(0f, 6.2832f, 0f),
            crystalShardSize = sp.getFloat("crystalShardSize", 38f).safeIn(14f, 60f, 38f),
            crystalGlint = sp.getFloat("crystalGlint", 0.90f).safeIn(0f, 1.2f, 0.90f),
            crystalFrost = sp.getFloat("crystalFrost", 0.40f).safeIn(0f, 1f, 0.40f),

            vortexTwist = sp.getFloat("vortexTwist", 1.10f).safeIn(0.4f, 3.0f, 1.10f),
            vortexFilaments = sp.getInt("vortexFilaments", 5).coerceIn(2, 10),
            vortexClockwise = sp.getBoolean("vortexClockwise", true),
            vortexPull = sp.getFloat("vortexPull", 0.16f).safeIn(-1.0f, 1.0f, 0.16f),

            shockwaveZoom = sp.getFloat("shockwaveZoom", 0.68f).safeIn(0f, 1.3f, 0.68f),
            shockwaveRebounds = sp.getInt("shockwaveRebounds", 2).coerceIn(0, 3),
            shockwaveClarity = sp.getFloat("shockwaveClarity", 0.80f).safeIn(0f, 1f, 0.80f),

            explosionRandom = sp.getBoolean("explosionRandom", true),
            explosionStyle = explosionStyle,
            explosionCustomEmojis = sp.getString("explosionCustomEmojis", "⚡💥") ?: "⚡💥",
            explosionOpacity = sp.getFloat("explosionOpacity", 0.78f).safeIn(0.15f, 0.95f, 0.78f),
            explosionMeetPoint = sp.getFloat("explosionMeetPoint", 0.34f).safeIn(0.22f, 0.54f, 0.34f),
            explosionObjectScale = sp.getFloat("explosionObjectScale", 1.0f).safeIn(0.6f, 1.6f, 1.0f),
            explosionParticleMode = explosionParticleMode,
            explosionSparks = sp.getFloat("explosionSparks", 0.88f).safeIn(0f, 1f, 0.88f),
            explosionParticleCount = sp.getInt("explosionParticleCount", 20).coerceIn(6, 36),
            explosionFlash = sp.getFloat("explosionFlash", 0.65f).safeIn(0f, 1.2f, 0.65f),

            fullscreenMode = sp.getInt("fullscreenMode", 0).coerceIn(0, 3),
            fullscreenStretch = sp.getFloat("fullscreenStretch", 1.08f).safeIn(0.55f, 2.2f, 1.08f),
            fullscreenShimmer = sp.getFloat("fullscreenShimmer", 0.52f).safeIn(0f, 1f, 0.52f),

            emojiMotion = emojiMotion,
            emojiFadeStyle = emojiFadeStyle,
            emojiDisappearAt = defaultDisappear.safeIn(0.18f, 0.98f, 0.62f),
            emojiFadeLength = sp.getFloat("emojiFadeLength", 0.22f).safeIn(0.05f, 0.45f, 0.22f),
            customEmoji = sp.getString("customEmoji", "💧✨🫧") ?: "💧✨🫧",
            emojiCount = sp.getInt("emojiCount", 14).coerceIn(4, 30),
            emojiSizeScale = sp.getFloat("emojiSizeScale", 1.0f).safeIn(0.55f, 1.7f, 1.0f),
            emojiSpinSpeed = sp.getFloat("emojiSpinSpeed", 0.65f).safeIn(0f, 2.5f, 0.65f),
            emojiFloatSway = sp.getFloat("emojiFloatSway", 0.90f).safeIn(0f, 2.0f, 0.90f),
            emojiFloatHeight = sp.getFloat("emojiFloatHeight", 0.95f).safeIn(0.4f, 1.8f, 0.95f),
            emojiSpread = sp.getFloat("emojiSpread", 1.0f).safeIn(0.4f, 1.8f, 1.0f),
            emojiGlowHalo = sp.getBoolean("emojiGlowHalo", true),
            emojiBaseRipple = sp.getBoolean("emojiBaseRipple", true),

            wallpaperVersion = sp.getLong("wallpaperVersion", 0L)
        )
    }

    fun save(context: Context, config: IodineConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", config.enabled)
            .putBoolean("instantTouchEnabled", config.instantTouchEnabled)
            .putBoolean("autoPauseProtected", config.autoPauseProtected)
            .putBoolean("swipeKillSwitch", config.swipeKillSwitch)
            .putFloat("originX", config.originX.safeIn(0.20f, 0.80f, 0.50f))
            .putFloat("originY", config.originY.safeIn(0.60f, 0.96f, 0.815f))
            .putString("effect", config.effect.name)
            .putFloat("masterOpacity", config.masterOpacity.safeIn(0.25f, 1.0f, 1.0f))
            .putFloat("strength", config.strength.safeIn(0.3f, 2.2f, 1.0f))
            .putLong("durationMs", config.durationMs.coerceIn(450L, 1800L))
            .putFloat("radiusScale", config.radiusScale.safeIn(0.55f, 1.8f, 1.14f))
            .putFloat("waveThickness", config.waveThickness.safeIn(0.5f, 1.8f, 1.0f))
            .putFloat("chromaticSplit", config.chromaticSplit.safeIn(0f, 0.75f, 0.12f))
            .putString("easingStyle", config.easingStyle.name)
            .putFloat("bezierX1", config.bezierX1.safeIn(0.02f, 0.98f, 0.22f))
            .putFloat("bezierY1", config.bezierY1.safeIn(-0.20f, 1.20f, 0.90f))
            .putFloat("bezierX2", config.bezierX2.safeIn(0.02f, 0.98f, 0.30f))
            .putFloat("bezierY2", config.bezierY2.safeIn(-0.20f, 1.20f, 1.0f))
            .putString("glowPreset", config.glowPreset.name)
            .putFloat("glowIntensity", config.glowIntensity.safeIn(0f, 1f, 0.30f))
            .putFloat("grainIntensity", config.grainIntensity.safeIn(0f, 1f, 0.15f))
            .putFloat("grainScale", config.grainScale.safeIn(0.7f, 3.0f, 1.15f))
            .putBoolean("grainShimmer", config.grainShimmer)
            .putFloat("waterUnevenness", config.waterUnevenness.safeIn(0f, 1.3f, 0.36f))
            .putInt("waterPockets", config.waterPockets.coerceIn(0, 8))
            .putFloat("waterLinger", config.waterLinger.safeIn(0.2f, 1.0f, 0.74f))
            .putFloat("waterGloss", config.waterGloss.safeIn(0f, 1.4f, 0.95f))
            .putInt("rippleRings", config.rippleRings.coerceIn(1, 6))
            .putFloat("rippleSpacing", config.rippleSpacing.safeIn(0.06f, 0.24f, 0.14f))
            .putFloat("rippleSharpness", config.rippleSharpness.safeIn(0f, 1f, 0.52f))
            .putFloat("rippleDamping", config.rippleDamping.safeIn(0f, 1f, 0.65f))
            .putFloat("crystalAngle", config.crystalAngle.safeIn(0f, 6.2832f, 0f))
            .putFloat("crystalShardSize", config.crystalShardSize.safeIn(14f, 60f, 38f))
            .putFloat("crystalGlint", config.crystalGlint.safeIn(0f, 1.2f, 0.90f))
            .putFloat("crystalFrost", config.crystalFrost.safeIn(0f, 1f, 0.40f))
            .putFloat("vortexTwist", config.vortexTwist.safeIn(0.4f, 3.0f, 1.10f))
            .putInt("vortexFilaments", config.vortexFilaments.coerceIn(2, 10))
            .putBoolean("vortexClockwise", config.vortexClockwise)
            .putFloat("vortexPull", config.vortexPull.safeIn(-1.0f, 1.0f, 0.16f))
            .putFloat("shockwaveZoom", config.shockwaveZoom.safeIn(0f, 1.3f, 0.68f))
            .putInt("shockwaveRebounds", config.shockwaveRebounds.coerceIn(0, 3))
            .putFloat("shockwaveClarity", config.shockwaveClarity.safeIn(0f, 1f, 0.80f))
            .putBoolean("explosionRandom", config.explosionRandom)
            .putString("explosionStyle", config.explosionStyle.name)
            .putString("explosionCustomEmojis", config.explosionCustomEmojis)
            .putFloat("explosionOpacity", config.explosionOpacity.safeIn(0.15f, 0.95f, 0.78f))
            .putFloat("explosionMeetPoint", config.explosionMeetPoint.safeIn(0.22f, 0.54f, 0.34f))
            .putFloat("explosionObjectScale", config.explosionObjectScale.safeIn(0.6f, 1.6f, 1.0f))
            .putString("explosionParticleMode", config.explosionParticleMode.name)
            .putFloat("explosionSparks", config.explosionSparks.safeIn(0f, 1f, 0.88f))
            .putInt("explosionParticleCount", config.explosionParticleCount.coerceIn(6, 36))
            .putFloat("explosionFlash", config.explosionFlash.safeIn(0f, 1.2f, 0.65f))
            .putInt("fullscreenMode", config.fullscreenMode.coerceIn(0, 3))
            .putFloat("fullscreenStretch", config.fullscreenStretch.safeIn(0.55f, 2.2f, 1.08f))
            .putFloat("fullscreenShimmer", config.fullscreenShimmer.safeIn(0f, 1f, 0.52f))
            .putString("emojiMotion", config.emojiMotion.name)
            .putString("emojiFadeStyle", config.emojiFadeStyle.name)
            .putFloat("emojiDisappearAt", config.emojiDisappearAt.safeIn(0.18f, 0.98f, 0.62f))
            .putFloat("emojiFadeLength", config.emojiFadeLength.safeIn(0.05f, 0.45f, 0.22f))
            .putString("customEmoji", config.customEmoji)
            .putInt("emojiCount", config.emojiCount.coerceIn(4, 30))
            .putFloat("emojiSizeScale", config.emojiSizeScale.safeIn(0.55f, 1.7f, 1.0f))
            .putFloat("emojiSpinSpeed", config.emojiSpinSpeed.safeIn(0f, 2.5f, 0.65f))
            .putFloat("emojiFloatSway", config.emojiFloatSway.safeIn(0f, 2.0f, 0.90f))
            .putFloat("emojiFloatHeight", config.emojiFloatHeight.safeIn(0.4f, 1.8f, 0.95f))
            .putFloat("emojiSpread", config.emojiSpread.safeIn(0.4f, 1.8f, 1.0f))
            .putBoolean("emojiGlowHalo", config.emojiGlowHalo)
            .putBoolean("emojiBaseRipple", config.emojiBaseRipple)
            .putLong("wallpaperVersion", config.wallpaperVersion)
            .apply()
    }
}