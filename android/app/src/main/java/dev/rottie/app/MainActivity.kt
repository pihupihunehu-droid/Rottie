package dev.rottie.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rottie.app.ui.GlassSurface
import dev.rottie.app.ui.RottieAccent
import dev.rottie.app.ui.RottieMuted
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

/** Per-track lane colours (editor data colours, like After Effects layer colours). */
private val TrackColors = listOf(
    Color(0xFF428AFF),
    Color(0xFF8B7CFF),
    Color(0xFF2ED3A3),
    Color(0xFFFF7EB6),
)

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
    val haptic = LocalHapticFeedback.current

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

        ToolStrip(
            selected = tool,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                tool = it
            },
        )

        CanvasStage(
            modifier = Modifier.weight(1f),
            frame = frame,
            opacity = opacity,
            selectedTool = tool,
        )

        InspectorPanel(
            selected = panel,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                panel = it
            },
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
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x33FFFFFF))
                .pressScale()
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
            Text(version, color = RottieAccent, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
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
        shape = MaterialTheme.shapes.small,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = if (accent) MaterialTheme.colorScheme.primary else Color(0x33FFFFFF),
            contentColor = Color.White,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ToolStrip(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x660A0F1C))
                .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(20.dp))
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Select", "Shape", "Pen", "Text", "Image", "Eraser").forEach { name ->
                    val isSelected = selected == name
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFF405BFF) else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "tool-pill",
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .pressScale()
                            .clickable { onSelect(name) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) Color.White else RottieMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CanvasStage(modifier: Modifier, frame: Float, opacity: Float, selectedTool: String) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val step = 28.dp.toPx()
                var x = 0f
                while (x <= size.width) {
                    drawLine(Color(0x14FFFFFF), Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(Color(0x14FFFFFF), Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
            }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Artboard with grid + selection handles — actual editor canvas feel.
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x12000000))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            // Safe-area guide inside the artboard.
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp)),
            )
            // Soft glow halo behind the object (glow, not shadow).
            Box(
                Modifier
                    .size(170.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.radialGradient(listOf(Color(0x38428AFF), Color.Transparent))),
            )
            val pulse = rememberPulse()
            Box(
                modifier = Modifier
                    .size(118.dp)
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
                            x = if (pos == Alignment.TopStart || pos == Alignment.BottomStart) (-5).dp else 5.dp,
                            y = if (pos == Alignment.TopStart || pos == Alignment.TopEnd) (-5).dp else 5.dp,
                        )
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(RottieAccent)
                        .border(1.dp, Color.White, RoundedCornerShape(3.dp)),
                )
            }
        }
        Text(
            "$selectedTool · frame ${frame.toInt()}",
            modifier = Modifier
                .align(Alignment.TopStart)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x66080C18))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            color = RottieAccent,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun InspectorPanel(selected: String, onSelect: (String) -> Unit, frame: Float, opacity: Float) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(118.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        GlassSurface(Modifier.fillMaxSize()) {
            Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("Layers", "Transform", "Effects", "Easing").forEach { name ->
                FilterChip(selected = selected == name, onClick = { onSelect(name) }, modifier = Modifier.pressScale(), label = { Text(name, fontSize = 11.sp) })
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
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(RottieAccent)
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(4.dp)),
            )
            Column(Modifier.weight(1f)) {
                Text("Glow Circle", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text("shape · opacity ${opacity.toInt()}%", color = RottieMuted, fontSize = 10.sp)
            }
            Text(
                "frame ${frame.toInt()}",
                color = RottieAccent,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
        // Panel-aware detail line: selecting a tab now changes visible content,
        // not just the chip colour.
        Text(
            text = when (selected) {
                "Transform" -> "Position 95, 95 · Scale 100% · Rotation 0°"
                "Effects" -> "Gaussian Blur · 8 px · renderer-dependent"
                "Easing" -> "Ease out · bezier keys · frame ${frame.toInt()}"
                else -> "1 shape layer in this composition"
            },
            modifier = Modifier.padding(start = 12.dp, top = 6.dp, end = 12.dp),
            color = RottieMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
        )
            }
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
                color = RottieAccent,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
            Slider(
                value = frame,
                valueRange = 0f..60f,
                onValueChange = onFrameChange,
                modifier = Modifier.weight(1f),
            )
        }

        // Ruler + dope sheet: track labels stay fixed on the left while only
        // the lanes (and the ruler above them) scroll horizontally.
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.width(80.dp).padding(start = 8.dp)) {
                Spacer(Modifier.height(22.dp))
                for (i in 0 until tracks.length()) {
                    Box(
                        Modifier
                            .height(42.dp)
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(TrackColors[i % TrackColors.size]),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tracks.getJSONObject(i).getString("name"),
                                color = Color.White,
                                fontSize = 10.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
            ) {
                Column(Modifier.width(260.dp).padding(end = 12.dp)) {
                    Box(Modifier.height(22.dp).fillMaxWidth()) {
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
                                color = Color(0xFF8A94A6),
                                fontSize = 9.sp,
                            )
                        }
                    }
                    for (i in 0 until tracks.length()) {
                        Box(
                            Modifier.height(42.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            TimelineLane(
                                track = tracks.getJSONObject(i),
                                points = if (i < keyframes.length()) keyframes.getJSONObject(i).getJSONArray("points") else JSONArray(),
                                pxPerFrame = pxPerFrame,
                                color = TrackColors[i % TrackColors.size],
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
                // Continuous playhead across ruler + lanes (editor reference pattern).
                Box(
                    Modifier
                        .offset(x = playheadX)
                        .width(2.dp)
                        .height((22 + tracks.length() * 42).dp)
                        .background(Color(0xFFFF8A65)),
                )
                Box(
                    Modifier
                        .offset(x = playheadX - 3.dp, y = 1.dp)
                        .size(8.dp)
                        .graphicsLayer { rotationZ = 45f }
                        .background(Color(0xFFFF8A65)),
                )
            }
        }
    }
}

@Composable
private fun TimelineLane(
    track: JSONObject,
    points: JSONArray,
    pxPerFrame: Float,
    color: Color,
    selectedKeyframe: String?,
    onSelectKeyframe: (String) -> Unit,
    selectedClip: String?,
    onSelectClip: (String) -> Unit,
) {
    val trackId = track.optInt("id", 0)
    Box(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0x1AFFFFFF))
            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(5.dp)),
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
                        .offset(x = left.dp, y = 2.dp)
                        .width(width.dp)
                        .height(28.dp)
                        .graphicsLayer { scaleX = clipScale; scaleY = clipScale }
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color.copy(alpha = 0.3f))))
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
                // 20dp touch wrapper around the 8dp diamond so it's tappable.
                Box(
                    Modifier
                        .offset(x = (point.getDouble("t").toFloat() * pxPerFrame).dp - 10.dp, y = 6.dp)
                        .size(20.dp)
                        .pressScale()
                        .clickable { onSelectKeyframe(key) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .graphicsLayer {
                                rotationZ = if (isHold) 0f else 45f
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isHold) Color(0xFFFFD54F) else Color(0xFF69F0AE))
                            .border(if (isSelected) 1.dp else 0.dp, Color.White, RoundedCornerShape(2.dp)),
                    )
                }
            }
        // Continuous playhead is drawn by TimelinePanel across ruler + lanes.
    }
}
