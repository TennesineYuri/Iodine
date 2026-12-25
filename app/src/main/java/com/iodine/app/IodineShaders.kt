package com.iodine.app

import android.graphics.RuntimeShader

enum class IodineEffect(val label: String, val subtitle: String, val monogram: String) {
    WATER_DROP("Water Drop", "Crystal meniscus ring, convex lens & dew beads", "WD"),
    RIPPLE("Liquid Ripple", "Clean phase-locked glass ripples on still water", "LR"),
    CRYSTAL("Crystal", "Diamond-cut sapphire facets & crisp bevel glint", "CR"),
    VORTEX("Vortex", "Precision aperture swirl with brushed-glass sheen", "VX"),
    SHOCKWAVE("Shockwave", "Razor-crisp sonic glass wall & echo rings", "SW"),
    EXPLOSION("Explosion", "Sculpted arc collision into crisp light burst", "EX"),
    FULLSCREEN("Fullscreen", "Liquid-glass horizon lens across the display", "FS"),
    EMOJI("Emoji", "Balloon float, ripple, twirl & black-hole burst", "EM")
}

object IodineShaders {

    private const val COMMON_GLSL = """
        uniform shader uWallpaper;
        uniform float2 uResolution;
        uniform float2 uOrigin;
        uniform float uProgress;
        uniform float uStrength;
        uniform float uRadius;
        uniform float uThickness;
        uniform float uChromatic;
        uniform float uGlow;
        uniform float3 uGlowColor;
        uniform float uSeed;
        uniform float uGrain;
        uniform float uGrainScale;
        uniform float uGrainTime;
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;
        uniform float uParamD;

        float hash21(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float2 hash22(float2 p) {
            float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.xx + p3.yz) * p3.zy);
        }

        float valueNoise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            float2 u = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + float2(1.0, 0.0));
            float c = hash21(i + float2(0.0, 1.0));
            float d = hash21(i + float2(1.0, 1.0));
            return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
        }

        // Tactile OLED micro-grain — skips expensive noise when grain is off
        half3 applyTactileGrain(half3 col, float2 fragCoord, float energy) {
            float dither = (hash21(fragCoord + uSeed * 9.1) - 0.5) * 0.005;
            if (uGrain <= 0.004) {
                return clamp(col + half3(dither), 0.0, 1.0);
            }
            float scale = max(uGrainScale, 0.70);
            float2 uv = fragCoord / scale;
            float2 drift = float2(uGrainTime * 17.3, uGrainTime * 11.1) + uSeed * 37.0;
            float fine = hash21(floor(uv) + floor(drift)) - 0.5;
            float velvet = valueNoise(uv * 0.36 + drift * 0.05) - 0.5;
            float g = fine * 0.70 + velvet * 0.40;
            float e = clamp(energy, 0.0, 1.0);
            float amp = uGrain * (0.030 + 0.110 * e);
            return clamp(col + half3(g * amp + dither), 0.0, 1.0);
        }

        // Soft thumb-contact confirmation bloom right at t = 0..0.30
        float contactPulse(float dist, float p) {
            float r = mix(20.0, 92.0, smoothstep(0.0, 0.28, p));
            float core = exp(-(dist * dist) / max(r * r, 1.0));
            float life = 1.0 - smoothstep(0.04, 0.30, p);
            return core * life;
        }

        // Sharp ring highlight giving liquid glass subtle Fresnel rim thickness
        float glassRim(float d, float width) {
            float w = max(width, 2.2);
            return exp(-(d * d) / (w * w));
        }

        // Prevents extreme strength sliders from tearing wallpaper borders
        float2 clampShift(float2 s, float maxPx) {
            float len = length(s);
            if (len <= maxPx || len < 0.001) return s;
            return s * (maxPx / len);
        }

        half3 sampleWallpaper(float2 coord) {
            float2 maxC = max(uResolution - 1.0, float2(0.0));
            return uWallpaper.eval(clamp(coord, float2(0.0), maxC)).rgb;
        }

        // Single texture fetch when edge fringing is negligible (huge GPU win)
        half3 sampleChromatic(float2 baseCoord, float2 splitVec, float splitAmt) {
            float2 maxC = max(uResolution - 1.0, float2(0.0));
            float2 gCoord = clamp(baseCoord, float2(0.0), maxC);
            if (splitAmt < 0.08) {
                return uWallpaper.eval(gCoord).rgb;
            }
            float2 offset = splitVec * splitAmt;
            float2 sR = clamp(baseCoord + offset, float2(0.0), maxC);
            float2 sB = clamp(baseCoord - offset, float2(0.0), maxC);
            return half3(uWallpaper.eval(sR).r, uWallpaper.eval(gCoord).g, uWallpaper.eval(sB).b);
        }

        float smoothEndFade(float p, float start) {
            float t = clamp((p - start) / max(1.0 - start, 0.01), 0.0, 1.0);
            return 1.0 - t * t * (3.0 - 2.0 * t);
        }
    """

