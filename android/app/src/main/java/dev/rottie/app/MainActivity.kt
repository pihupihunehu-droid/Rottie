package dev.rottie.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0B1020)) {
                    EditorScreen()
                }
            }
        }
    }
}

@Composable
fun EditorScreen() {
    var frame by remember { mutableFloatStateOf(0f) }
    val version = remember { RottieCore.nativeVersion() }
    val opacity = RottieCore.nativeFadeOpacity(frame, 0f, 30f)
    val lottieJson = remember(frame) { RottieCore.nativeDemoJson(frame) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Rottie", fontSize = 32.sp, color = Color.White)
        Text(version, fontSize = 12.sp, color = Color(0xFF8AB4F8), fontFamily = FontFamily.Monospace)

        GlassCard {
            Text("PREVIEW · layer: Glow Circle", fontSize = 12.sp, color = Color(0xFFAAAAAA))
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer(alpha = (opacity / 100f).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(Brush.radialGradient(listOf(Color(0xFF8AB4F8), Color(0xFF3D5AFE)))),
                )
            }
        }

        GlassCard {
            Text("TIMELINE", fontSize = 12.sp, color = Color(0xFFAAAAAA))
            Slider(value = frame, valueRange = 0f..60f, onValueChange = { frame = it })
            Text(
                "Frame ${frame.toInt()}  ·  opacity ${opacity.toInt()}%",
                color = Color.White,
                fontFamily = FontFamily.Monospace,
            )
        }

        GlassCard {
            Text("LOTTIE EXPORT (Rust → JSON)", fontSize = 12.sp, color = Color(0xFFAAAAAA))
            Text(
                lottieJson,
                fontSize = 10.sp,
                color = Color(0xFFCCCCCC),
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x0DFFFFFF))))
            .padding(16.dp),
        content = content,
    )
}
