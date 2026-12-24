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
    SNAPPY("Snappy", 0.16f, 1.0f, 0.30f, 1.0f),
    SMOOTH("Smooth", 0.35f, 0.0f, 0.25f, 1.0f),
    BOUNCE("Liquid", 0.22f, 1.22f, 0.36f, 1.0f),
    LINEAR("Linear", 0.25f, 0.25f, 0.75f, 0.75f),
    CUSTOM("Custom", 0.20f, 0.90f, 0.30f, 1.0f)
}

enum class GlowPreset(val label: String, val fixedColor: Int?) {
    MATERIAL_YOU("Material You", null),
    ICE_CYAN("Ice Water", Color.rgb(110, 225, 255)),
    PURE_WHITE("Glass White", Color.rgb(255, 255, 255)),
    IODINE_VIOLET("Iodine", Color.rgb(168, 130, 255)),
    NEON_MINT("Mint", Color.rgb(100, 255, 195)),
    AMBER("Amber", Color.rgb(255, 185, 95)),
    ROSE("Rose", Color.rgb(255, 130, 175)),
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
    MIXED("Colliding + Sparks"),
    COLLIDING_OBJECTS("Colliding Only"),
    SPARKS("Sparks Only")
}

enum class EmojiMotion(val label: String) {
    CLASSIC_RIPPLE("Classic Ripple"),
    TWIRL("Vortex Twirl"),
    BLACK_HOLE("Black Hole")
}

data class IodineConfig(
    val enabled: Boolean = true,
    val instantTouchEnabled: Boolean = true,
    val autoPauseProtected: Boolean = true,
    val swipeKillSwitch: Boolean = true,
    val originX: Float = 0.50f,
    val originY: Float = 0.815f,

    val effect: IodineEffect = IodineEffect.WATER_DROP,
    val masterOpacity: Float = 1.0f,
    val strength: Float = 1.25f,
    val durationMs: Long = 580L,
    val radiusScale: Float = 1.15f,
    val waveThickness: Float = 1.0f,
    val chromaticSplit: Float = 0.35f,
    val easingStyle: EasingStyle = EasingStyle.SNAPPY,
    val bezierX1: Float = 0.16f,
    val bezierY1: Float = 1.0f,
    val bezierX2: Float = 0.30f,
    val bezierY2: Float = 1.0f,
    val glowPreset: GlowPreset = GlowPreset.MATERIAL_YOU,
    val glowIntensity: Float = 0.40f,

    // Water Drop
    val waterUnevenness: Float = 0.75f,
    val waterPockets: Int = 5,
    val waterLinger: Float = 0.75f,

    // Liquid Ripple
    val rippleRings: Int = 3,
    val rippleSpacing: Float = 0.12f,
    val rippleSharpness: Float = 0.55f,

    // Crystal
    val crystalAngle: Float = 0.0f,
    val crystalShardSize: Float = 30f,
    val crystalGlint: Float = 0.90f,

    // Crackgate
    val crackBranches: Int = 12,
    val crackJaggedness: Float = 0.75f,
    val crackDepth: Float = 1.0f,

    // Vortex
    val vortexTwist: Float = 1.5f,
    val vortexFilaments: Int = 5,
    val vortexClockwise: Boolean = true,
    val vortexPull: Float = 0.2f,

    // Shockwave
    val shockwaveZoom: Float = 0.75f,
    val shockwaveRebounds: Int = 1,

    // Explosion
    val explosionRandom: Boolean = true,
    val explosionStyle: ExplosionStyle = ExplosionStyle.CUSTOM_EMOJI,
    val explosionCustomEmojis: String = "⚡💥",
    val explosionOpacity: Float = 0.55f,
    val explosionMeetPoint: Float = 0.36f,
    val explosionObjectScale: Float = 1.0f,
    val explosionParticleMode: ExplosionParticleMode = ExplosionParticleMode.MIXED,
    val explosionSparks: Float = 0.90f,
    val explosionParticleCount: Int = 18,

    // Fullscreen
    val fullscreenMode: Int = 0,
    val fullscreenStretch: Float = 1.1f,

    // Prism Split
    val prismSplitRings: Int = 2,
    val prismSplitShear: Float = 0.45f,
    val prismSplitBoost: Float = 1.0f,

    // Emoji
    val emojiMotion: EmojiMotion = EmojiMotion.CLASSIC_RIPPLE,
    val customEmoji: String = "💧✨",
    val emojiCount: Int = 14,
    val emojiSizeScale: Float = 1.0f,
    val emojiSpinSpeed: Float = 1.0f,
    val emojiBaseRipple: Boolean = true,

    val wallpaperVersion: Long = 0L
)

