package dev.rottie.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rottie.app.ui.FadeScrim
import dev.rottie.app.ui.GlassSurface
import dev.rottie.app.ui.RefractionBackdrop
import dev.rottie.app.ui.SlideUpSheet
import dev.rottie.app.ui.pressScale

private val UiMuted = Color(0xFFA8B3C7)
private val UiAccent = Color(0xFF8AB4F8)

enum class MainTab { Home, Projects, Assets, Settings }

private fun MainTab.icon(): ImageVector = when (this) {
    MainTab.Home -> Icons.Default.Home
    MainTab.Projects -> Icons.AutoMirrored.Filled.List
    MainTab.Assets -> Icons.Default.Star
    MainTab.Settings -> Icons.Default.Settings
}

sealed class Overlay {
    object NewProject : Overlay()
    object Import : Overlay()
    object Export : Overlay()
    object Preview : Overlay()
}

@Composable
fun RottieApp() {
    var tab by remember { mutableStateOf(MainTab.Home) }
    var editor by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    // Remember the last overlay so the exit animation has content to animate.
    val lastOverlay = remember { mutableStateOf<Overlay?>(null) }
    if (overlay != null) lastOverlay.value = overlay
    val haptic = LocalHapticFeedback.current

    BackHandler(enabled = overlay != null || editor || tab != MainTab.Home) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        when {
            overlay != null -> overlay = null
            editor -> editor = false
            tab != MainTab.Home -> tab = MainTab.Home
        }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(Modifier.fillMaxSize()) {
            // Route transition: editor slides up over the tab shell and back down.
            AnimatedContent(
                targetState = editor,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically { it / 10 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically { it / 12 })
                },
                label = "route",
            ) { inEditor ->
                if (inEditor) {
                    Box(Modifier.fillMaxSize()) {
                        RefractionBackdrop(Modifier.fillMaxSize())
                        EditorScreen(
                            onBack = { editor = false },
                            onPreview = { overlay = Overlay.Preview },
                            onExport = { overlay = Overlay.Export },
                        )
                    }
                } else {
                    Scaffold(
                        containerColor = Color(0xFF080C18),
                        bottomBar = {
                            RottieBottomBar(selected = tab, onSelect = { next ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tab = next
                            })
                        },
                    ) { innerPadding ->
                        Box(Modifier.fillMaxSize().padding(innerPadding)) {
                            RefractionBackdrop(Modifier.fillMaxSize())
                            // Tab transitions follow direction (forward = slide left).
                            AnimatedContent(
                                targetState = tab,
                                transitionSpec = {
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { if (forward) it / 12 else -it / 12 }) togetherWith
                                        (fadeOut(tween(120)) + slideOutHorizontally(tween(180)) { if (forward) -it / 12 else it / 12 })
                                },
                                label = "tab",
                            ) { current ->
                                when (current) {
                                    MainTab.Home -> HomeScreen(
                                        onNew = { overlay = Overlay.NewProject },
                                        onImport = { overlay = Overlay.Import },
                                        onOpen = { editor = true },
                                    )
                                    MainTab.Projects -> ProjectsScreen(onOpen = { editor = true })
                                    MainTab.Assets -> AssetsScreen()
                                    MainTab.Settings -> SettingsScreen()
                                }
                            }
                        }
                    }
                }
            }

            // Overlays: scrim fades, sheet slides up. Exit works because the
            // last overlay stays remembered while visibility animates out.
            FadeScrim(visible = overlay != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0x88000000))
                        .clickable(enabled = false) {},
                )
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                SlideUpSheet(visible = overlay != null) {
                    lastOverlay.value?.let { current ->
                        GlassSurface(Modifier.fillMaxWidth().padding(12.dp)) {
                            when (current) {
                                Overlay.NewProject -> NewProjectSheet(onDismiss = { overlay = null })
                                Overlay.Import -> ImportSheet(onDismiss = { overlay = null })
                                Overlay.Export -> ExportSheet(onDismiss = { overlay = null })
                                Overlay.Preview -> PreviewOverlay(onDismiss = { overlay = null })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RottieBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    NavigationBar(
        containerColor = Color(0xE6080C18),
        tonalElevation = 0.dp,
    ) {
        MainTab.entries.forEach { entry ->
            NavigationBarItem(
                selected = selected == entry,
                onClick = { onSelect(entry) },
                icon = { Icon(entry.icon(), contentDescription = null, modifier = Modifier.pressScale()) },
                label = { Text(entry.name, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF8AB4F8),
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color(0xFF808899),
                    unselectedTextColor = Color(0xFF808899),
                    indicatorColor = Color(0x228AB4F8),
                ),
            )
        }
    }
}

@Composable
private fun ScreenHeader(title: String, subtitle: String) {
    Text(title, fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    Text(subtitle, fontSize = 12.sp, color = UiMuted)
}

/** Consistent list card: title + optional subtitle/value; chevron only when it navigates. */
@Composable
private fun ListCardRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    var mod = Modifier.fillMaxWidth().padding(vertical = 5.dp)
    if (onClick != null) mod = mod.pressScale().clickable(onClick = onClick)
    GlassSurface(mod) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, fontSize = 11.sp, color = UiMuted)
                }
            }
            if (value != null) Text(value, fontSize = 12.sp, color = Color(0xFFC7D2E4))
            if (showChevron) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = UiMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(onNew: () -> Unit, onImport: () -> Unit, onOpen: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("Workspace", "Offline-first · Rust engine")
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onNew,
                modifier = Modifier.weight(1f).pressScale(),
                shape = RoundedCornerShape(14.dp),
            ) { Text("New project", fontSize = 13.sp) }
            Button(
                onClick = onImport,
                modifier = Modifier.weight(1f).pressScale(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF)),
            ) { Text("Import Lottie", fontSize = 13.sp) }
        }
        Spacer(Modifier.height(24.dp))
        Text("Recent", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        repeat(3) { i ->
            ListCardRow(
                title = "Untitled ${i + 1}",
                subtitle = "512×512 · 30 fps · 3.0 s",
                showChevron = true,
                onClick = onOpen,
            )
        }
    }
}

