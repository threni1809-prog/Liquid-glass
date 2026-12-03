package com.example.glasslauncher.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.asComposeRenderEffect

object GlassAgslSources {

    const val LIQUID_GLASS_ARRAY_AGSL = """
uniform shader backdrop;
uniform float count;
uniform float4 shp[12];
uniform float4 prm[12];
uniform float4 ext[12];
uniform float4 fx;
uniform float4 dbg;

float sdf(float2 p, float4 s, float r) {
  float2 q = abs(p - s.xy) - s.zw + r;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float bend(float d, float b) {
  float safeB = max(b, 0.001);
  float t = clamp(1.0 + d / safeB, 0.0, 1.0);
  return 1.0 - sqrt(max(0.0, 1.0 - t * t));
}

float ign(float2 v) {
  return fract(52.9829189 * fract(dot(v, float2(0.06711056, 0.00583715))));
}

half4 main(float2 fc) {
  float2 p = fc;
  float cover = 0.0;
  float rim = 0.0;
  float tint = 0.0;
  float opaqueMix = 0.0;
  float localBlur = fx.x;
  float2 lastOff = float2(0.0);
  float2 lastNormal = float2(0.0);
  float minD = 9999.0;
  float boundsHit = 0.0;

  for (int k = 11; k >= 0; k--) {
    if (float(k) >= count) continue;
    float4 s = shp[k];
    float4 q = prm[k];
    float4 e = ext[k];

    if (dbg.x > 0.5 && dbg.x < 1.5) {
      float2 bp = abs(fc - s.xy) - s.zw;
      float boxD = max(bp.x, bp.y);
      if (abs(boxD) < 1.8) boundsHit = 1.0;
    }

    float d = sdf(p, s, q.x);
    minD = min(minD, d);

    if (d < 1.0) {
      float2 n = normalize(float2(
        sdf(p + float2(1.0, 0.0), s, q.x) - sdf(p - float2(1.0, 0.0), s, q.x),
        sdf(p + float2(0.0, 1.0), s, q.x) - sdf(p - float2(0.0, 1.0), s, q.x)) + 1e-5);
      float c = 1.0 - smoothstep(-0.7, 0.7, d);
      float2 off = -n * bend(d, q.y) * q.z;
      p += off * c;
      float l = dot(n, normalize(float2(-0.6, -0.8)));
      float rimCore = smoothstep(-2.2, -0.6, d) * (pow(abs(l), 3.0) * 0.75 + 0.12)
                    + smoothstep(-14.0, 0.0, d) * pow(max(l, 0.0), 2.0) * 0.12;
      float rimExtra = dbg.y * smoothstep(-3.0, -0.2, d) * pow(max(l, 0.0), 4.0) * 0.25;
      rim += c * fx.z * (rimCore + rimExtra);
      tint = max(tint, c * q.w);
      opaqueMix = max(opaqueMix, c * e.x);
      localBlur = max(localBlur, e.y);
      cover = max(cover, c);
      lastOff = off;
      lastNormal = n;
    }
  }

  float3 base = backdrop.eval(fc).rgb;

  if (dbg.x > 0.5) {
    if (dbg.x < 1.5) {
      return half4(half3(mix(base, float3(1.0, 0.12, 0.85), boundsHit)), 1.0);
    } else if (dbg.x < 2.5) {
      float ring = 0.5 + 0.5 * sin(minD * 0.42);
      float3 insideCol = mix(float3(0.05, 0.25, 0.85), float3(0.25, 0.75, 1.0), ring);
      float3 outsideCol = mix(float3(0.35, 0.12, 0.04), float3(1.0, 0.52, 0.12), ring);
      float3 fieldCol = minD < 0.0 ? insideCol : outsideCol;
      float edgeLine = 1.0 - smoothstep(0.0, 2.0, abs(minD));
      fieldCol = mix(fieldCol, float3(1.0), edgeLine);
      return half4(half3(mix(base, fieldCol, 0.72)), 1.0);
    } else if (dbg.x < 3.5) {
      float3 normCol = float3(lastNormal.x * 0.5 + 0.5, lastNormal.y * 0.5 + 0.5, 0.55);
      return half4(half3(mix(base, normCol, cover * 0.9)), 1.0);
    } else {
      float3 shiftCol = float3(
        clamp(lastOff.x * 0.045 + 0.5, 0.0, 1.0),
        clamp(lastOff.y * 0.045 + 0.5, 0.0, 1.0),
        0.72);
      return half4(half3(mix(base, shiftCol, cover * 0.9)), 1.0);
    }
  }

  float3 col = backdrop.eval(p).rgb;
  if (fx.y > 0.001 && cover > 0.0) {
    col = float3(
      backdrop.eval(p + lastOff * 0.09 * fx.y).r,
      col.g,
      backdrop.eval(p - lastOff * 0.09 * fx.y).b
    );
  }

  if (localBlur > 0.4 && cover > 0.0) {
    float3 sum = float3(0.0);
    float rot = ign(fc) * 6.2832;
    float ft = max(fx.w, 1.0);
    for (int i = 0; i < 16; i++) {
      if (float(i) >= ft) break;
      float a = float(i) * 2.39996 + rot;
      sum += backdrop.eval(p + float2(cos(a), sin(a)) * sqrt((float(i) + 0.5) / ft) * localBlur).rgb;
    }
    col = mix(col, sum / ft, clamp(localBlur / 5.0, 0.0, 1.0));
  }

  col = mix(col, float3(0.06, 0.07, 0.12), tint);
  float lum = dot(col, float3(0.299, 0.587, 0.114));
  col = mix(float3(lum), col, 1.18) * 1.02 + 0.03 + rim;
  col = mix(col, float3(0.97, 0.98, 1.0), opaqueMix);

  return half4(half3(mix(base, col, cover)), 1.0);
}
"""