object IodinePrefs {
    private const val PREFS_NAME = "iodine_prefs"

    fun load(context: Context): IodineConfig {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effect = IodineEffect.entries.firstOrNull {
            it.name == sp.getString("effect", null)
        } ?: IodineEffect.WATER_DROP
        val easingStyle = EasingStyle.entries.firstOrNull {
            it.name == sp.getString("easingStyle", null)
        } ?: EasingStyle.SNAPPY
        val glowPreset = GlowPreset.entries.firstOrNull {
            it.name == sp.getString("glowPreset", null)
        } ?: GlowPreset.MATERIAL_YOU
        val explosionStyle = ExplosionStyle.entries.firstOrNull {
            it.name == sp.getString("explosionStyle", null)
        } ?: ExplosionStyle.CUSTOM_EMOJI
        val explosionParticleMode = ExplosionParticleMode.entries.firstOrNull {
            it.name == sp.getString("explosionParticleMode", null)
        } ?: ExplosionParticleMode.MIXED
        val emojiMotion = EmojiMotion.entries.firstOrNull {
            it.name == sp.getString("emojiMotion", null)
        } ?: EmojiMotion.CLASSIC_RIPPLE

        return IodineConfig(
            enabled = sp.getBoolean("enabled", true),
            instantTouchEnabled = sp.getBoolean("instantTouchEnabled", true),
            autoPauseProtected = sp.getBoolean("autoPauseProtected", true),
            swipeKillSwitch = sp.getBoolean("swipeKillSwitch", true),
            originX = sp.getFloat("originX", 0.50f),
            originY = sp.getFloat("originY", 0.815f),

            effect = effect,
            masterOpacity = sp.getFloat("masterOpacity", 1.0f),
            strength = sp.getFloat("strength", 1.25f),
            durationMs = sp.getLong("durationMs", 580L),
            radiusScale = sp.getFloat("radiusScale", 1.15f),
            waveThickness = sp.getFloat("waveThickness", 1.0f),
            chromaticSplit = sp.getFloat("chromaticSplit", 0.35f),
            easingStyle = easingStyle,
            bezierX1 = sp.getFloat("bezierX1", easingStyle.x1),
            bezierY1 = sp.getFloat("bezierY1", easingStyle.y1),
            bezierX2 = sp.getFloat("bezierX2", easingStyle.x2),
            bezierY2 = sp.getFloat("bezierY2", easingStyle.y2),
            glowPreset = glowPreset,
            glowIntensity = sp.getFloat("glowIntensity", 0.40f),

            waterUnevenness = sp.getFloat("waterUnevenness", 0.75f),
            waterPockets = sp.getInt("waterPockets", 5),
            waterLinger = sp.getFloat("waterLinger", 0.75f),

            rippleRings = sp.getInt("rippleRings", 3),
            rippleSpacing = sp.getFloat("rippleSpacing", 0.12f),
            rippleSharpness = sp.getFloat("rippleSharpness", 0.55f),

            crystalAngle = sp.getFloat("crystalAngle", 0.0f),
            crystalShardSize = sp.getFloat("crystalShardSize", 30f),
            crystalGlint = sp.getFloat("crystalGlint", 0.90f),

            crackBranches = sp.getInt("crackBranches", 12),
            crackJaggedness = sp.getFloat("crackJaggedness", 0.75f),
            crackDepth = sp.getFloat("crackDepth", 1.0f),

            vortexTwist = sp.getFloat("vortexTwist", 1.5f),
            vortexFilaments = sp.getInt("vortexFilaments", 5),
            vortexClockwise = sp.getBoolean("vortexClockwise", true),
            vortexPull = sp.getFloat("vortexPull", 0.2f),

            shockwaveZoom = sp.getFloat("shockwaveZoom", 0.75f),
            shockwaveRebounds = sp.getInt("shockwaveRebounds", 1),

            explosionRandom = sp.getBoolean("explosionRandom", true),
            explosionStyle = explosionStyle,
            explosionCustomEmojis = sp.getString("explosionCustomEmojis", "⚡💥") ?: "⚡💥",
            explosionOpacity = sp.getFloat("explosionOpacity", 0.55f),
            explosionMeetPoint = sp.getFloat("explosionMeetPoint", 0.36f),
            explosionObjectScale = sp.getFloat("explosionObjectScale", 1.0f),
            explosionParticleMode = explosionParticleMode,
            explosionSparks = sp.getFloat("explosionSparks", 0.90f),
            explosionParticleCount = sp.getInt("explosionParticleCount", 18),

            fullscreenMode = sp.getInt("fullscreenMode", 0),
            fullscreenStretch = sp.getFloat("fullscreenStretch", 1.1f),

            prismSplitRings = sp.getInt("prismSplitRings", 2),
            prismSplitShear = sp.getFloat("prismSplitShear", 0.45f),
            prismSplitBoost = sp.getFloat("prismSplitBoost", 1.0f),

            emojiMotion = emojiMotion,
            customEmoji = sp.getString("customEmoji", "💧✨") ?: "💧✨",
            emojiCount = sp.getInt("emojiCount", 14),
            emojiSizeScale = sp.getFloat("emojiSizeScale", 1.0f),
            emojiSpinSpeed = sp.getFloat("emojiSpinSpeed", 1.0f),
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
            .putFloat("originX", config.originX)
            .putFloat("originY", config.originY)
            .putString("effect", config.effect.name)
            .putFloat("masterOpacity", config.masterOpacity)
            .putFloat("strength", config.strength)
            .putLong("durationMs", config.durationMs)
            .putFloat("radiusScale", config.radiusScale)
            .putFloat("waveThickness", config.waveThickness)
            .putFloat("chromaticSplit", config.chromaticSplit)
            .putString("easingStyle", config.easingStyle.name)
            .putFloat("bezierX1", config.bezierX1)
            .putFloat("bezierY1", config.bezierY1)
            .putFloat("bezierX2", config.bezierX2)
            .putFloat("bezierY2", config.bezierY2)
            .putString("glowPreset", config.glowPreset.name)
            .putFloat("glowIntensity", config.glowIntensity)
            .putFloat("waterUnevenness", config.waterUnevenness)
            .putInt("waterPockets", config.waterPockets)
            .putFloat("waterLinger", config.waterLinger)
            .putInt("rippleRings", config.rippleRings)
            .putFloat("rippleSpacing", config.rippleSpacing)
            .putFloat("rippleSharpness", config.rippleSharpness)
            .putFloat("crystalAngle", config.crystalAngle)
            .putFloat("crystalShardSize", config.crystalShardSize)
            .putFloat("crystalGlint", config.crystalGlint)
            .putInt("crackBranches", config.crackBranches)
            .putFloat("crackJaggedness", config.crackJaggedness)
            .putFloat("crackDepth", config.crackDepth)
            .putFloat("vortexTwist", config.vortexTwist)
            .putInt("vortexFilaments", config.vortexFilaments)
            .putBoolean("vortexClockwise", config.vortexClockwise)
            .putFloat("vortexPull", config.vortexPull)
            .putFloat("shockwaveZoom", config.shockwaveZoom)
            .putInt("shockwaveRebounds", config.shockwaveRebounds)
            .putBoolean("explosionRandom", config.explosionRandom)
            .putString("explosionStyle", config.explosionStyle.name)
            .putString("explosionCustomEmojis", config.explosionCustomEmojis)
            .putFloat("explosionOpacity", config.explosionOpacity)
            .putFloat("explosionMeetPoint", config.explosionMeetPoint)
            .putFloat("explosionObjectScale", config.explosionObjectScale)
            .putString("explosionParticleMode", config.explosionParticleMode.name)
            .putFloat("explosionSparks", config.explosionSparks)
            .putInt("explosionParticleCount", config.explosionParticleCount)
            .putInt("fullscreenMode", config.fullscreenMode)
            .putFloat("fullscreenStretch", config.fullscreenStretch)
            .putInt("prismSplitRings", config.prismSplitRings)
            .putFloat("prismSplitShear", config.prismSplitShear)
            .putFloat("prismSplitBoost", config.prismSplitBoost)
            .putString("emojiMotion", config.emojiMotion.name)
            .putString("customEmoji", config.customEmoji)
            .putInt("emojiCount", config.emojiCount)
            .putFloat("emojiSizeScale", config.emojiSizeScale)
            .putFloat("emojiSpinSpeed", config.emojiSpinSpeed)
            .putBoolean("emojiBaseRipple", config.emojiBaseRipple)
            .putLong("wallpaperVersion", config.wallpaperVersion)
            .apply()
    }
}