    // 1. WATER DROP — crisp convex meniscus dome melting into a mirror-clean ring & dew beads
    private const val WATER_DROP_AGSL = """
        $COMMON_GLSL

        float2 beadDistort(float2 fragCoord, float2 center, float beadR, float fade, out float beadMask, out float beadSpec, out float beadRim) {
            float2 d = fragCoord - center;
            float dist = length(d);
            float safeR = max(beadR, 1.0);
            float t = clamp(dist / safeR, 0.0, 1.0);
            if (t >= 1.0 || fade <= 0.002) {
                beadMask = 0.0;
                beadSpec = 0.0;
                beadRim = 0.0;
                return float2(0.0);
            }
            beadMask = (1.0 - smoothstep(0.75, 1.0, t)) * fade;
            float dome = 1.0 - t * t;
            float2 n = d / safeR;
            float2 lightDir = float2(-0.50, -0.86);
            beadSpec = pow(max(dot(n, lightDir), 0.0), 10.0) * beadMask * 0.80;
            beadRim = smoothstep(0.68, 0.89, t) * (1.0 - smoothstep(0.89, 1.0, t)) * fade;
            return -d * (dome * 0.48 * beadMask);
        }

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float angle = atan(delta.y, delta.x);
            float2 dir = delta / max(dist, 0.001);
            float2 lightDir = float2(-0.50, -0.86);

            // Soft thumb-contact convex dome
            float pulse = contactPulse(dist, p);
            float dropLife = 1.0 - smoothstep(0.08, 0.42, p);
            float dropR = mix(34.0, 126.0, 1.0 - pow(max(1.0 - clamp(p * 2.6, 0.0, 1.0), 0.0001), 2.1));
            float dropSafeR = max(dropR, 1.0);
            float dropT = clamp(dist / dropSafeR, 0.0, 1.0);
            float dropMask = (1.0 - smoothstep(0.72, 1.0, dropT)) * dropLife;
            float2 dropShift = -delta * (1.0 - dropT * dropT) * 0.42 * dropMask * uStrength;
            float dropSpec = pow(max(dot(delta / dropSafeR, lightDir), 0.0), 9.0) * dropMask * 0.62;
            float dropRim = smoothstep(0.66, 0.89, dropT) * (1.0 - smoothstep(0.89, 1.0, dropT)) * dropLife;

            // Gentle organic wobble — liquid and poised, never jagged
            float wobble = (sin(angle * 3.0 + uSeed * 6.283) * 0.080
                          + sin(angle * 5.0 - uSeed * 8.1) * 0.038) * uParamA;
            float mainR = mix(38.0, uRadius * 0.96, p) * (1.0 + wobble);
            float bw = max(48.0 * uThickness, 10.0);
            float bw2 = bw * bw;
            float dMain = dist - mainR;

            float env = exp(-(dMain * dMain) / bw2);
            float crestRim = glassRim(dMain - bw * 0.14, max(bw * 0.24, 5.0));
            float trailEnv = exp(-(dMain * dMain) / (bw2 * 2.8)) * (1.0 - smoothstep(6.0, 38.0, dMain));
            float capOsc = sin(dMain / max(bw * 0.50, 7.0)) * trailEnv * 0.26;
            float slope = (-2.0 * dMain / bw2) * env + cos(dMain / max(bw * 0.50, 7.0)) * trailEnv * 0.18;

            float fadeOut = smoothEndFade(p, 0.54);
            float2 waveShift = -dir * (slope * bw * 22.0 * uStrength * (1.0 - p * 0.20) * fadeOut);
            float2 normal2d = dir * clamp(slope * bw * 0.44, -1.0, 1.0);
            float gloss = 0.45 + 0.80 * uParamD;

            float waveSpec = (pow(max(dot(normal2d, lightDir), 0.0), 8.0) * env * 0.50 + crestRim * 0.26) * gloss * fadeOut;
            float caustic = pow(max(dot(normal2d, -lightDir), 0.0), 4.0) * env * 0.20 * gloss * fadeOut;
            float troughShade = max(dot(normal2d, -lightDir), 0.0) * env * 0.13 * fadeOut;

            // Precision magnifying dew beads
            float beadAge = clamp((p - 0.04) / 0.96, 0.0, 1.0);
            float linger = mix(0.56, 0.92, uParamC);
            float beadFade = smoothstep(0.0, 0.20, beadAge) * smoothEndFade(p, linger * 0.54);
            float2 beadShift = float2(0.0);
            float beadMaskTotal = 0.0;
            float beadSpecTotal = 0.0;
            float beadRimTotal = 0.0;

            if (beadFade > 0.002) {
                for (int i = 0; i < 8; i++) {
                    if (float(i) < uParamB) {
                        float fi = float(i);
                        float ang = uSeed * 6.283 + fi * 0.785 + sin(fi * 2.1 + uSeed * 7.0) * 0.22;
                        float travel = mix(0.18, 0.56 + fract(uSeed * 2.7 + fi * 0.31) * 0.24, 1.0 - pow(max(1.0 - beadAge, 0.0001), 2.1));
                        float2 bCenter = uOrigin + float2(cos(ang), sin(ang)) * (uRadius * travel * 0.80);
                        float bRad = (20.0 + fract(fi * 0.618 + uSeed) * 20.0) * uThickness * (1.0 - beadAge * 0.16);
                        float bm;
                        float bs;
                        float br;
                        beadShift += beadDistort(fragCoord, bCenter, bRad, beadFade, bm, bs, br) * uStrength;
                        beadMaskTotal = max(beadMaskTotal, bm);
                        beadSpecTotal += bs;
                        beadRimTotal = max(beadRimTotal, br);
                    }
                }
            }

            float waveMask = clamp(max(env, abs(capOsc) * 0.72) * 1.06 * fadeOut, 0.0, 1.0);
            float activeMask = clamp(max(max(waveMask, max(dropMask, pulse * 0.82)), beadMaskTotal), 0.0, 1.0);
            if (activeMask < 0.005) {
                return half4(0.0);
            }

            float2 totalShift = clampShift(dropShift + waveShift + beadShift, 86.0);
            float split = uChromatic * 6.0 * max(waveMask, beadRimTotal) * uStrength;
            half3 col = sampleChromatic(fragCoord + totalShift, dir, split);

            float rimGlow = clamp(crestRim * 0.28 * fadeOut + dropRim * 0.30 + beadRimTotal * 0.38 + pulse * 0.20, 0.0, 0.68) * gloss;
            float spec = clamp((dropSpec + waveSpec + beadSpecTotal) * gloss, 0.0, 0.86);
            col = mix(col, half3(uGlowColor), clamp((waveMask * 0.17 + rimGlow * 0.40 + pulse * 0.22) * uGlow, 0.0, 0.48));
            col = clamp(col + half3(spec + rimGlow * 0.28) + half3(uGlowColor) * caustic * 0.30 - half3(troughShade), 0.0, 1.0);
            col = applyTactileGrain(col, fragCoord, max(waveMask * 0.85, beadRimTotal));

            return half4(col * activeMask, activeMask);
        }
    """

