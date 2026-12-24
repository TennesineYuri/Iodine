package com.iodine.app

import android.graphics.RuntimeShader

enum class IodineEffect(val label: String, val subtitle: String) {
    WATER_DROP("Water Drop", "3D convex droplets, splash & water beads"),
    RIPPLE("Liquid Ripple", "Multi-ring glass wave train with 3D gloss"),
    CRYSTAL("Crystal", "Voronoi crystal shards with beveled prism edges"),
    CRACKGATE("Crackgate", "Branching glass fracture cracks from sensor"),
    VORTEX("Vortex", "Silky spiral filaments with surface gloss"),
    SHOCKWAVE("Shockwave", "High-pressure sonic lens & rebound rings"),
    EXPLOSION("Explosion", "Waking objects collide into a crater blast"),
    FULLSCREEN("Fullscreen", "Curved tidal sweep across the whole glass"),
    PRISM_SPLIT("Prism Split", "Pure optical rainbow RGB dispersion wave"),
    EMOJI("Emoji", "Ripple, twirl, or black-hole emoji burst")
}

object IodineShaders {

    // 1. WATER DROP
    private const val WATER_DROP_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        float2 beadDistort(float2 fragCoord, float2 center, float beadR, float fade, out float beadMask, out float beadSpec) {
            float2 d = fragCoord - center;
            float dist = length(d);
            float t = clamp(dist / max(beadR, 1.0), 0.0, 1.0);
            beadMask = (1.0 - smoothstep(0.75, 1.0, t)) * fade;
            float lensPull = (1.0 - t * t) * 0.48 * beadMask;
            float2 n = d / max(beadR, 1.0);
            float spec = pow(max(dot(n, float2(-0.55, -0.83)), 0.0), 5.0) * beadMask;
            beadSpec = spec * 0.55;
            return -d * lensPull;
        }

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float angle = atan(delta.y, delta.x);
            float2 dir = delta / max(dist, 0.001);
            float2 lightDir = float2(-0.55, -0.83);

            float dropLife = 1.0 - smoothstep(0.02, 0.36, p);
            float dropR = mix(42.0, 134.0, clamp(p * 4.0, 0.0, 1.0));
            float dropT = clamp(dist / max(dropR, 1.0), 0.0, 1.0);
            float dropMask = (1.0 - smoothstep(0.72, 1.0, dropT)) * dropLife;
            float2 dropShift = -delta * (1.0 - dropT * dropT) * 0.48 * dropMask * uStrength;
            float dropSpec = pow(max(dot(delta / max(dropR, 1.0), lightDir), 0.0), 6.0) * dropMask * 0.50;

            float wobble = (sin(angle * 3.0 + uSeed * 6.283) * 0.14
                          + sin(angle * 5.0 - uSeed * 11.7) * 0.09
                          + cos(angle * 7.0 + uSeed * 4.3) * 0.06) * uParamA;
            float mainR = mix(55.0, uRadius * 0.94, p) * (1.0 + wobble);
            float bw = 54.0 * uThickness;
            float dMain = dist - mainR;

            float env = exp(-(dMain * dMain) / (bw * bw));
            float trailEnv = exp(-(dMain * dMain) / (bw * bw * 2.8)) * step(dMain, 20.0);
            float capOsc = sin(dMain / max(bw * 0.32, 6.0)) * trailEnv * 0.45;
            float waveHeight = env + capOsc;
            float slope = (-2.0 * dMain / (bw * bw)) * env + cos(dMain / max(bw * 0.32, 6.0)) * trailEnv * 0.35;

            float2 waveShift = -dir * (slope * bw * 24.0 * uStrength * (1.0 - p * 0.3));
            float2 normal2d = dir * clamp(slope * bw * 0.45, -1.0, 1.0);
            float waveSpec = pow(max(dot(normal2d, lightDir), 0.0), 4.0) * abs(waveHeight) * 0.42 * (1.0 - p * 0.5);
            float waveShadow = max(dot(normal2d, -lightDir), 0.0) * abs(waveHeight) * 0.14 * (1.0 - p * 0.5);

            float beadAge = clamp((p - 0.08) / 0.92, 0.0, 1.0);
            float linger = mix(0.60, 0.98, uParamC);
            float beadFade = smoothstep(0.0, 0.18, beadAge) * (1.0 - smoothstep(linger * 0.60, 1.0, p));
            float2 beadShift = float2(0.0);
            float beadMaskTotal = 0.0;
            float beadSpecTotal = 0.0;

