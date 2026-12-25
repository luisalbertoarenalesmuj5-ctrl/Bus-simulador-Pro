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

            void main() {
                vec4 texSample = (uUseTex > 0.5) ? texture2D(uTex, vTex) : vec4(1.0);
                vec3 baseColor = vColor * uColorTint * texSample.rgb;
                float outAlpha = uAlpha * texSample.a;
                if (outAlpha < 0.04) discard;

                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);

                // Wet surfaces darken slightly (rain albedo absorption)
                float wet = clamp(uWetness * max(n.y, 0.15), 0.0, 1.0);
                baseColor *= mix(1.0, 0.72, wet * 0.65);

                // Rich hemisphere sky/ground bounce lighting
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 groundBounce = uAmbientColor * vec3(0.56, 0.52, 0.46);
                vec3 skyBounce = uAmbientColor * vec3(0.96, 1.04, 1.16);
                vec3 ambient = mix(groundBounce, skyBounce, hemi);

                // Softened wrapped sun diffuse + gentle opposite fill
                float ndlRaw = dot(n, l);
                float ndl = max(ndlRaw, 0.0);
                float fill = max(-ndlRaw, 0.0) * 0.14 * hemi;
                vec3 lit = baseColor * (ambient + uLightColor * (ndl * 1.06 + fill));

                // Fast dual-lobe specular clearcoat (sharper when wet / Ultra Pro)
                vec3 halfVec = normalize(l + viewDir);
                float ndh = max(dot(n, halfVec), 0.0);
                float ndh2 = ndh * ndh;
                float ndh4 = ndh2 * ndh2;
                float ndh8 = ndh4 * ndh4;
                float ndh16 = ndh8 * ndh8;
                float ndh32 = ndh16 * ndh16;
                float specTight = mix(ndh16, ndh32, max(uUltraQuality, wet)) * mix(0.18, 0.48, max(wet, uUltraQuality * 0.42));
                float specBroad = ndh8 * mix(0.08, 0.18, wet);
                float upMask = mix(0.32, 1.0, clamp(n.y * 0.7 + 0.3, 0.0, 1.0));
                lit += uLightColor * (specTight + specBroad) * upMask * (1.0 - uEmissive);

                // Fast Fresnel sky reflection rim (x^3 instead of pow)
                float fres = 1.0 - max(dot(n, viewDir), 0.0);
                float fresnel = fres * fres * fres;
                float rimAmt = fresnel * mix(0.10, 0.28, max(uUltraQuality * 0.65, wet));
                lit += uFogColor * rimAmt * hemi * (1.0 - uEmissive);

                // Apply subtle emissive boost for headlights, windows, lamps, neon signs
                vec3 finalRgb = mix(lit, baseColor * 1.24, uEmissive);

                // Ultra Pro ACES Filmic tone mapping + micro-contrast grade
                if (uUltraQuality > 0.2) {
                    vec3 mapped = acesToneMap(finalRgb * mix(1.0, 1.08, uUltraQuality));
                    float lum = dot(mapped, vec3(0.299, 0.587, 0.114));
                    mapped = clamp(mix(vec3(lum), mapped, 1.08), 0.0, 1.0);
                    finalRgb = mix(finalRgb, mapped, clamp(uUltraQuality, 0.0, 1.0));
                }

                // Fast height-aware aerial perspective fog
                vec3 dVec = vWorldPos - uCameraPos;
                float dist = length(dVec);
                float fogLinear = clamp((dist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
                float heightAtten = clamp(1.0 - max(vWorldPos.y, 0.0) * 0.0065, 0.72, 1.06);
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
                for (int i = 0; i < 3; i++) {
                    v += a * vnoise(p);
                    p *= 2.05;
                    a *= 0.5;
                }
                return v;
            }

            void main() {
                float h = clamp((vUv.y - 0.30) / 0.70, 0.0, 1.0);
                // Smooth Rayleigh-style zenith gradient
                vec3 sky = mix(uHorizonColor, uTopColor, pow(h, 0.62));

                // Horizon atmospheric scattering glow band
                float horizonGlow = exp(-abs(vUv.y - 0.34) * 9.5) * 0.24;
                sky += mix(uSunColor, uHorizonColor, 0.45) * horizonGlow * (1.0 - uNightFactor * 0.55);

                // Sun / Moon disc & Mie scattering halo
                vec2 sunUv = vec2(uSunAzimuth, clamp(uSunHeight, 0.34, 0.88));
                vec2 diff = (vUv - sunUv) * vec2(1.65, 1.0);
                float d = length(diff);
                float halo = exp(-d * 6.5) * 0.42 * (1.0 - uCloudDensity * 0.45);
                float disc = smoothstep(0.048, 0.018, d) * (1.0 - uCloudDensity * 0.65);
                vec3 discCol = mix(uSunColor * 1.45, vec3(0.84, 0.90, 1.0), uNightFactor * 0.85);
                sky += uSunColor * halo + discCol * disc;

                // Twinkling high-altitude stars at night
                if (uNightFactor > 0.15 && vUv.y > 0.38) {
                    vec2 starCell = floor(vUv * vec2(210.0, 115.0));
                    float sr = hash(starCell);
                    if (sr > 0.992) {
                        float tw = 0.55 + 0.45 * sin(uTime * 2.5 + sr * 120.0);
                        sky += vec3(0.88, 0.93, 1.0) * tw * uNightFactor * smoothstep(0.38, 0.72, vUv.y) * (1.0 - uCloudDensity * 0.85);
                    }
                }

                // Soft drifting volumetric-style cloud layer
                if (vUv.y > 0.34) {
                    float elev = max(vUv.y - 0.28, 0.08);
                    vec2 cp = vec2((vUv.x - 0.5) / elev * 0.85 + uTime * 0.012, 0.72 / elev);
                    float n = fbm(cp * 2.4);
                    float thresh = mix(0.56, 0.36, uCloudDensity);
                    float cloudMask = smoothstep(thresh, thresh + 0.26, n);
                    cloudMask *= smoothstep(0.34, 0.50, vUv.y) * smoothstep(1.0, 0.88, vUv.y);
                    float cloudSun = clamp(0.45 + 0.55 * exp(-d * 3.2), 0.0, 1.0);
                    vec3 cloudBase = mix(vec3(0.95, 0.96, 1.0), vec3(0.24, 0.28, 0.36), uCloudDensity * 0.75 + uNightFactor * 0.82);
                    vec3 cloudLit = mix(cloudBase, uSunColor * 1.15, cloudSun * (1.0 - uNightFactor * 0.7) * 0.52);
                    sky = mix(sky, cloudLit, cloudMask * mix(0.52, 0.84, uCloudDensity));
                }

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