    // 2. LIQUID RIPPLE — razor-clean phase-locked glass wave train on still water
    private const val RIPPLE_AGSL = """
        $COMMON_GLSL

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);
            float2 lightDir = float2(-0.50, -0.86);

            float pulse = contactPulse(dist, p);
            float bw = max(mix(60.0, 28.0, uParamB) * uThickness, 8.0);
            float bw2 = bw * bw;
            float spacing = clamp(uParamC, 0.06, 0.22);
            float dampRate = mix(0.28, 0.08, uParamD);

            float totalSlope = 0.0;
            float totalMask = 0.0;
            float totalRim = 0.0;

            for (int i = 0; i < 6; i++) {
                if (float(i) < uParamA) {
                    float fi = float(i);
                    float delay = min(fi * spacing, 0.62);
                    float lp = clamp((p - delay) / max(1.0 - delay, 0.01), 0.0, 1.0);
                    if (lp > 0.0001) {
                        float r = mix(30.0, uRadius * max(0.46, 1.0 - fi * 0.08), lp);
                        float d = dist - r;
                        float enter = smoothstep(0.0, 0.14, lp);
                        float amp = max(0.22, 1.0 - fi * dampRate) * enter;
                        float env = exp(-(d * d) / bw2);
                        float rim = glassRim(d - bw * 0.12, max(bw * 0.22, 4.5)) * amp;
                        totalSlope += (-2.0 * d / bw) * env * amp;
                        totalMask = max(totalMask, env * amp);
                        totalRim = max(totalRim, rim);
                    }
                }
            }

            float fadeOut = smoothEndFade(p, 0.54);
            float alpha = clamp(max(totalMask * 1.04 * fadeOut, pulse * 0.78), 0.0, 1.0);
            if (alpha < 0.005) {
                return half4(0.0);
            }

            float2 shift = clampShift(-dir * (totalSlope * 26.0 * uStrength * (1.0 - p * 0.20) * fadeOut), 84.0);
            float2 normal2d = dir * clamp(totalSlope * 0.48, -1.0, 1.0);

            float spec = (pow(max(dot(normal2d, lightDir), 0.0), 8.5) * totalMask * 0.48 + totalRim * 0.28) * fadeOut;
            float shade = max(dot(normal2d, -lightDir), 0.0) * totalMask * 0.14 * fadeOut;
            float split = uChromatic * 6.5 * totalMask * uStrength;

            half3 col = sampleChromatic(fragCoord + shift, dir, split);
            col = mix(col, half3(uGlowColor), clamp((totalMask * 0.17 + totalRim * 0.30 + pulse * 0.24) * uGlow * fadeOut, 0.0, 0.46));
            col = clamp(col + half3(spec + pulse * 0.16) - half3(shade), 0.0, 1.0);
            col = applyTactileGrain(col, fragCoord, max(totalMask * 0.85, totalRim));

            return half4(col * alpha, alpha);
        }
    """

