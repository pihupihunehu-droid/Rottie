package dev.rottie.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rottie.app.ui.pressScale
import dev.rottie.app.ui.rememberPulse
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RottieApp()
        }
    }
}

/**
 * Immersive editor — fixed zones, no whole-screen scroll.
 *  top bar (56) → tools (48) → canvas (weight 1f) → inspector (104) → timeline (196)
 */
@Composable
fun EditorScreen(
    onBack: () -> Unit,
    onPreview: () -> Unit,
    onExport: () -> Unit,
) {
    var frame by remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(false) }
    var tool by remember { mutableStateOf("Select") }
    var panel by remember { mutableStateOf("Layers") }
    val opacity = RottieCore.nativeFadeOpacity(frame, 0f, 30f)
    val version = remember { RottieCore.nativeVersion() }

    LaunchedEffect(playing) {
        while (playing) {
            delay(33L) // ~30 fps
            frame = if (frame >= 60f) 0f else frame + 1f
        }
    }

    Column(Modifier.fillMaxSize()) {
        EditorTopBar(
            title = "Glow Circle",
            version = version,
            onBack = {
                playing = false
                onBack()
            },
            onPreview = onPreview,
            onExport = onExport,
        )

        ToolStrip(selected = tool, onSelect = { tool = it })

        CanvasStage(
            modifier = Modifier.weight(1f),
            frame = frame,
            opacity = opacity,
            selectedTool = tool,
        )

        InspectorPanel(
            selected = panel,
            onSelect = { panel = it },
            frame = frame,
            opacity = opacity,
        )

        TimelinePanel(frame = frame, onFrameChange = { frame = it }, playing = playing, onTogglePlay = { playing = !playing })
    }
}

@Composable
private fun EditorTopBar(
    title: String,
    version: String,
    onBack: () -> Unit,
    onPreview: () -> Unit,
    onExport: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Color(0x99101622))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GlassButton("Back", onClick = onBack)
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, maxLines = 1)
            Text(version, color = Color(0xFF8AB4F8), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }
        GlassButton("Preview", onClick = onPreview)
        GlassButton("Export", onClick = onExport, accent = true)
    }
}

@Composable
private fun GlassButton(text: String, onClick: () -> Unit, accent: Boolean = false) {
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = Modifier.pressScale(),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = if (accent) Color(0x55428AFF) else Color(0x33FFFFFF),
            contentColor = Color.White,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, fontSize = 11.sp)
    }
}

@Composable
private fun ToolStrip(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(Color(0x660A0F1C))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("Select", "Shape", "Pen", "Text", "Image", "Eraser").forEach { name ->
            FilterChip(
                selected = selected == name,
                onClick = { onSelect(name) },
                modifier = Modifier.pressScale(),
                label = { Text(name, fontSize = 10.sp) },
            )
        }
    }
}

