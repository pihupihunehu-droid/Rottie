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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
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
import dev.rottie.app.ui.RottieAccent
import dev.rottie.app.ui.RottieColorScheme
import dev.rottie.app.ui.RottieMuted
import dev.rottie.app.ui.RottieShapes
import dev.rottie.app.ui.RottieTypography
import dev.rottie.app.ui.SlideUpSheet
import dev.rottie.app.ui.pressScale

private val UiMuted = RottieMuted
private val UiAccent = RottieAccent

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

    MaterialTheme(colorScheme = RottieColorScheme, typography = RottieTypography, shapes = RottieShapes) {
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
                            Column {
                                HorizontalDivider(color = Color(0x14FFFFFF))
                                RottieBottomBar(selected = tab, onSelect = { next ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    tab = next
                                })
                            }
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
                        .clickable { overlay = null },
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
                label = { Text(entry.name, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = RottieAccent,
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
    Text(title, style = MaterialTheme.typography.headlineLarge, color = Color.White)
    Spacer(Modifier.height(4.dp))
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = UiMuted)
}

/** Consistent list card: title + optional subtitle/value; chevron only when it navigates. */
@Composable
private fun ListCardRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    var mod = Modifier.fillMaxWidth().padding(vertical = 5.dp)
    if (onClick != null) mod = mod.pressScale().clickable(onClick = onClick)
    GlassSurface(mod) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            leadingContent?.invoke()
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                if (subtitle != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = UiMuted)
                }
            }
            if (value != null) Text(value, style = MaterialTheme.typography.bodySmall, color = UiMuted)
            trailingContent?.invoke()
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF405BFF), Color(0xFF7084FF)))),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(16.dp).clip(RoundedCornerShape(50)).background(Color.White))
            }
            Column(Modifier.weight(1f)) {
                Text("Rottie", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("Offline-first · Rust engine", style = MaterialTheme.typography.bodySmall, color = UiMuted)
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(UiAccent.copy(alpha = 0.14f))
                    .border(1.dp, UiAccent.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text("OFFLINE", style = MaterialTheme.typography.labelSmall, color = UiAccent)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Workspace", style = MaterialTheme.typography.headlineLarge, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text("Create, animate and export — no internet needed.", style = MaterialTheme.typography.bodySmall, color = UiMuted)
        Spacer(Modifier.height(18.dp))
        // Hero preview card — tap to open the editor.
        GlassSurface(Modifier.fillMaxWidth().pressScale().clickable(onClick = onOpen)) {
            Column {
                Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(150.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.radialGradient(listOf(UiAccent.copy(alpha = 0.30f), Color.Transparent))),
                    )
                    Box(
                        Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x12000000))
                            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.radialGradient(listOf(Color(0xFFB3D4FF), Color(0xFF3D5AFE)))),
                        )
                    }
                    Text(
                        "512×512",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x66000000))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Glow Circle", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("512×512 · 30 fps · 3.0 s", style = MaterialTheme.typography.bodySmall, color = UiMuted)
                    }
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Open editor", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onNew,
                modifier = Modifier.weight(1f).height(52.dp).pressScale(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("New project", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onImport,
                modifier = Modifier.weight(1f).height(52.dp).pressScale(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("Import Lottie", style = MaterialTheme.typography.labelLarge) }
        }
        Spacer(Modifier.height(24.dp))
        Text("Recent", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Spacer(Modifier.height(10.dp))
        val thumbs = listOf(
            Color(0xFF405BFF) to Color(0xFF7084FF),
            Color(0xFF8B7CFF) to Color(0xFFFF7EB6),
            Color(0xFF2ED3A3) to Color(0xFF428AFF),
        )
        repeat(3) { i ->
            val (c1, c2) = thumbs[i]
            ListCardRow(
                title = "Untitled ${i + 1}",
                subtitle = "512×512 · 30 fps · 3.0 s",
                showChevron = true,
                onClick = onOpen,
                leadingContent = {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(c1, c2))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(16.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.9f)))
                    }
                },
            )
        }
    }
}