    // 3. CRYSTAL — razor-clean diamond-cut sapphire facets with sweeping bevel glint
    private const val CRYSTAL_AGSL = """
        $COMMON_GLSL

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);

            float pulse = contactPulse(dist, p);
            float front = mix(36.0, uRadius * 1.04, p);
            float bw = max(96.0 * uThickness, 18.0);
            float d = dist - front;
            float wave = exp(-(d * d) / (bw * bw));
            float fadeOut = smoothEndFade(p, 0.56);
            float alpha = clamp(max(wave * 1.06 * fadeOut, pulse * 0.72), 0.0, 1.0);
            if (alpha < 0.005) {
                return half4(0.0);
            }

            float ca = cos(uParamA);
            float sa = sin(uParamA);
            float2 rotDelta = float2(delta.x * ca - delta.y * sa, delta.x * sa + delta.y * ca);

            float cellSz = max(uParamB * 1.9, 28.0);
            float2 uv = rotDelta / cellSz;
            float2 ip = floor(uv);
            float2 fp = fract(uv);

            float md1 = 8.0;
            float md2 = 8.0;
            float2 bestRand = float2(0.5);

            for (int j = -1; j <= 1; j++) {
                for (int i = -1; i <= 1; i++) {
                    float2 neighbor = float2(float(i), float(j));
                    float2 rnd = hash22(ip + neighbor + uSeed * 19.0);
                    float2 pt = neighbor + 0.18 + 0.64 * rnd - fp;
                    float len = dot(pt, pt);
                    if (len < md1) {
                        md2 = md1;
                        md1 = len;
                        bestRand = rnd;
                    } else if (len < md2) {
                        md2 = len;
                    }
                }
            }

            float edgeDist = sqrt(max(md2, 0.0)) - sqrt(max(md1, 0.0));
            float bevel = 1.0 - smoothstep(0.0, 0.11, edgeDist);
            float razorEdge = 1.0 - smoothstep(0.0, 0.036, edgeDist);

            // Light sweeps smoothly across facets (zero random jitter)
            float2 tilt = (bestRand - 0.5) * 2.0;
            float2 refractShift = clampShift(tilt * (28.0 * wave * uStrength * fadeOut), 76.0);
            float split = (0.05 + uChromatic * 0.18) * length(refractShift);
            float2 tVec = tilt + float2(0.001);
            float2 splitDir = tVec / max(length(tVec), 0.001);

            half3 col = sampleChromatic(fragCoord + refractShift, splitDir, split);

            float facetShade = dot(tilt, float2(-0.50, -0.86)) * 0.15 * wave * fadeOut;
            float glintSweep = smoothstep(0.25, 1.0, sin((bestRand.x + p * 1.40) * 6.283)) * 0.45 + 0.55;
            float glint = (bevel * 0.52 + razorEdge * 0.80) * wave * fadeOut * uParamC * glintSweep;
            float frost = uParamD * wave * 0.52;

            col = mix(col, half3(uGlowColor), clamp((glint * (0.28 + 0.48 * uGlow) + frost * 0.10 * uGlow + pulse * 0.20), 0.0, 0.68));
            col = clamp(col + half3(facetShade + glint * 0.40 + pulse * 0.16), 0.0, 1.0);
            col = applyTactileGrain(col, fragCoord, clamp(wave * (0.45 + frost) + razorEdge, 0.0, 1.2));

            return half4(col * alpha, alpha);
        }
    """

