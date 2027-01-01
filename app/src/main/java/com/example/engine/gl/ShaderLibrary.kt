package com.example.engine.gl

import android.opengl.GLES20
import android.util.Log

class WorldShaderProgram {
    val programId: Int
    val aPos: Int
    val aNormal: Int
    val aTex: Int
    val aColor: Int

    val uMvp: Int
    val uModel: Int
    val uLightDir: Int
    val uLightColor: Int
    val uAmbientColor: Int
    val uFogColor: Int
    val uFogStart: Int
    val uFogEnd: Int
    val uCameraPos: Int
    val uColorTint: Int
    val uAlpha: Int
    val uUseTex: Int
    val uEmissive: Int
    val uWetness: Int
    val uUltraQuality: Int
    val uMatRoughness: Int
    val uMatMetallic: Int
    val uTex: Int

    init {
        programId = linkProgram(VERTEX_SRC, FRAGMENT_SRC)
        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aTex = GLES20.glGetAttribLocation(programId, "aTex")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")

        uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
        uModel = GLES20.glGetUniformLocation(programId, "uModel")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(programId, "uLightColor")
        uAmbientColor = GLES20.glGetUniformLocation(programId, "uAmbientColor")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(programId, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(programId, "uFogEnd")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uColorTint = GLES20.glGetUniformLocation(programId, "uColorTint")
        uAlpha = GLES20.glGetUniformLocation(programId, "uAlpha")
        uUseTex = GLES20.glGetUniformLocation(programId, "uUseTex")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uWetness = GLES20.glGetUniformLocation(programId, "uWetness")
        uUltraQuality = GLES20.glGetUniformLocation(programId, "uUltraQuality")
        uMatRoughness = GLES20.glGetUniformLocation(programId, "uMatRoughness")
        uMatMetallic = GLES20.glGetUniformLocation(programId, "uMatMetallic")
        uTex = GLES20.glGetUniformLocation(programId, "uTex")
    }

    fun use() = GLES20.glUseProgram(programId)

    companion object {
        private const val VERTEX_SRC = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aTex;
            attribute vec3 aColor;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTex;
            varying vec3 vColor;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                vTex = aTex;
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform vec3 uCameraPos;
            uniform vec3 uColorTint;
            uniform float uAlpha;
            uniform float uUseTex;
            uniform float uEmissive;
            uniform float uWetness;
            uniform float uUltraQuality;
            uniform float uMatRoughness;
            uniform float uMatMetallic;
            uniform sampler2D uTex;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTex;
            varying vec3 vColor;

            vec3 acesToneMap(vec3 x) {
                const float a = 2.51;
                const float b = 0.03;
                const float c = 2.43;
                const float d = 0.59;
                const float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            float puddleNoise(vec2 p) {
                float a = sin(p.x * 0.19 + sin(p.y * 0.13) * 1.4);
                float b = cos(p.y * 0.17 - cos(p.x * 0.11) * 1.2);
                return clamp((a + b) * 0.35 + 0.42, 0.0, 1.0);
            }

            void main() {
                vec4 texSample = (uUseTex > 0.5) ? texture2D(uTex, vTex) : vec4(1.0);
                vec3 baseColor = vColor * uColorTint * texSample.rgb;
                float outAlpha = uAlpha * texSample.a;
                if (outAlpha < 0.04) discard;

                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);

                // Wet surfaces darken slightly & form mirror-like rain puddles on flat horizontal ground/roads
                float flatUp = smoothstep(0.75, 0.96, n.y);
                float pMask = (uWetness > 0.05) ? smoothstep(0.46, 0.72, puddleNoise(vWorldPos.xz)) * flatUp * uWetness : 0.0;
                float wet = clamp(uWetness * max(n.y, 0.18), 0.0, 1.0);
                baseColor *= mix(1.0, 0.66, wet * 0.70 + pMask * 0.20);

                // Warm-ground / cool-sky hemisphere ambient bounce for richer colonial stucco depth
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 groundBounce = uAmbientColor * vec3(0.62, 0.53, 0.44);
                vec3 skyBounce = uAmbientColor * vec3(0.94, 1.05, 1.22);
                vec3 ambient = mix(groundBounce, skyBounce, hemi);

                // Wrapped sunlight diffuse + soft opposite skylight fill + subtle warm shadow lift
                float ndlRaw = dot(n, l);
                float ndl = max(ndlRaw, 0.0);
                float wrap = clamp((ndlRaw + 0.22) / 1.22, 0.0, 1.0) * 0.12;
                float fill = max(-ndlRaw, 0.0) * 0.16 * hemi;
                // Subtle ground-contact ambient occlusion on vertical walls/wheels/props near y=0
                float vertWall = 1.0 - abs(n.y);
                float contactAo = mix(1.0, mix(0.84, 1.0, smoothstep(0.0, 0.72, vWorldPos.y)), vertWall * 0.85 * (1.0 - uEmissive));
                // PBR-aware roughness & metallic modulation (defaults keep exterior world rich!)
                float pbrRough = clamp(uMatRoughness, 0.04, 1.0);
                float pbrMetal = clamp(uMatMetallic, 0.0, 1.0);
                vec3 f0Tint = mix(vec3(1.0), baseColor, pbrMetal);
                vec3 diffuseBase = baseColor * mix(1.0, 0.24, pbrMetal);
                vec3 lit = diffuseBase * contactAo * (ambient + uLightColor * (ndl * 1.10 + wrap + fill));

                // Dual-lobe automotive clearcoat + PBR material specular (matte fabric vs satin leather vs brushed metal vs glass)
                vec3 halfVec = normalize(l + viewDir);
                float ndh = max(dot(n, halfVec), 0.0);
                float ndh2 = ndh * ndh;
                float ndh4 = ndh2 * ndh2;
                float ndh8 = ndh4 * ndh4;
                float ndh16 = ndh8 * ndh8;
                float ndh32 = ndh16 * ndh16;
                float ndh64 = ndh32 * ndh32;
                float smoothFactor = 1.0 - pbrRough;
                float gloss = max(wet, max(uUltraQuality * 0.78, max(pMask, smoothFactor * 0.92)));
                float specTight = mix(ndh16, ndh32, gloss) * mix(0.18, 0.88, max(wet, max(pMask, smoothFactor * (0.55 + pbrMetal * 0.45))));
                float specClearcoat = ndh64 * mix(0.08, 0.72, max(uUltraQuality * smoothFactor, max(wet, pbrMetal * 0.85)));
                float specBroad = ndh8 * mix(0.06, 0.30, max(wet, max(uUltraQuality * 0.45, pbrMetal * 0.65)));
                float upMask = mix(0.42, 1.0, clamp(n.y * 0.72 + 0.28, 0.0, 1.0));
                float metalBoost = mix(smoothFactor * 0.92 + 0.10, 1.25, pbrMetal);
                lit += uLightColor * f0Tint * (specTight + specClearcoat + specBroad) * metalBoost * upMask * (1.0 - uEmissive);

                // Fresnel sky reflection rim + rain puddle mirror tint + golden-hour grazing lift
                float fres = 1.0 - max(dot(n, viewDir), 0.0);
                float fresnel = fres * fres * fres;
                float rimAmt = fresnel * mix(0.12, 0.48, max(uUltraQuality * 0.78 * smoothFactor, max(wet, pbrMetal * 0.88)));
                float lowSun = clamp(1.0 - abs(l.y) * 2.1, 0.0, 1.0);
                vec3 skyZenithTint = mix(uFogColor, vec3(0.46, 0.72, 1.0), clamp(uUltraQuality * 0.45, 0.0, 0.45));
                vec3 rimTint = mix(skyZenithTint, uLightColor * vec3(1.16, 0.90, 0.66), lowSun * 0.42) * f0Tint;
                lit += rimTint * rimAmt * mix(hemi, 1.0, pbrMetal * 0.65) * (1.0 - uEmissive);
                if (pMask > 0.01) {
                    vec3 reflSky = mix(uFogColor * 0.85, uLightColor * 0.82 + uFogColor * 0.62, fresnel);
                    lit = mix(lit, reflSky, pMask * (0.34 + fresnel * 0.48) * (1.0 - uEmissive));
                }

                // Crisp emissive boost with warm photographic roll-off for lanterns, headlamps & LED signs
                vec3 emisRgb = baseColor * 1.36 + baseColor * baseColor * 0.16;
                vec3 finalRgb = mix(lit, emisRgb, uEmissive);

                // Smooth ACES Filmic tone mapping + vibrant cinema color contrast
                float gradeAmt = clamp(max(uUltraQuality, 0.46), 0.0, 1.0);
                vec3 mapped = acesToneMap(finalRgb * mix(1.04, 1.16, uUltraQuality));
                float lum = dot(mapped, vec3(0.299, 0.587, 0.114));
                mapped = clamp(mix(vec3(lum), mapped, mix(1.06, 1.14, uUltraQuality)), 0.0, 1.0);
                finalRgb = mix(finalRgb, mapped, gradeAmt);

                // Height-aware aerial perspective fog for true volcanic depth
                vec3 dVec = vWorldPos - uCameraPos;
                float dist = length(dVec);
                float fogLinear = clamp((dist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
                float heightAtten = clamp(1.0 - max(vWorldPos.y, 0.0) * 0.0072, 0.68, 1.05);
                float fogFactor = clamp(fogLinear * fogLinear * heightAtten, 0.0, 1.0);
                finalRgb = mix(finalRgb, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, outAlpha);
            }
        """

        private fun compileShader(type: Int, src: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, src)
            GLES20.glCompileShader(shader)
            val status = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                Log.e("WorldShader", GLES20.glGetShaderInfoLog(shader))
                GLES20.glDeleteShader(shader)
                return 0
            }
            return shader
        }

        private fun linkProgram(vs: String, fs: String): Int {
            val v = compileShader(GLES20.GL_VERTEX_SHADER, vs)
            val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
            val prog = GLES20.glCreateProgram()
            GLES20.glAttachShader(prog, v)
            GLES20.glAttachShader(prog, f)
            GLES20.glLinkProgram(prog)
            val status = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                Log.e("WorldShader", GLES20.glGetProgramInfoLog(prog))
            }
            return prog
        }
    }
}

class SkyShaderProgram {
    val programId: Int
    val aPos: Int
    val uTopColor: Int
    val uHorizonColor: Int
    val uSunColor: Int
    val uSunHeight: Int
    val uSunAzimuth: Int
    val uTime: Int
    val uCloudDensity: Int
    val uNightFactor: Int

    init {
        val vs = """
            attribute vec2 aPos;
            varying vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.999, 1.0);
            }
        """
        val fs = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uSunColor;
            uniform float uSunHeight;
            uniform float uSunAzimuth;
            uniform float uTime;
            uniform float uCloudDensity;
            uniform float uNightFactor;
            varying vec2 vUv;

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
            }

            float vnoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                float a = hash(i);
                float b = hash(i + vec2(1.0, 0.0));
                float c = hash(i + vec2(0.0, 1.0));
                float d = hash(i + vec2(1.0, 1.0));
                return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
            }

            float fbm(vec2 p) {
                float v = 0.0;
                float a = 0.5;
                for (int i = 0; i < 4; i++) {
                    v += a * vnoise(p);
                    p = p * 2.08 + vec2(1.7, 9.2);
                    a *= 0.48;
                }
                return v;
            }

            void main() {
                float h = clamp((vUv.y - 0.30) / 0.70, 0.0, 1.0);
                // Smooth Rayleigh-style zenith gradient
                vec3 sky = mix(uHorizonColor, uTopColor, pow(h, 0.58));

                // Horizon atmospheric scattering glow band (golden hour richness)
                float horizonGlow = exp(-abs(vUv.y - 0.33) * 8.2) * 0.30;
                sky += mix(uSunColor, uHorizonColor, 0.38) * horizonGlow * (1.0 - uNightFactor * 0.52);

                // Subtle rose-violet Belt of Venus twilight band during dawn/dusk
                float twilight = smoothstep(0.56, 0.34, uSunHeight) * (1.0 - uNightFactor * 0.82);
                float venusBand = exp(-pow((vUv.y - 0.44) * 9.5, 2.0)) * twilight * 0.16;
                sky += vec3(0.68, 0.42, 0.58) * venusBand;

                // Sun / Moon disc & Mie scattering halo
                vec2 sunUv = vec2(uSunAzimuth, clamp(uSunHeight, 0.34, 0.88));
                vec2 diff = (vUv - sunUv) * vec2(1.65, 1.0);
                float d = length(diff);
                float halo = exp(-d * 5.8) * 0.48 * (1.0 - uCloudDensity * 0.42);
                float disc = smoothstep(0.050, 0.017, d) * (1.0 - uCloudDensity * 0.62);
                // Subtle golden-hour crepuscular ray shimmer fanning around low sun
                float rayAngle = atan(diff.y, diff.x);
                float rays = pow(max(sin(rayAngle * 7.0 + uTime * 0.05), 0.0), 4.0);
                float golden = smoothstep(0.60, 0.34, uSunHeight) * (1.0 - uNightFactor) * (1.0 - uCloudDensity * 0.55);
                float rayGlow = rays * exp(-d * 3.4) * golden * 0.22;
                vec3 discCol = mix(uSunColor * 1.55, vec3(0.86, 0.92, 1.0), uNightFactor * 0.85);
                sky += uSunColor * (halo + rayGlow) + discCol * disc;

                // Subtle diagonal Milky Way nebula band + twinkling stars at night
                if (uNightFactor > 0.12 && vUv.y > 0.36) {
                    float band = exp(-pow((vUv.y - 0.66 - (vUv.x - 0.5) * 0.35) * 4.5, 2.0));
                    float mwNoise = fbm(vUv * vec2(6.5, 4.5) + vec2(2.3, 1.1));
                    sky += vec3(0.10, 0.14, 0.28) * band * mwNoise * uNightFactor * (1.0 - uCloudDensity * 0.78);
                    vec2 starCell = floor(vUv * vec2(230.0, 128.0));
                    float sr = hash(starCell);
                    if (sr > 0.991) {
                        float tw = 0.52 + 0.48 * sin(uTime * 2.6 + sr * 140.0);
                        vec3 starCol = mix(vec3(0.86, 0.92, 1.0), vec3(1.0, 0.92, 0.80), fract(sr * 37.0));
                        sky += starCol * tw * uNightFactor * smoothstep(0.36, 0.70, vUv.y) * (1.0 - uCloudDensity * 0.88);
                    }
                    // Occasional crisp meteor streaking softly across clear night sky
                    float mCycle = fract(uTime * 0.065);
                    if (mCycle < 0.09 && uCloudDensity < 0.45) {
                        float mp = mCycle / 0.09;
                        vec2 head = vec2(0.18 + mp * 0.62, 0.86 - mp * 0.24);
                        vec2 dM = vUv - head;
                        float along = dot(dM, normalize(vec2(-0.62, 0.24)));
                        float perp = abs(dot(dM, normalize(vec2(0.24, 0.62))));
                        float trail = smoothstep(0.09, 0.0, along) * step(0.0, along) * smoothstep(0.0045, 0.0, perp);
                        sky += vec3(0.88, 0.95, 1.0) * trail * uNightFactor * sin(mp * 3.14159) * 0.85;
                    }
                }

                // Multi-layered volumetric-style clouds with shaded bases & silver-lining backlighting
                if (vUv.y > 0.33) {
                    float elev = max(vUv.y - 0.27, 0.08);
                    vec2 cp = vec2((vUv.x - 0.5) / elev * 0.82 + uTime * 0.011, 0.74 / elev);
                    float n = fbm(cp * 2.35);
                    float nDetail = fbm(cp * 4.6 - vec2(uTime * 0.018, 0.0));
                    float combined = mix(n, nDetail, 0.28);
                    float thresh = mix(0.54, 0.34, uCloudDensity);
                    float cloudMask = smoothstep(thresh, thresh + 0.26, combined);
                    cloudMask *= smoothstep(0.33, 0.49, vUv.y) * smoothstep(1.0, 0.87, vUv.y);
                    float cloudSun = clamp(0.42 + 0.58 * exp(-d * 2.9), 0.0, 1.0);
                    float baseShade = smoothstep(thresh + 0.02, thresh + 0.28, combined) * 0.24;
                    float silverLining = smoothstep(0.28, 0.0, abs(combined - thresh - 0.07)) * exp(-d * 2.4) * (1.0 - uNightFactor * 0.78);
                    vec3 cloudBase = mix(vec3(0.95, 0.97, 1.0), vec3(0.18, 0.22, 0.32), uCloudDensity * 0.74 + uNightFactor * 0.84 + baseShade);
                    vec3 cloudLit = mix(cloudBase, uSunColor * 1.18, cloudSun * (1.0 - uNightFactor * 0.72) * 0.54);
                    cloudLit += uSunColor * silverLining * 0.56;
                    sky = mix(sky, cloudLit, cloudMask * mix(0.56, 0.88, uCloudDensity));

                    // Delicate high-altitude wispy cirrus streaks during clear/fair skies
                    if (uCloudDensity < 0.65 && vUv.y > 0.50) {
                        vec2 cirrusUv = cp * vec2(1.2, 4.8) + vec2(uTime * 0.006, 3.1);
                        float cirrus = smoothstep(0.58, 0.82, fbm(cirrusUv));
                        float cMask = cirrus * smoothstep(0.50, 0.68, vUv.y) * smoothstep(1.0, 0.84, vUv.y) * (1.0 - uNightFactor * 0.68);
                        sky = mix(sky, mix(vec3(0.95, 0.96, 1.0), uSunColor, 0.32), cMask * 0.24 * (1.0 - uCloudDensity));
                    }

                    // Distant sheet-lightning glow pulsing softly inside heavy storm cloud decks
                    if (uCloudDensity > 0.90) {
                        float flashWave = pow(max(sin(uTime * 1.45) * sin(uTime * 5.7), 0.0), 8.0);
                        vec2 boltPos = vec2(0.32 + 0.36 * fract(floor(uTime * 0.25) * 0.37), 0.60);
                        float boltGlow = exp(-length((vUv - boltPos) * vec2(1.8, 3.2)) * 3.6);
                        sky += vec3(0.76, 0.88, 1.0) * boltGlow * flashWave * 0.55 * cloudMask;
                    }
                }

                // Delicate atmospheric rainbow arc during daytime passing rain showers
                if (uCloudDensity > 0.68 && uCloudDensity < 0.88 && uNightFactor < 0.28 && vUv.y > 0.34) {
                    vec2 rbCenter = vec2(clamp(1.0 - uSunAzimuth, 0.18, 0.82), 0.22);
                    float rbDist = length((vUv - rbCenter) * vec2(1.45, 1.0));
                    float band = smoothstep(0.31, 0.35, rbDist) * smoothstep(0.42, 0.37, rbDist);
                    float tCol = clamp((rbDist - 0.31) / 0.11, 0.0, 1.0);
                    vec3 rbCol = mix(
                        mix(vec3(0.55, 0.25, 0.90), vec3(0.18, 0.72, 0.98), clamp(tCol * 2.5, 0.0, 1.0)),
                        mix(vec3(0.95, 0.88, 0.22), vec3(0.95, 0.28, 0.22), clamp((tCol - 0.45) * 1.8, 0.0, 1.0)),
                        smoothstep(0.32, 0.65, tCol)
                    );
                    float rbFade = band * smoothstep(0.34, 0.44, vUv.y) * (1.0 - uNightFactor * 3.5);
                    sky += rbCol * rbFade * 0.18;
                }

                // Seamless lower-horizon mist veil blending sky into terrain fog
                float horizonMist = exp(-max(vUv.y - 0.28, 0.0) * 18.0) * 0.24;
                sky = mix(sky, uHorizonColor, clamp(horizonMist, 0.0, 0.35));

                gl_FragColor = vec4(clamp(sky, 0.0, 1.0), 1.0);
            }
        """
        val v = compile(GLES20.GL_VERTEX_SHADER, vs)
        val f = compile(GLES20.GL_FRAGMENT_SHADER, fs)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, v)
        GLES20.glAttachShader(programId, f)
        GLES20.glLinkProgram(programId)
        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        uTopColor = GLES20.glGetUniformLocation(programId, "uTopColor")
        uHorizonColor = GLES20.glGetUniformLocation(programId, "uHorizonColor")
        uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")
        uSunHeight = GLES20.glGetUniformLocation(programId, "uSunHeight")
        uSunAzimuth = GLES20.glGetUniformLocation(programId, "uSunAzimuth")
        uTime = GLES20.glGetUniformLocation(programId, "uTime")
        uCloudDensity = GLES20.glGetUniformLocation(programId, "uCloudDensity")
        uNightFactor = GLES20.glGetUniformLocation(programId, "uNightFactor")
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        val status = IntArray(1)
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("SkyShader", GLES20.glGetShaderInfoLog(s))
        }
        return s
    }
}