@Composable
private fun CanvasStage(modifier: Modifier, frame: Float, opacity: Float, selectedTool: String) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val step = 24f
                var x = 0f
                while (x <= size.width) {
                    drawLine(Color(0x10FFFFFF), Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(Color(0x10FFFFFF), Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
            }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Artboard with grid + selection handles — actual editor canvas feel.
        Box(
            modifier = Modifier
                .size(190.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x12000000))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val pulse = rememberPulse()
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer(
                        alpha = (opacity / 100f).coerceIn(0f, 1f),
                        scaleX = pulse,
                        scaleY = pulse,
                    )
                    .clip(RoundedCornerShape(50))
                    .background(Brush.radialGradient(listOf(Color(0xFFB3D4FF), Color(0xFF3D5AFE)))),
            )
            listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd).forEach { pos ->
                Box(
                    Modifier
                        .align(pos)
                        .offset(
                            x = if (pos == Alignment.TopStart || pos == Alignment.BottomStart) (-4).dp else 4.dp,
                            y = if (pos == Alignment.TopStart || pos == Alignment.TopEnd) (-4).dp else 4.dp,
                        )
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF8AB4F8)),
                )
            }
        }
        Text(
            "$selectedTool · frame ${frame.toInt()}",
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
            color = Color(0xFF8AB4F8),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun InspectorPanel(selected: String, onSelect: (String) -> Unit, frame: Float, opacity: Float) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .background(Color(0x88101622)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("Layers", "Transform", "Effects", "Easing").forEach { name ->
                FilterChip(selected = selected == name, onClick = { onSelect(name) }, modifier = Modifier.pressScale(), label = { Text(name, fontSize = 10.sp) })
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF8AB4F8)),
            )
            Column(Modifier.weight(1f)) {
                Text("Glow Circle", color = Color.White, fontSize = 12.sp)
                Text("shape · opacity ${opacity.toInt()}%", color = Color(0xFF999999), fontSize = 9.sp)
            }
            Text(
                "frame ${frame.toInt()}",
                color = Color(0xFF8AB4F8),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun TimelinePanel(
    frame: Float,
    onFrameChange: (Float) -> Unit,
    playing: Boolean,
    onTogglePlay: () -> Unit,
) {
    val raw = remember { RottieCore.nativeTimelineJson(frame) }
    val doc = remember(raw) { JSONObject(raw) }
    val tracks = doc.getJSONArray("tracks")
    val keyframes = doc.getJSONArray("keyframes")
    val pxPerFrame = 4f
    val haptic = LocalHapticFeedback.current
    var selectedKeyframe by remember { mutableStateOf<String?>(null) }
    var selectedClip by remember { mutableStateOf<String?>(null) }
    // Spring-following playhead: smooth during playback and scrubbing.
    val playheadX by animateDpAsState(
        targetValue = (frame * pxPerFrame).dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "playhead-x",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .height(196.dp)
            .background(Color(0x99080C18)),
    ) {
        // Transport row.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTogglePlay()
                },
                modifier = Modifier.pressScale(),
            ) {
                AnimatedContent(
                    targetState = playing,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                    label = "play-icon",
                ) { isPlaying ->
                    if (isPlaying) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(width = 3.dp, height = 14.dp).background(Color.White))
                            Box(Modifier.size(width = 3.dp, height = 14.dp).background(Color.White))
                        }
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                    }
                }
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onFrameChange((frame - 1f).coerceAtLeast(0f))
                },
                modifier = Modifier.pressScale(),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous frame", tint = Color.White)
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onFrameChange((frame + 1f).coerceAtMost(60f))
                },
                modifier = Modifier.pressScale(),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next frame", tint = Color.White)
            }
            Text(
                "${frame.toInt()}/60",
                color = Color(0xFF8AB4F8),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
            Slider(
                value = frame,
                valueRange = 0f..60f,
                onValueChange = onFrameChange,
                modifier = Modifier.weight(1f),
            )
        }

        // Ruler row.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .padding(start = 76.dp),
        ) {
            Box(Modifier.fillMaxWidth()) {
                for (f in 0..60 step 10) {
                    Box(
                        Modifier
                            .offset(x = (f * pxPerFrame).dp)
                            .width(1.dp)
                            .height(8.dp)
                            .background(Color(0x66FFFFFF)),
                    )
                    Text(
                        "$f",
                        modifier = Modifier.offset(x = (f * pxPerFrame).dp + 3.dp, y = 8.dp),
                        color = Color(0xFF777777),
                        fontSize = 8.sp,
                    )
                }
            }
        }

        // Dope-sheet rows.
        Column(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 8.dp, end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (i in 0 until tracks.length()) {
                TimelineTrackRow(
                    track = tracks.getJSONObject(i),
                    points = if (i < keyframes.length()) keyframes.getJSONObject(i).getJSONArray("points") else JSONArray(),
                    pxPerFrame = pxPerFrame,
                    playheadX = playheadX,
                    selectedKeyframe = selectedKeyframe,
                    onSelectKeyframe = { key ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedKeyframe = if (selectedKeyframe == key) null else key
                    },
                    selectedClip = selectedClip,
                    onSelectClip = { key ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedClip = if (selectedClip == key) null else key
                    },
                )
            }
        }
    }
}

@Composable
private fun TimelineTrackRow(
    track: JSONObject,
    points: JSONArray,
    pxPerFrame: Float,
    playheadX: Dp,
    selectedKeyframe: String?,
    onSelectKeyframe: (String) -> Unit,
    selectedClip: String?,
    onSelectClip: (String) -> Unit,
) {
    val trackId = track.optInt("id", 0)
    Row(
        modifier = Modifier.height(38.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            track.getString("name"),
            modifier = Modifier.width(68.dp),
            color = Color.White,
            fontSize = 9.sp,
            maxLines = 1,
        )
        Box(
            Modifier
                .width(260.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0x1AFFFFFF)),
        ) {
            val clips = track.getJSONArray("clips")
            for (j in 0 until clips.length()) {
                val clip = clips.getJSONObject(j)
                val left = clip.getDouble("start").toFloat() * pxPerFrame
                val width = ((clip.getDouble("end") - clip.getDouble("start")).toFloat() * pxPerFrame).coerceAtLeast(4f)
                val key = "$trackId:c$j"
                val isSelected = selectedClip == key
                val clipScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.04f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "clip-scale",
                )
                Box(
                    Modifier
                        .offset(x = left.dp)
                        .width(width.dp)
                        .height(28.dp)
                        .graphicsLayer { scaleX = clipScale; scaleY = clipScale }
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0x66428AFF), Color(0x338AB4F8))))
                        .border(if (isSelected) 2.dp else 0.dp, Color(0xFF69F0AE), RoundedCornerShape(4.dp))
                        .pressScale()
                        .clickable { onSelectClip(key) },
                )
            }
            for (k in 0 until points.length()) {
                val point = points.getJSONObject(k)
                val isHold = point.getString("kind") == "Hold"
                val key = "$trackId:k$k"
                val isSelected = selectedKeyframe == key
                val dotScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.5f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessHigh,
                    ),
                    label = "keyframe-scale",
                )
                Box(
                    Modifier
                        .offset(x = (point.getDouble("t").toFloat() * pxPerFrame).dp - 4.dp, y = 12.dp)
                        .size(8.dp)
                        .graphicsLayer {
                            rotationZ = if (isHold) 0f else 45f
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isHold) Color(0xFFFFD54F) else Color(0xFF69F0AE))
                        .border(if (isSelected) 1.dp else 0.dp, Color.White, RoundedCornerShape(2.dp))
                        .pressScale()
                        .clickable { onSelectKeyframe(key) },
                )
            }
            // Playhead follows the frame smoothly (spring from TimelinePanel).
            Box(
                Modifier
                    .offset(x = playheadX)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(Color(0xFFFF8A65)),
            )
        }
    }
}