@Composable
private fun ProjectsScreen(onOpen: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("Projects", "Your animation projects")
        Spacer(Modifier.height(16.dp))
        listOf(
            "Glow loader" to "512×512 · 30 fps · 2.0 s",
            "Button tap" to "256×256 · 60 fps · 0.8 s",
            "Onboarding" to "800×600 · 30 fps · 4.5 s",
        ).forEach { (name, meta) ->
            ListCardRow(title = name, subtitle = meta, showChevron = true, onClick = onOpen)
        }
    }
}

@Composable
private fun AssetsScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("Assets", "Reusable shapes, icons and motion")
        Spacer(Modifier.height(16.dp))
        listOf(
            "Shapes" to "Vector shape presets",
            "Icons" to "Icon library",
            "Loaders" to "Loading animations",
            "Transitions" to "Scene transitions",
            "Text motion" to "Kinetic type presets",
            "My components" to "Saved components",
        ).forEach { (name, description) ->
            ListCardRow(title = name, subtitle = description)
        }
    }
}

@Composable
private fun SettingsScreen() {
    val version = remember { RottieCore.nativeVersion() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("Settings", "Editor preferences")
        Spacer(Modifier.height(16.dp))
        listOf(
            "Theme" to "Dark",
            "Default canvas" to "512×512",
            "Default FPS" to "30",
            "Snapping" to "On",
            "Autosave" to "On",
            "Storage" to "Local",
        ).forEach { (name, value) ->
            ListCardRow(title = name, value = value)
        }
        Spacer(Modifier.height(12.dp))
        Text(version, fontSize = 11.sp, color = UiAccent, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun NewProjectSheet(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("Untitled") }
    var width by remember { mutableStateOf("512") }
    var height by remember { mutableStateOf("512") }
    var fps by remember { mutableStateOf("30") }
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("New project", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text("Canvas size and frame rate for this project.", color = UiMuted, fontSize = 12.sp)
        TextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(value = width, onValueChange = { width = it }, label = { Text("Width") }, modifier = Modifier.weight(1f), singleLine = true)
            TextField(value = height, onValueChange = { height = it }, label = { Text("Height") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        TextField(value = fps, onValueChange = { fps = it }, label = { Text("FPS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().pressScale(),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Create", fontSize = 13.sp) }
    }
}

@Composable
private fun ImportSheet(onDismiss: () -> Unit) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Import Lottie", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Choose a .json or .lottie file from device storage. The source file is never modified.",
            color = UiMuted, fontSize = 13.sp,
        )
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().pressScale(),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Open file picker", fontSize = 13.sp) }
    }
}

@Composable
private fun ExportSheet(onDismiss: () -> Unit) {
    var format by remember { mutableStateOf("Lottie JSON") }
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Export", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("Lottie JSON", "dotLottie", "GIF", "MP4").forEach { item ->
                FilterChip(
                    selected = format == item,
                    onClick = { format = item },
                    modifier = Modifier.pressScale(),
                    label = { Text(item, fontSize = 12.sp) },
                )
            }
        }
        Text(
            "Warning: gaussian blur is renderer-dependent. Motion/glow blur will be baked or use MP4/GIF.",
            color = Color(0xFFFFD54F),
            fontSize = 11.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x1AFFD54F))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        )
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().pressScale(),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Export $format", fontSize = 13.sp) }
    }
}

@Composable
private fun PreviewOverlay(onDismiss: () -> Unit) {
    var frame by remember { mutableFloatStateOf(0f) }
    val opacity = RottieCore.nativeFadeOpacity(frame, 0f, 30f)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(Modifier.padding(24.dp)) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Preview", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(20.dp))
                Box(
                    Modifier
                        .padding(16.dp)
                        .size(72.dp)
                        .graphicsLayer(alpha = (opacity / 100f).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(Brush.radialGradient(listOf(Color(0xFFB3D4FF), Color(0xFF3D5AFE)))),
                )
                Slider(value = frame, valueRange = 0f..60f, onValueChange = { frame = it })
                Text("frame ${frame.toInt()} · opacity ${opacity.toInt()}%", color = UiMuted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Text("Tap to close", color = Color(0xFF888888), fontSize = 11.sp)
            }
        }
    }
}