    // 4. VORTEX — precision optical aperture swirl with silky brushed-glass sheen
    private const val VORTEX_AGSL = """
        $COMMON_GLSL

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);

            float pulse = contactPulse(dist, p);
            float front = mix(42.0, uRadius * 1.12, p);
            float bw = max(124.0 * uThickness, 20.0);
            float d = dist - front;
            float band = exp(-(d * d) / (bw * bw));
            float core = exp(-(dist * dist) / max(195.0 * 195.0 * uThickness, 100.0)) * (1.0 - smoothstep(0.16, 0.86, p));
            float mask = clamp(max(band, core), 0.0, 1.0);
            float fadeOut = smoothEndFade(p, 0.56);
            float alpha = clamp(max(mask * 1.04 * fadeOut, pulse * 0.76), 0.0, 1.0);
            if (alpha < 0.005) {
                return half4(0.0);
            }

            float angle = atan(delta.y, delta.x);
            float dirSign = (uParamB < 0.0) ? -1.0 : 1.0;
            float filaments = max(floor(abs(uParamB) + 0.5), 2.0);
            float rim = glassRim(d - bw * 0.18, max(bw * 0.22, 8.0));

            // Smooth optical spiral sheen
            float spiralPhase = angle * filaments + (dist * 0.017 - p * 3.5) * dirSign + uSeed * 6.283;
            float sheenWave = pow(max(sin(spiralPhase) * 0.5 + 0.5, 0.0001), 2.2);

            float twist = (band * 0.90 + core * 1.35) * uParamA * dirSign * uStrength * (1.0 - p * 0.22) * fadeOut;
            float c = cos(twist);
            float s = sin(twist);
            float2 twisted = float2(delta.x * c - delta.y * s, delta.x * s + delta.y * c);
            float2 pullOffset = clampShift(dir * (band * 24.0 * uParamC * uStrength * fadeOut), 64.0);

            float2 baseSample = uOrigin + twisted - pullOffset;
            float split = uChromatic * 7.0 * mask * uStrength;
            half3 col = sampleChromatic(baseSample, dir, split);

            float highlight = (sheenWave * mask * 0.22 + rim * 0.24) * fadeOut;
            col = mix(col, half3(uGlowColor), clamp((mask * 0.14 + sheenWave * 0.18 + pulse * 0.22) * uGlow * fadeOut, 0.0, 0.44));
            col = clamp(col + half3(highlight + pulse * 0.16), 0.0, 1.0);
            col = applyTactileGrain(col, fragCoord, clamp(mask * (0.45 + 0.62 * sheenWave), 0.0, 1.1));

            return half4(col * alpha, alpha);
        }
    """