            for (int i = 0; i < 8; i++) {
                if (float(i) < uParamB) {
                    float fi = float(i);
                    float ang = uSeed * 6.283 + fi * 0.85 + sin(fi * 2.7 + uSeed * 9.0) * 0.35;
                    float travel = mix(0.20, 0.68 + fract(uSeed * 3.1 + fi * 0.27) * 0.28, 1.0 - pow(1.0 - beadAge, 2.0));
                    float2 bCenter = uOrigin + float2(cos(ang), sin(ang)) * (uRadius * travel * 0.86);
                    float bRad = (24.0 + fract(fi * 0.618 + uSeed) * 26.0) * uThickness * (1.0 - beadAge * 0.25);
                    float bm;
                    float bs;
                    beadShift += beadDistort(fragCoord, bCenter, bRad, beadFade, bm, bs) * uStrength;
                    beadMaskTotal = max(beadMaskTotal, bm);
                    beadSpecTotal += bs;
                }
            }

            float mainFade = 1.0 - smoothstep(0.55, 1.0, p);
            float waveMask = clamp(max(env, abs(capOsc)) * 1.15 * mainFade, 0.0, 1.0);
            float activeMask = clamp(max(max(waveMask, dropMask), beadMaskTotal), 0.0, 1.0);

            float2 totalShift = dropShift + waveShift + beadShift;
            float split = uChromatic * 11.0 * activeMask * uStrength;

            float2 sR = clamp(fragCoord + totalShift + dir * split, float2(0.0), uResolution - 1.0);
            float2 sG = clamp(fragCoord + totalShift, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(fragCoord + totalShift - dir * split, float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);

            float totalSpec = clamp(dropSpec + waveSpec + beadSpecTotal, 0.0, 0.85);
            col = mix(col, half3(uGlowColor), clamp(waveMask * 0.28 * uGlow * (1.0 - p), 0.0, 0.55));
            col = clamp(col + half3(totalSpec) - half3(waveShadow), 0.0, 1.0);

            return half4(col * activeMask, activeMask);
        }
    """

    // 2. LIQUID RIPPLE (1..6 rings + spacing + sharpness)
    private const val RIPPLE_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);
            float2 lightDir = float2(-0.55, -0.83);

            float bw = mix(62.0, 26.0, uParamB) * uThickness;
            float totalSlope = 0.0;
            float totalMask = 0.0;
            float spacing = clamp(uParamC, 0.05, 0.24);

            for (int i = 0; i < 6; i++) {
                if (float(i) < uParamA) {
                    float fi = float(i);
                    float delay = min(fi * spacing, 0.72);
                    float lp = clamp((p - delay) / max(1.0 - delay, 0.01), 0.0, 1.0);
                    float r = mix(65.0 - min(fi * 8.0, 40.0), uRadius * max(0.38, 1.0 - fi * 0.10), lp);
                    float d = dist - r;
                    float amp = max(0.28, 1.0 - fi * 0.13) * step(delay, p);
                    float env = exp(-(d * d) / (bw * bw));
                    float osc = cos(d / max(bw * 0.38, 6.0));
                    totalSlope += (-d / bw) * env * (1.2 + 0.6 * osc) * amp;
                    totalMask = max(totalMask, env * amp);
                }
            }

            float2 shift = -dir * (totalSlope * 44.0 * uStrength * (1.0 - p * 0.25));
            float2 normal2d = dir * clamp(totalSlope * 0.7, -1.0, 1.0);
            float spec = pow(max(dot(normal2d, lightDir), 0.0), 5.0) * totalMask * 0.45 * (1.0 - p * 0.4);
            float shadow = max(dot(normal2d, -lightDir), 0.0) * totalMask * 0.14 * (1.0 - p * 0.4);

            float split = uChromatic * 12.0 * totalMask * uStrength;
            float2 sR = clamp(fragCoord + shift + dir * split, float2(0.0), uResolution - 1.0);
            float2 sG = clamp(fragCoord + shift, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(fragCoord + shift - dir * split, float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);
            col = mix(col, half3(uGlowColor), clamp(totalMask * 0.32 * uGlow * (1.0 - p), 0.0, 0.6));
            col = clamp(col + half3(spec) - half3(shadow), 0.0, 1.0);

            float fadeOut = 1.0 - smoothstep(0.58, 1.0, p);
            float alpha = clamp(totalMask * 1.15 * fadeOut, 0.0, 1.0);
            return half4(col * alpha, alpha);
        }
    """