    val LIQUID_GLASS_SCALAR_AGSL: String by lazy {
        val uniforms = buildString {
            for (i in 0 until 12) {
                appendLine("uniform float4 shp$i;")
                appendLine("uniform float4 prm$i;")
                appendLine("uniform float4 ext$i;")
            }
        }
        val selectorFn = """
float4 getShp(int k) {
${(0 until 11).joinToString("\n") { "  if (k == $it) return shp$it;" }}
  return shp11;
}
float4 getPrm(int k) {
${(0 until 11).joinToString("\n") { "  if (k == $it) return prm$it;" }}
  return prm11;
}
float4 getExt(int k) {
${(0 until 11).joinToString("\n") { "  if (k == $it) return ext$it;" }}
  return ext11;
}
"""
        LIQUID_GLASS_ARRAY_AGSL
            .replace("uniform float4 shp[12];\nuniform float4 prm[12];\nuniform float4 ext[12];", uniforms + selectorFn)
            .replace("shp[k]", "getShp(k)")
            .replace("prm[k]", "getPrm(k)")
            .replace("ext[k]", "getExt(k)")
    }

    const val FXAA_POST_AGSL = """
uniform shader content;
uniform float strength;

float luma(float3 c) {
  return dot(c, float3(0.299, 0.587, 0.114));
}

half4 main(float2 fc) {
  float3 rgbM = content.eval(fc).rgb;
  if (strength <= 0.01) return half4(half3(rgbM), 1.0);

  float3 rgbN = content.eval(fc + float2(0.0, -1.0)).rgb;
  float3 rgbS = content.eval(fc + float2(0.0, 1.0)).rgb;
  float3 rgbW = content.eval(fc + float2(-1.0, 0.0)).rgb;
  float3 rgbE = content.eval(fc + float2(1.0, 0.0)).rgb;

  float lM = luma(rgbM);
  float lN = luma(rgbN);
  float lS = luma(rgbS);
  float lW = luma(rgbW);
  float lE = luma(rgbE);

  float lMin = min(lM, min(min(lN, lS), min(lW, lE)));
  float lMax = max(lM, max(max(lN, lS), max(lW, lE)));
  float lRange = lMax - lMin;

  if (lRange < max(0.04, lMax * 0.12)) {
    return half4(half3(rgbM), 1.0);
  }

  float3 avg = (rgbN + rgbS + rgbW + rgbE) * 0.25;
  float edgeHorz = abs((lW + lE) - 2.0 * lM);
  float edgeVert = abs((lN + lS) - 2.0 * lM);
  float2 dir = edgeHorz >= edgeVert ? float2(0.0, 1.0) : float2(1.0, 0.0);
  float3 rgbA = content.eval(fc + dir * 0.5).rgb;
  float3 rgbB = content.eval(fc - dir * 0.5).rgb;
  float3 blended = mix(avg, (rgbA + rgbB) * 0.5, 0.65);
  float blendAmt = clamp(lRange * 1.4, 0.0, 0.75) * strength;

  return half4(half3(mix(rgbM, blended, blendAmt)), 1.0);
}
"""
}

@RequiresApi(33)
class GlassShaderEngine {

    private enum class Mode { ARRAY, SCALAR, FAILED }

    private var mode: Mode = Mode.ARRAY
    private var glassShader: RuntimeShader? = null
    private var fxaaShader: RuntimeShader? = null

    private val shpArray = FloatArray(48)
    private val prmArray = FloatArray(48)
    private val extArray = FloatArray(48)

    var lastError: String? = null
        private set

    val isUsingFallback: Boolean
        get() = mode == Mode.FAILED

    init {
        initShaders()
    }

    private fun initShaders() {
        try {
            glassShader = RuntimeShader(GlassAgslSources.LIQUID_GLASS_ARRAY_AGSL)
            fxaaShader = RuntimeShader(GlassAgslSources.FXAA_POST_AGSL)
            mode = Mode.ARRAY
        } catch (t: Throwable) {
            Log.w(TAG, "Array uniform AGSL failed, trying scalar uniform fallback", t)
            try {
                glassShader = RuntimeShader(GlassAgslSources.LIQUID_GLASS_SCALAR_AGSL)
                fxaaShader = RuntimeShader(GlassAgslSources.FXAA_POST_AGSL)
                mode = Mode.SCALAR
            } catch (t2: Throwable) {
                Log.e(TAG, "AGSL compilation failed completely, switching to API 31 fallback", t2)
                lastError = t2.message ?: "RuntimeShader compile error"
                mode = Mode.FAILED
            }
        }
    }

