package dev.rottie.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * AGSL shader: samples the composited backdrop and displaces UVs around the
 * lens centre, with a tiny chromatic split at the rim. This actually BENDS
 * the background behind the glass — it is not a flat translucent overlay.
 */
private const val REFRACTION_AGSL = """
uniform shader image;
uniform float2 center;
uniform float radius;

half4 main(float2 xy) {
    float2 d = xy - center;
    float dist = length(d);
    float falloff = smoothstep(radius, 0.0, dist);
    float2 dir = d / max(dist, 1.0);
    float2 uv = xy - dir * falloff * 30.0;

    half4 mid = image.eval(uv);
    half4 red = image.eval(uv + dir * falloff * 3.0);
    half4 blue = image.eval(uv - dir * falloff * 3.0);
    return half4(red.r, mid.g, blue.b, mid.a);
}
"""

private class GlassBackdropView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun applyEffect() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val shader = RuntimeShader(REFRACTION_AGSL)
            shader.setFloatUniform("center", width / 2f, height / 2f)
            shader.setFloatUniform("radius", maxOf(width, height) * 0.48f)
            setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "image"))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setRenderEffect(RenderEffect.createBlurEffect(18f, 18f, Shader.TileMode.CLAMP))
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyEffect()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.rgb(8, 12, 24))

        paint.shader = RadialGradient(
            width * 0.28f, height * 0.22f, maxOf(width, height) * 0.55f,
            intArrayOf(Color.rgb(61, 90, 254), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        paint.shader = RadialGradient(
            width * 0.78f, height * 0.78f, maxOf(width, height) * 0.45f,
            intArrayOf(Color.argb(160, 255, 64, 129), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }
}

@Composable
fun RefractionBackdrop(modifier: Modifier = Modifier) {
    AndroidView(
        factory = { GlassBackdropView(it) },
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
fun AmbientBackdrop() {
    RefractionBackdrop()
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    corner: Shape = RoundedCornerShape(20.dp),
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .background(
                Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0x2EFFFFFF), androidx.compose.ui.graphics.Color(0x0CFFFFFF))),
                corner,
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0x77FFFFFF), androidx.compose.ui.graphics.Color(0x11FFFFFF))),
                corner,
            ),
    ) {
        content()
    }
}