    // 3. CRYSTAL: Voronoi facets
    private const val CRYSTAL_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        float2 hash22(float2 p) {
            float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.xx + p3.yz) * p3.zy);
        }

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);

            float front = mix(65.0, uRadius, p);
            float bw = 95.0 * uThickness;
            float d = dist - front;
            float wave = exp(-(d * d) / (bw * bw));

            float ca = cos(uParamA);
            float sa = sin(uParamA);
            float2 rotDelta = float2(delta.x * ca - delta.y * sa, delta.x * sa + delta.y * ca);

            float cellSz = max(uParamB * 1.8, 22.0);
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
                    float2 pt = neighbor + 0.15 + 0.70 * rnd - fp;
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

            float edgeDist = sqrt(md2) - sqrt(md1);
            float bevel = 1.0 - smoothstep(0.0, 0.14, edgeDist);

            float2 tilt = (bestRand - 0.5) * 2.0;
            float2 refractShift = tilt * (44.0 * wave * uStrength);
            float split = (0.14 + uChromatic * 0.30) * length(refractShift);
            float2 splitDir = normalize(tilt + float2(0.001));

            float2 sR = clamp(fragCoord + refractShift + splitDir * split, float2(0.0), uResolution - 1.0);
            float2 sG = clamp(fragCoord + refractShift, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(fragCoord + refractShift - splitDir * split, float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);

            float facetShade = dot(tilt, float2(-0.55, -0.83)) * 0.18 * wave;
            float glint = bevel * wave * (1.0 - p * 0.4) * uParamC;
            col = mix(col, half3(uGlowColor), clamp(glint * (0.35 + 0.55 * uGlow), 0.0, 0.85));
            col = clamp(col + half3(facetShade + glint * 0.35), 0.0, 1.0);

            float fadeOut = 1.0 - smoothstep(0.58, 1.0, p);
            float alpha = clamp(wave * 1.2 * fadeOut, 0.0, 1.0);
            return half4(col * alpha, alpha);
        }
    """

    // 4. CRACKGATE: uParamA = branches (6..20), uParamB = jaggedness (0..1.5), uParamC = crack depth (0.4..2.0)
    private const val CRACKGATE_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float angle = atan(delta.y, delta.x);
            float2 dir = delta / max(dist, 0.001);
            float2 tang = float2(-dir.y, dir.x);

            float front = mix(45.0, uRadius * 1.18, p);
            float tipMask = 1.0 - smoothstep(front - 60.0, front + 8.0, dist);
            float impactCore = exp(-(dist * dist) / (58.0 * 58.0)) * (1.0 - p * 0.6);

            float sector = 6.28318 / max(uParamA, 4.0);
            float baseIdx = floor((angle + 3.14159) / sector);
            float centerA = baseIdx * sector - 3.14159 + sector * 0.5;

            float jag = (sin(dist * 0.048 + baseIdx * 4.7 + uSeed * 12.0) * 0.14
                       + sin(dist * 0.11 - baseIdx * 7.3 + uSeed * 5.0) * 0.06) * uParamB;
            float dA = atan(sin(angle - (centerA + jag)), cos(angle - (centerA + jag)));
            float crackDist = abs(dA) * dist;

            // Secondary branching fracture fork
            float forkSign = (sin(baseIdx * 3.7 + uSeed * 9.0) >= 0.0) ? 1.0 : -1.0;
            float forkOffset = (0.24 + 0.16 * sin(baseIdx * 5.1)) * forkSign;
            float forkA = centerA + jag + forkOffset * smoothstep(110.0, 290.0, dist);
            float dFork = atan(sin(angle - forkA), cos(angle - forkA));
            float forkDist = abs(dFork) * dist;
            float useFork = step(110.0, dist);

            float minCrack = mix(crackDist, min(crackDist, forkDist), useFork);
            float sideSign = (crackDist <= forkDist || useFork < 0.5) ? sign(dA) : sign(dFork);

            float widthPx = max(6.0, 20.0 * uThickness * uParamC);
            float crackBand = exp(-(minCrack * minCrack) / (widthPx * widthPx)) * tipMask;
            float razorEdge = exp(-(minCrack * minCrack) / (4.5 * uParamC)) * tipMask;

            float2 shift = tang * (sideSign * crackBand * 30.0 * uParamC * uStrength)
                         - dir * (impactCore * 32.0 * uStrength);
            float split = uChromatic * 14.0 * max(crackBand, impactCore) * uStrength;

            float2 sR = clamp(fragCoord + shift + tang * split, float2(0.0), uResolution - 1.0);
            float2 sG = clamp(fragCoord + shift, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(fragCoord + shift - tang * split, float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);
            float edgeLight = clamp(razorEdge * (0.45 + 0.55 * uGlow) + impactCore * 0.25, 0.0, 1.0);
            col = mix(col, half3(uGlowColor), clamp(edgeLight * 0.72 * max(uGlow, 0.25), 0.0, 0.85));
            col = clamp(col + half3(razorEdge * 0.35), 0.0, 1.0);

            float fadeOut = 1.0 - smoothstep(0.58, 1.0, p);
            float alpha = clamp(max(crackBand, impactCore) * fadeOut, 0.0, 1.0);
            return half4(col * alpha, alpha);
        }
    """

    // 5. VORTEX
    private const val VORTEX_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float angle = atan(delta.y, delta.x);
            float2 dir = delta / max(dist, 0.001);

            float dirSign = (uParamB < 0.0) ? -1.0 : 1.0;
            float filaments = max(abs(uParamB), 2.0);

            float front = mix(85.0, uRadius * 1.15, p);
            float bw = 130.0 * uThickness;
            float d = dist - front;
            float band = exp(-(d * d) / (bw * bw));
            float core = exp(-(dist * dist) / (230.0 * 230.0 * uThickness)) * (1.0 - p);
            float mask = clamp(max(band, core), 0.0, 1.0);

            float filament = sin(angle * filaments + dist * 0.024 * dirSign) * 0.5 + 0.5;
            float twist = (band * 1.4 + core * 2.0) * uParamA * dirSign * uStrength * (1.0 - p * 0.32);
            float c = cos(twist);
            float s = sin(twist);
            float2 twisted = float2(delta.x * c - delta.y * s, delta.x * s + delta.y * c);
            float2 pullOffset = dir * (band * 36.0 * uParamC * uStrength);

            float2 baseSample = uOrigin + twisted - pullOffset;
            float split = uChromatic * 14.0 * mask * uStrength;
            float2 sR = clamp(baseSample + dir * split, float2(0.0), uResolution - 1.0);
            float2 sG = clamp(baseSample, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(baseSample - dir * split, float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);
            float sheen = pow(filament, 2.0) * mask * 0.28 * (1.0 - p);
            col = mix(col, half3(uGlowColor), clamp(mask * 0.25 * uGlow * (1.0 - p), 0.0, 0.55));
            col = clamp(col + half3(sheen), 0.0, 1.0);

            float fadeOut = 1.0 - smoothstep(0.60, 1.0, p);
            float alpha = clamp(mask * 1.15 * fadeOut, 0.0, 1.0);
            return half4(col * alpha, alpha);
        }
    """

    // 6. SHOCKWAVE
    private const val SHOCKWAVE_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);
            float2 lightDir = float2(-0.55, -0.83);

            float front = mix(75.0, uRadius * 1.22, p);
            float bw = 44.0 * uThickness;
            float d = dist - front;
            float ring = exp(-(d * d) / (bw * bw));
            float slope = (-d / bw) * ring;

            float innerMask = (1.0 - smoothstep(front - 80.0, front, dist)) * (1.0 - p);
            float zoomShift = innerMask * 48.0 * uParamA * uStrength;
            float ringShift = slope * 48.0 * uStrength;
            float totalShift = zoomShift + ringShift;

            for (int i = 1; i <= 3; i++) {
                if (float(i) <= uParamB + 0.1) {
                    float fi = float(i);
                    float rSub = max(0.0, front * (1.0 - fi * 0.22));
                    float dSub = dist - rSub;
                    float amp = max(0.25, 0.72 - fi * 0.16);
                    float subRing = exp(-(dSub * dSub) / (bw * bw * 0.50)) * amp;
                    totalShift += (-dSub / bw) * subRing * 28.0 * uStrength;
                    ring = max(ring, subRing);
                }
            }

            float2 normal2d = dir * clamp(slope, -1.0, 1.0);
            float spec = pow(max(dot(normal2d, lightDir), 0.0), 5.0) * ring * 0.45;
            float split = uChromatic * 16.0 * ring * uStrength;

            float2 sR = clamp(fragCoord - dir * (totalShift + split), float2(0.0), uResolution - 1.0);
            float2 sG = clamp(fragCoord - dir * totalShift, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(fragCoord - dir * (totalShift - split), float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);
            col = mix(col, half3(uGlowColor), clamp(ring * 0.40 * uGlow * (1.0 - p * 0.4), 0.0, 0.75));
            col = clamp(col + half3(spec), 0.0, 1.0);

            float fadeOut = 1.0 - smoothstep(0.60, 1.0, p);
            float alpha = clamp(max(ring, innerMask * 0.65) * fadeOut, 0.0, 1.0);
            return half4(col * alpha, alpha);
        }
    """

    // 7. EXPLOSION
    private const val EXPLOSION_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        half4 main(float2 fragCoord) {
            if (uProgress < uParamA) {
                float t = clamp(uProgress / max(uParamA, 0.01), 0.0, 1.0);
                float accel = t * t * (0.45 + 0.55 * t);
                float arcY = -sin(t * 3.14159) * 38.0 * uParamB;
                float2 leftPos = float2(mix(-20.0, uOrigin.x, accel), uOrigin.y + arcY);
                float2 rightPos = float2(mix(uResolution.x + 20.0, uOrigin.x, accel), uOrigin.y + arcY);

                float2 dL = fragCoord - leftPos;
                float2 dR = fragCoord - rightPos;
                float mL = exp(-dot(dL, dL) / (65.0 * 65.0));
                float mR = exp(-dot(dR, dR) / (65.0 * 65.0));
                float wakeMask = clamp(max(mL, mR) * 0.75 * smoothstep(0.0, 0.25, t), 0.0, 1.0);
                float2 shift = (-dL * mL - dR * mR) * 0.25 * uStrength;
                half3 wCol = uWallpaper.eval(clamp(fragCoord + shift, float2(0.0), uResolution - 1.0)).rgb;
                return half4(wCol * wakeMask, wakeMask);
            }

            float ep = clamp((uProgress - uParamA) / max(1.0 - uParamA, 0.01), 0.0, 1.0);
            float easeEp = 1.0 - pow(1.0 - ep, 2.7);

            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);

            float front = mix(24.0, uRadius * 1.28, easeEp);
            float bw = 62.0 * uThickness;
            float d = dist - front;
            float blastRing = exp(-(d * d) / (bw * bw));
            float slope = (-d / bw) * blastRing;

            float flash = exp(-(dist * dist) / (155.0 * 155.0)) * (1.0 - smoothstep(0.0, 0.34, ep));
            float innerWave = (1.0 - smoothstep(front - 80.0, front, dist)) * (1.0 - easeEp);

            float push = (slope * 54.0 + innerWave * 45.0) * uStrength;
            float split = uChromatic * 20.0 * blastRing * uStrength;

            float2 sR = clamp(fragCoord - dir * (push + split), float2(0.0), uResolution - 1.0);
            float2 sG = clamp(fragCoord - dir * push, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(fragCoord - dir * (push - split), float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);
            float spec = pow(max(dot(dir * clamp(slope, -1.0, 1.0), float2(-0.55, -0.83)), 0.0), 4.0) * blastRing * 0.45;
            col = mix(col, half3(uGlowColor), clamp((blastRing * 0.45 + flash * 0.7) * (0.3 + 0.7 * uGlow), 0.0, 0.88));
            col = clamp(col + half3(flash * 0.45 + spec), 0.0, 1.0);

            float fadeOut = 1.0 - smoothstep(0.55, 1.0, ep);
            float alpha = clamp(max(blastRing, max(flash, innerWave * 0.55)) * fadeOut, 0.0, 1.0);
            return half4(col * alpha, alpha);
        }
    """

    // 8. FULLSCREEN
    private const val FULLSCREEN_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);

            float front;
            float d;
            float2 flowDir;

            if (uParamA > 0.5 && uParamA < 1.5) {
                float nx = fragCoord.x / max(uResolution.x, 1.0);
                float bow = sin(nx * 3.14159) * 90.0;
                front = mix(uResolution.y + 80.0, -180.0, p) - bow;
                d = fragCoord.y - front;
                flowDir = float2(0.0, -1.0);
            } else if (uParamA >= 2.5) {
                float nx = fragCoord.x / max(uResolution.x, 1.0);
                float bow = sin(nx * 3.14159) * 90.0;
                front = mix(-120.0, uResolution.y + 180.0, p) + bow;
                d = fragCoord.y - front;
                flowDir = float2(0.0, 1.0);
            } else {
                float maxTravel = length(uResolution);
                front = mix(110.0, maxTravel * 1.08, p);
                d = dist - front;
                flowDir = (uParamA >= 1.5) ? dir : normalize(dir + float2(0.0, -0.75));
            }

            float bw = 180.0 * uThickness * uParamB;
            float band = exp(-(d * d) / (bw * bw));
            float slope = (-d / bw) * band;
            float push = (band * 72.0 + slope * 30.0) * uStrength * (1.0 - p * 0.25);
            float split = uChromatic * 18.0 * band * uStrength;

            float2 sR = clamp(fragCoord - flowDir * (push + split), float2(0.0), uResolution - 1.0);
            float2 sG = clamp(fragCoord - flowDir * push, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(fragCoord - flowDir * (push - split), float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);
            float spec = pow(max(dot(flowDir * clamp(slope, -1.0, 1.0), float2(-0.55, -0.83)), 0.0), 4.0) * band * 0.35;
            col = mix(col, half3(uGlowColor), clamp(band * 0.30 * uGlow * (1.0 - p), 0.0, 0.6));
            col = clamp(col + half3(spec), 0.0, 1.0);

            float fadeOut = 1.0 - smoothstep(0.60, 1.0, p);
            float alpha = clamp(band * 1.15 * fadeOut, 0.0, 1.0);
            return half4(col * alpha, alpha);
        }
    """

    // 9. PRISM SPLIT
    private const val PRISM_SPLIT_AGSL = """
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
        uniform float uParamA;
        uniform float uParamB;
        uniform float uParamC;

        half4 main(float2 fragCoord) {
            float p = uProgress;
            float2 delta = fragCoord - uOrigin;
            float dist = length(delta);
            float2 dir = delta / max(dist, 0.001);
            float2 tang = float2(-dir.y, dir.x);

            float bw = 60.0 * uThickness;
            float totalMask = 0.0;

            for (int i = 0; i < 3; i++) {
                if (float(i) < uParamA) {
                    float fi = float(i);
                    float delay = fi * 0.16;
                    float lp = clamp((p - delay) / max(1.0 - delay, 0.01), 0.0, 1.0);
                    float r = mix(65.0, uRadius * (1.05 - fi * 0.15), lp);
                    float d = dist - r;
                    float w = exp(-(d * d) / (bw * bw)) * step(delay, p) * (1.0 - fi * 0.2);
                    totalMask = max(totalMask, w);
                }
            }

            float2 prismVec = normalize(dir + tang * uParamB);
            float splitAmt = (28.0 + uChromatic * 42.0) * uParamC * totalMask * uStrength;

            float2 sR = clamp(fragCoord - prismVec * splitAmt, float2(0.0), uResolution - 1.0);
            float2 sG = clamp(fragCoord, float2(0.0), uResolution - 1.0);
            float2 sB = clamp(fragCoord + prismVec * splitAmt, float2(0.0), uResolution - 1.0);

            half3 col = half3(uWallpaper.eval(sR).r, uWallpaper.eval(sG).g, uWallpaper.eval(sB).b);
            col = mix(col, half3(uGlowColor), clamp(totalMask * 0.22 * uGlow * (1.0 - p), 0.0, 0.5));

            float fadeOut = 1.0 - smoothstep(0.58, 1.0, p);
            float alpha = clamp(totalMask * 1.15 * fadeOut, 0.0, 1.0);
            return half4(col * alpha, alpha);
        }
    """

    fun createShader(effect: IodineEffect): RuntimeShader {
        val code = when (effect) {
            IodineEffect.WATER_DROP -> WATER_DROP_AGSL
            IodineEffect.RIPPLE, IodineEffect.EMOJI -> RIPPLE_AGSL
            IodineEffect.CRYSTAL -> CRYSTAL_AGSL
            IodineEffect.CRACKGATE -> CRACKGATE_AGSL
            IodineEffect.VORTEX -> VORTEX_AGSL
            IodineEffect.SHOCKWAVE -> SHOCKWAVE_AGSL
            IodineEffect.EXPLOSION -> EXPLOSION_AGSL
            IodineEffect.FULLSCREEN -> FULLSCREEN_AGSL
            IodineEffect.PRISM_SPLIT -> PRISM_SPLIT_AGSL
        }
        return RuntimeShader(code)
    }
}