    // 5. SHOCKWAVE — razor-crisp sonic glass wall & balanced echo rings
    private const val SHOCKWAVE_AGSL = """
        $COMMON_GLSL

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);
            float2 lightDir = float2(-0.50, -0.86);

            float pulse = contactPulse(dist, p);
            float front = mix(38.0, uRadius * 1.20, p);
            float bw = max(mix(54.0, 34.0, uParamD) * uThickness, 9.0);
            float bw2 = bw * bw;
            float d = dist - front;
            float ring = exp(-(d * d) / bw2);
            float sharpRim = glassRim(d - bw * 0.10, max(bw * 0.20, 4.5));
            float slope = (-2.0 * d / bw) * ring;

            float innerMask = (1.0 - smoothstep(front - 110.0, front, dist)) * (1.0 - smoothstep(0.32, 0.96, p));
            float fadeOut = smoothEndFade(p, 0.56);
            float zoomShift = innerMask * 32.0 * uParamA * uStrength * fadeOut;
            float ringShift = slope * 32.0 * uStrength * fadeOut;
            float totalShift = zoomShift + ringShift;
            float totalRim = sharpRim;

            for (int i = 1; i <= 3; i++) {
                if (float(i) <= uParamB + 0.1) {
                    float fi = float(i);
                    float rSub = max(0.0, front * (1.0 - fi * 0.20));
                    float dSub = dist - rSub;
                    float amp = max(0.20, 0.64 - fi * 0.17);
                    float subRing = exp(-(dSub * dSub) / (bw2 * 0.56)) * amp;
                    totalShift += (-2.0 * dSub / bw) * subRing * 17.0 * uStrength * fadeOut;
                    ring = max(ring, subRing);
                    totalRim = max(totalRim, glassRim(dSub, max(bw * 0.18, 4.0)) * amp * 0.82);
                }
            }

            float alpha = clamp(max(max(ring, innerMask * 0.48) * fadeOut, pulse * 0.80), 0.0, 1.0);
            if (alpha < 0.005) {
                return half4(0.0);
            }

            float2 clampedOffset = clampShift(dir * totalShift, 86.0);
            float2 normal2d = dir * clamp(slope * 0.56, -1.0, 1.0);
            float spec = (pow(max(dot(normal2d, lightDir), 0.0), 8.0) * ring * 0.46 + totalRim * 0.32) * fadeOut;
            float split = uChromatic * 7.8 * ring * uStrength;

            half3 col = sampleChromatic(fragCoord - clampedOffset, dir, split);
            col = mix(col, half3(uGlowColor), clamp((ring * 0.22 + totalRim * 0.26 + pulse * 0.24) * uGlow * fadeOut, 0.0, 0.50));
            col = clamp(col + half3(spec + pulse * 0.18), 0.0, 1.0);
            col = applyTactileGrain(col, fragCoord, clamp(max(ring * 0.85, totalRim), 0.0, 1.1));

            return half4(col * alpha, alpha);
        }
    """

