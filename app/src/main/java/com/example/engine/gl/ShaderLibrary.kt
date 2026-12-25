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
            uniform sampler2D uTex;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTex;
            varying vec3 vColor;
            void main() {
                vec4 texSample = (uUseTex > 0.5) ? texture2D(uTex, vTex) : vec4(1.0);
                vec3 baseColor = vColor * uColorTint * texSample.rgb;
                float outAlpha = uAlpha * texSample.a;
                if (outAlpha < 0.04) discard;

                vec3 n = normalize(vNormal);
                float ndl = max(dot(n, normalize(uLightDir)), 0.0);
                // Hemisphere bounce for richer daylight shading on shadowed faces
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = uAmbientColor * mix(0.62, 1.08, hemi);
                vec3 lit = baseColor * (ambient + uLightColor * ndl);

                // Subtle rim specularity on vehicles/water facing upward or toward sun
                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 halfVec = normalize(normalize(uLightDir) + viewDir);
                float spec = pow(max(dot(n, halfVec), 0.0), 18.0) * 0.14 * max(n.y, 0.2);
                lit += uLightColor * spec * (1.0 - uEmissive);

                vec3 finalRgb = mix(lit, baseColor * 1.15, uEmissive);

                float dist = length(vWorldPos - uCameraPos);
                float fogFactor = clamp((dist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
                finalRgb = mix(finalRgb, uFogColor, fogFactor * fogFactor);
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
            varying vec2 vUv;
            void main() {
                float h = clamp((vUv.y - 0.32) / 0.68, 0.0, 1.0);
                vec3 sky = mix(uHorizonColor, uTopColor, pow(h, 0.72));
                float band = exp(-abs(vUv.y - max(0.36, uSunHeight)) * 12.0) * 0.28;
                sky += uSunColor * band;
                gl_FragColor = vec4(sky, 1.0);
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
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }
}