@Composable
private fun ProjectsScreen(onOpen: () -> Unit) {
    val projects = listOf(
        Triple("Glow loader", "512×512 · 30 fps · 2.0 s", Color(0xFF405BFF) to Color(0xFF7084FF)),
        Triple("Button tap", "256×256 · 60 fps · 0.8 s", Color(0xFF8B7CFF) to Color(0xFFFF7EB6)),
        Triple("Onboarding", "800×600 · 30 fps · 4.5 s", Color(0xFF2ED3A3) to Color(0xFF428AFF)),
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("Projects", "Your animation projects")
        Spacer(Modifier.height(16.dp))
        projects.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowItems.forEach { (name, meta, colors) ->
                    GlassSurface(Modifier.weight(1f).pressScale().clickable(onClick = onOpen)) {
                        Column {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                                    .background(Brush.linearGradient(listOf(colors.first, colors.second))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Color(0x33FFFFFF))
                                        .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(name.take(1), style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                            }
                            Column(Modifier.padding(12.dp)) {
                                Text(name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                                Spacer(Modifier.height(2.dp))
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = UiMuted, maxLines = 1)
                            }
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AssetsScreen() {
    var selected by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current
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
        ).chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowItems.forEach { (name, description) ->
                    val isSelected = selected == name
                    val icon = when (name) {
                        "Shapes" -> Icons.Default.Star
                        "Icons" -> Icons.Default.Favorite
                        "Loaders" -> Icons.Default.Refresh
                        "Transitions" -> Icons.AutoMirrored.Filled.KeyboardArrowRight
                        "Text motion" -> Icons.Default.Edit
                        else -> Icons.Default.Build
                    }
                    GlassSurface(
                        Modifier.weight(1f).pressScale().clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selected = if (isSelected) null else name
                        },
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else UiAccent.copy(alpha = 0.14f),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else UiAccent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = UiAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
                            Spacer(Modifier.height(2.dp))
                            Text(description, style = MaterialTheme.typography.labelSmall, color = UiMuted, maxLines = 2)
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    value: String? = null,
    switchChecked: Boolean? = null,
    onSwitchChange: ((Boolean) -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        if (value != null) Text(value, style = MaterialTheme.typography.bodySmall, color = UiMuted)
        if (switchChecked != null && onSwitchChange != null) {
            Switch(checked = switchChecked, onCheckedChange = onSwitchChange)
        }
    }
}

@Composable
private fun SettingsScreen() {
    val version = remember { RottieCore.nativeVersion() }
    var snapping by remember { mutableStateOf(true) }
    var autosave by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("Settings", "Editor preferences")
        Spacer(Modifier.height(16.dp))
        GlassSurface(Modifier.fillMaxWidth()) {
            Column {
                SettingsRow(title = "Theme", value = "Dark")
                HorizontalDivider(color = Color(0x14FFFFFF))
                SettingsRow(title = "Default canvas", value = "512×512")
                HorizontalDivider(color = Color(0x14FFFFFF))
                SettingsRow(title = "Default FPS", value = "30 fps")
                HorizontalDivider(color = Color(0x14FFFFFF))
                SettingsRow(title = "Snapping", switchChecked = snapping, onSwitchChange = { snapping = it })
                HorizontalDivider(color = Color(0x14FFFFFF))
                SettingsRow(title = "Autosave", switchChecked = autosave, onSwitchChange = { autosave = it })
                HorizontalDivider(color = Color(0x14FFFFFF))
                SettingsRow(title = "Storage", value = "Local only")
            }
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
        Text("New project", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text("Canvas size and frame rate for this project.", style = MaterialTheme.typography.bodySmall, color = UiMuted)
        TextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(value = width, onValueChange = { width = it }, label = { Text("Width") }, modifier = Modifier.weight(1f), singleLine = true)
            TextField(value = height, onValueChange = { height = it }, label = { Text("Height") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        TextField(value = fps, onValueChange = { fps = it }, label = { Text("FPS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).pressScale(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).pressScale(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("Create", style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
private fun ImportSheet(onDismiss: () -> Unit) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Import Lottie", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(
            "Choose a .json or .lottie file from device storage. The source file is never modified.",
            style = MaterialTheme.typography.bodyMedium,
            color = UiMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).pressScale(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).pressScale(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("Open file picker", style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
private fun ExportSheet(onDismiss: () -> Unit) {
    var format by remember { mutableStateOf("Lottie JSON") }
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Export", style = MaterialTheme.typography.titleLarge, color = Color.White)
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
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).pressScale(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
            Button(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).pressScale(),
                shape = MaterialTheme.shapes.medium,
            ) { Text("Export $format", style = MaterialTheme.typography.labelLarge) }
        }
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
                Text("Preview", style = MaterialTheme.typography.titleLarge, color = Color.White)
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
                Text("frame ${frame.toInt()} · opacity ${opacity.toInt()}%", style = MaterialTheme.typography.bodySmall, color = UiMuted)
                Spacer(Modifier.height(10.dp))
                Text("Tap to close", color = Color(0xFF888888), fontSize = 11.sp)
            }
        }
    }
}