    // 6. EXPLOSION — sculpted arc collision, poised impact beat & crisp radial glass blast
    private const val EXPLOSION_AGSL = """
        $COMMON_GLSL

        half4 main(float2 fragCoord) {
            if (uProgress < uParamA) {
                float t = clamp(uProgress / max(uParamA, 0.01), 0.0, 1.0);
                float accel = t * t * (1.35 - 0.35 * t);
                float arcY = -sin(t * 3.14159) * 38.0 * uParamB;
                float2 leftPos = float2(mix(-20.0, uOrigin.x, accel), uOrigin.y + arcY);
                float2 rightPos = float2(mix(uResolution.x + 20.0, uOrigin.x, accel), uOrigin.y + arcY);

                float2 dL = fragCoord - leftPos;
                float2 dR = fragCoord - rightPos;
                float mL = exp(-dot(dL, dL) / (68.0 * 68.0));
                float mR = exp(-dot(dR, dR) / (68.0 * 68.0));
                float wakeMask = clamp(max(mL, mR) * 0.70 * smoothstep(0.0, 0.22, t), 0.0, 1.0);
                if (wakeMask < 0.005) {
                    return half4(0.0);
                }
                float2 shift = clampShift((-dL * mL - dR * mR) * 0.19 * uStrength, 42.0);
                half3 wCol = sampleWallpaper(fragCoord + shift);
                wCol = mix(wCol, half3(uGlowColor), clamp(wakeMask * 0.28 * uGlow, 0.0, 0.48));
                wCol = applyTactileGrain(wCol, fragCoord, wakeMask);
                return half4(wCol * wakeMask, wakeMask);
            }

            float ep = clamp((uProgress - uParamA) / max(1.0 - uParamA, 0.01), 0.0, 1.0);
            float easeEp = 1.0 - pow(max(1.0 - ep, 0.0001), 2.5);

            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);

            float front = mix(18.0, uRadius * 1.22, easeEp);
            float bw = max(60.0 * uThickness, 10.0);
            float d = dist - front;
            float blastRing = exp(-(d * d) / (bw * bw));
            float sharpRim = glassRim(d - bw * 0.12, max(bw * 0.20, 5.0));
            float slope = (-2.0 * d / bw) * blastRing;

            float flash = exp(-(dist * dist) / (155.0 * 155.0)) * (1.0 - smoothstep(0.0, 0.34, ep)) * uParamD;
            float innerWave = (1.0 - smoothstep(front - 88.0, front, dist)) * (1.0 - easeEp);

            float fadeOut = smoothEndFade(ep, 0.50);
            float alpha = clamp(max(blastRing, max(flash, innerWave * 0.44)) * fadeOut, 0.0, 1.0);
            if (alpha < 0.005) {
                return half4(0.0);
            }

            float2 push = clampShift(dir * ((slope * 30.0 + innerWave * 28.0) * uStrength * fadeOut), 86.0);
            float split = uChromatic * 9.0 * blastRing * uStrength;

            half3 col = sampleChromatic(fragCoord - push, dir, split);
            float spec = (pow(max(dot(dir * clamp(slope * 0.55, -1.0, 1.0), float2(-0.50, -0.86)), 0.0), 7.0) * blastRing * 0.44 + sharpRim * 0.30) * fadeOut;
            col = mix(col, half3(uGlowColor), clamp((blastRing * 0.30 + flash * 0.54) * (0.28 + 0.72 * uGlow), 0.0, 0.72));
            col = clamp(col + half3(flash * 0.36 + spec), 0.0, 1.0);
            col = applyTactileGrain(col, fragCoord, clamp(max(blastRing * 0.9, flash), 0.0, 1.15));

            return half4(col * alpha, alpha);
        }
    """