    fun buildComposeRenderEffect(
        specs: List<GlassSpec>,
        fx: GlassFx
    ): androidx.compose.ui.graphics.RenderEffect? {
        if (mode == Mode.FAILED) return null
        val shader = glassShader ?: return null

        val count = specs.size.coerceAtMost(fx.maxShapes).coerceAtMost(12)
        val scale = fx.renderScale

        return try {
            if (mode == Mode.ARRAY) {
                uploadArrayUniforms(shader, specs, count, scale, fx)
            } else {
                uploadScalarUniforms(shader, specs, count, scale, fx)
            }

            val glassEffect = RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
            val finalEffect = if (fx.antiAliasing > 0.01f && fxaaShader != null) {
                val post = fxaaShader!!
                post.setFloatUniform("strength", fx.antiAliasing)
                val fxaaEffect = RenderEffect.createRuntimeShaderEffect(post, "content")
                RenderEffect.createChainEffect(fxaaEffect, glassEffect)
            } else {
                glassEffect
            }
            finalEffect.asComposeRenderEffect()
        } catch (t: Throwable) {
            if (mode == Mode.ARRAY) {
                Log.w(TAG, "Array uniform upload rejected at runtime, switching to scalar uniforms", t)
                return try {
                    glassShader = RuntimeShader(GlassAgslSources.LIQUID_GLASS_SCALAR_AGSL)
                    mode = Mode.SCALAR
                    buildComposeRenderEffect(specs, fx)
                } catch (t2: Throwable) {
                    Log.e(TAG, "Scalar fallback upload failed", t2)
                    lastError = t2.message ?: "Uniform upload failure"
                    mode = Mode.FAILED
                    null
                }
            }
            Log.e(TAG, "Shader execution failed, switching to fallback", t)
            lastError = t.message ?: "Shader execution failure"
            mode = Mode.FAILED
            null
        }
    }

    private fun uploadArrayUniforms(
        shader: RuntimeShader,
        specs: List<GlassSpec>,
        count: Int,
        scale: Float,
        fx: GlassFx
    ) {
        for (i in 0 until count) {
            val s = specs[i]
            val idx = i * 4
            shpArray[idx] = s.cx * scale
            shpArray[idx + 1] = s.cy * scale
            shpArray[idx + 2] = s.halfW * scale
            shpArray[idx + 3] = s.halfH * scale

            prmArray[idx] = s.corner * scale
            prmArray[idx + 1] = s.bevel * scale
            prmArray[idx + 2] = s.amp * scale
            prmArray[idx + 3] = s.tint

            extArray[idx] = s.opaqueMix
            extArray[idx + 1] = s.minBlurPx * scale
            extArray[idx + 2] = 0f
            extArray[idx + 3] = 0f
        }
        shader.setFloatUniform("count", count.toFloat())
        shader.setFloatUniform("shp", shpArray)
        shader.setFloatUniform("prm", prmArray)
        shader.setFloatUniform("ext", extArray)
        shader.setFloatUniform(
            "fx",
            fx.frostPx * scale,
            fx.dispersion,
            fx.highlights,
            fx.taps.toFloat()
        )
        shader.setFloatUniform("dbg", fx.debugViewIndex, fx.extraRim, 0f, 0f)
    }

    private fun uploadScalarUniforms(
        shader: RuntimeShader,
        specs: List<GlassSpec>,
        count: Int,
        scale: Float,
        fx: GlassFx
    ) {
        for (i in 0 until 12) {
            if (i < count) {
                val s = specs[i]
                shader.setFloatUniform("shp$i", s.cx * scale, s.cy * scale, s.halfW * scale, s.halfH * scale)
                shader.setFloatUniform("prm$i", s.corner * scale, s.bevel * scale, s.amp * scale, s.tint)
                shader.setFloatUniform("ext$i", s.opaqueMix, s.minBlurPx * scale, 0f, 0f)
            } else {
                shader.setFloatUniform("shp$i", 0f, 0f, 0f, 0f)
                shader.setFloatUniform("prm$i", 0f, 1f, 0f, 0f)
                shader.setFloatUniform("ext$i", 0f, 0f, 0f, 0f)
            }
        }
        shader.setFloatUniform("count", count.toFloat())
        shader.setFloatUniform(
            "fx",
            fx.frostPx * scale,
            fx.dispersion,
            fx.highlights,
            fx.taps.toFloat()
        )
        shader.setFloatUniform("dbg", fx.debugViewIndex, fx.extraRim, 0f, 0f)
    }

    companion object {
        private const val TAG = "GlassShaderEngine"

        @RequiresApi(Build.VERSION_CODES.S)
        fun createBlurFallbackEffect(radiusPx: Float): androidx.compose.ui.graphics.RenderEffect? {
            if (radiusPx < 0.5f) return null
            return RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                android.graphics.Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
    }
}