    // 7. FULLSCREEN — liquid-glass horizon lens sweeping smoothly across the whole display
    private const val FULLSCREEN_AGSL = """
        $COMMON_GLSL

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);

            float pulse = contactPulse(dist, p);
            float front;
            float d;
            float2 flowDir;

            if (uParamA > 0.5 && uParamA < 1.5) {
                float nx = fragCoord.x / max(uResolution.x, 1.0);
                float bow = sin(nx * 3.14159) * 96.0;
                front = mix(uResolution.y + 90.0, -190.0, p) - bow;
                d = fragCoord.y - front;
                flowDir = float2(0.0, -1.0);
            } else if (uParamA >= 2.5) {
                float nx = fragCoord.x / max(uResolution.x, 1.0);
                float bow = sin(nx * 3.14159) * 96.0;
                front = mix(-130.0, uResolution.y + 190.0, p) + bow;
                d = fragCoord.y - front;
                flowDir = float2(0.0, 1.0);
            } else {
                float maxTravel = length(uResolution);
                front = mix(58.0, maxTravel * 1.04, p);
                d = dist - front;
                float2 dv = dir + float2(0.0, -0.70);
                flowDir = (uParamA >= 1.5) ? dir : (dv / max(length(dv), 0.001));
            }

            float bw = max(175.0 * uThickness * uParamB, 28.0);
            float band = exp(-(d * d) / (bw * bw));
            float fadeOut = smoothEndFade(p, 0.56);
            float caustic = (sin(fragCoord.x * 0.015 + p * 2.8) * cos(fragCoord.y * 0.012 - p * 2.0) * 0.5 + 0.5) * uParamD;
            float energy = clamp(band * (0.85 + 0.22 * caustic), 0.0, 1.15);
            float alpha = clamp(max(energy * 1.04 * fadeOut, pulse * 0.76), 0.0, 1.0);
            if (alpha < 0.005) {
                return half4(0.0);
            }

            float leadingRim = glassRim(d - bw * 0.14, max(bw * 0.18, 14.0));
            float slope = (-2.0 * d / bw) * band;
            float2 push = clampShift(flowDir * ((band * 44.0 + slope * 17.0) * uStrength * (1.0 - p * 0.20) * fadeOut), 86.0);
            float split = uChromatic * 8.0 * band * uStrength;

            half3 col = sampleChromatic(fragCoord - push, flowDir, split);
            float spec = (pow(max(dot(flowDir * clamp(slope * 0.45, -1.0, 1.0), float2(-0.50, -0.86)), 0.0), 6.0) * band * 0.28 + leadingRim * 0.22) * fadeOut;
            col = mix(col, half3(uGlowColor), clamp((energy * 0.19 + leadingRim * 0.20 + pulse * 0.22) * uGlow * fadeOut, 0.0, 0.44));
            col = clamp(col + half3(spec + caustic * band * 0.055 * fadeOut + pulse * 0.16), 0.0, 1.0);
            col = applyTactileGrain(col, fragCoord, clamp(max(energy * 0.85, leadingRim), 0.0, 1.15));

            return half4(col * alpha, alpha);
        }
    """

    fun createShader(effect: IodineEffect): RuntimeShader {
        val code = when (effect) {
            IodineEffect.WATER_DROP -> WATER_DROP_AGSL
            IodineEffect.RIPPLE, IodineEffect.EMOJI -> RIPPLE_AGSL
            IodineEffect.CRYSTAL -> CRYSTAL_AGSL
            IodineEffect.VORTEX -> VORTEX_AGSL
            IodineEffect.SHOCKWAVE -> SHOCKWAVE_AGSL
            IodineEffect.EXPLOSION -> EXPLOSION_AGSL
            IodineEffect.FULLSCREEN -> FULLSCREEN_AGSL
        }
        return RuntimeShader(code)
    }
}