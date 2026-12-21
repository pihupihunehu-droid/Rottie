package dev.rottie.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rottie.app.ui.GlassSurface
import dev.rottie.app.ui.RefractionBackdrop

enum class MainTab { Home, Projects, Assets, Settings }

sealed class Overlay { object NewProject : Overlay(); object Import : Overlay(); object Export : Overlay(); object Preview : Overlay() }

@Composable
fun RottieApp() {
    var tab by remember { mutableStateOf(MainTab.Home) }
    var editor by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }

    BackHandler(enabled = overlay != null || editor || tab != MainTab.Home) {
        when {
            overlay != null -> overlay = null
            editor -> editor = false
            tab != MainTab.Home -> tab = MainTab.Home
        }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF080C18)) {
            Box(Modifier.fillMaxSize()) {
                // Real glass: the shader in this layer bends the backdrop behind the UI.
                RefractionBackdrop(Modifier.fillMaxSize())

                if (editor) {
                    EditorScreen()
                    EditorTopBar(
                        onBack = { editor = false },
                        onPreview = { overlay = Overlay.Preview },
                        onExport = { overlay = Overlay.Export },
                    )
                } else {
                    Box(Modifier.fillMaxSize().padding(bottom = 72.dp)) {
                        when (tab) {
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
                    NavigationBar(containerColor = Color(0x22000000)) {
                        MainTab.entries.forEach { entry ->
                            NavigationBarItem(
                                selected = tab == entry,
                                onClick = { tab = entry },
                                icon = {},
                                label = { Text(entry.name, fontSize = 11.sp) },
                            )
                        }
                    }
                }

                overlay?.let { current ->
                    when (current) {
                        Overlay.NewProject -> SheetOverlay { NewProjectSheet(onDismiss = { overlay = null }) }
                        Overlay.Import -> SheetOverlay { ImportSheet(onDismiss = { overlay = null }) }
                        Overlay.Export -> SheetOverlay { ExportSheet(onDismiss = { overlay = null }) }
                        Overlay.Preview -> PreviewOverlay(onDismiss = { overlay = null })
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorTopBar(onBack: () -> Unit, onPreview: () -> Unit, onExport: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = Color(0x44FFFFFF))) { Text("‹ Back") }
        Text("EDITOR", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Button(onClick = onPreview, colors = ButtonDefaults.buttonColors(containerColor = Color(0x44FFFFFF))) { Text("Preview") }
        Button(onClick = onExport, colors = ButtonDefaults.buttonColors(containerColor = Color(0x55428AFF))) { Text("Export") }
    }
}

@Composable
private fun HomeScreen(onNew: () -> Unit, onImport: () -> Unit, onOpen: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(28.dp))
        Text("Workspace", fontSize = 30.sp, color = Color.White)
        Text("Offline-first · Rust engine", fontSize = 12.sp, color = Color(0xFF8AB4F8), fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onNew) { Text("New project") }
            Button(onClick = onImport, colors = ButtonDefaults.buttonColors(containerColor = Color(0x44FFFFFF))) { Text("Import Lottie") }
        }
        Spacer(Modifier.height(24.dp))
        Text("Recent", fontSize = 14.sp, color = Color(0xFFCCCCCC))
        Spacer(Modifier.height(8.dp))
        repeat(3) { i ->
            GlassSurface(Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onOpen)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Untitled ${i + 1}", color = Color.White)
                    Text("512×512 · 30 fps · 3.0 s", fontSize = 11.sp, color = Color(0xFFBBBBBB))
                }
            }
        }
    }
}

@Composable
private fun ProjectsScreen(onOpen: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(28.dp))
        Text("Projects", fontSize = 30.sp, color = Color.White)
        Spacer(Modifier.height(16.dp))
        listOf("Glow loader", "Button tap", "Onboarding").forEach { name ->
            GlassSurface(Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onOpen)) {
                Text(name, Modifier.padding(16.dp), color = Color.White)
            }
        }
    }
}

@Composable
private fun AssetsScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(28.dp))
        Text("Assets", fontSize = 30.sp, color = Color.White)
        Spacer(Modifier.height(16.dp))
        listOf("Shapes", "Icons", "Loaders", "Transitions", "Text motion", "My components").forEach { name ->
            GlassSurface(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(name, Modifier.padding(16.dp), color = Color.White)
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val version = remember { RottieCore.nativeVersion() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(28.dp))
        Text("Settings", fontSize = 30.sp, color = Color.White)
        Spacer(Modifier.height(16.dp))
        listOf("Theme", "Default canvas", "Default FPS", "Snapping", "Autosave", "Storage").forEach { name ->
            GlassSurface(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(name, Modifier.padding(16.dp), color = Color.White)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(version, fontSize = 11.sp, color = Color(0xFF8AB4F8), fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SheetOverlay(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .clickable(enabled = false) {},
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassSurface(Modifier.fillMaxWidth().padding(12.dp)) { content() }
    }
}

@Composable
private fun NewProjectSheet(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("Untitled") }
    var width by remember { mutableStateOf("512") }
    var height by remember { mutableStateOf("512") }
    var fps by remember { mutableStateOf("30") }
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("New project", color = Color.White, fontSize = 18.sp)
        TextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(value = width, onValueChange = { width = it }, label = { Text("Width") }, modifier = Modifier.weight(1f))
            TextField(value = height, onValueChange = { height = it }, label = { Text("Height") }, modifier = Modifier.weight(1f))
        }
        TextField(value = fps, onValueChange = { fps = it }, label = { Text("FPS") })
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Create") }
    }
}

@Composable
private fun ImportSheet(onDismiss: () -> Unit) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Import Lottie", color = Color.White, fontSize = 18.sp)
        Text("Choose a .json or .lottie file from device storage. The source file is never modified.", color = Color(0xFFCCCCCC), fontSize = 12.sp)
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Open file picker") }
    }
}

@Composable
private fun ExportSheet(onDismiss: () -> Unit) {
    var format by remember { mutableStateOf("Lottie JSON") }
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Export", color = Color.White, fontSize = 18.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Lottie JSON", "dotLottie", "GIF", "MP4").forEach { item ->
                FilterChip(selected = format == item, onClick = { format = item }, label = { Text(item, fontSize = 11.sp) })
            }
        }
        Text("Warning: gaussian blur is renderer-dependent. Motion/glow blur will be baked or use MP4/GIF.", color = Color(0xFFFFD54F), fontSize = 11.sp)
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Export $format") }
    }
}

@Composable
private fun PreviewOverlay(onDismiss: () -> Unit) {
    var frame by remember { mutableFloatStateOf(0f) }
    val opacity = RottieCore.nativeFadeOpacity(frame, 0f, 30f)
    Box(
        Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(Modifier.padding(24.dp)) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("FULLSCREEN PREVIEW", color = Color.White, fontSize = 14.sp)
                Spacer(Modifier.height(20.dp))
                Text("●", color = Color(0xFF8AB4F8), fontSize = 72.sp, modifier = Modifier.padding(16.dp))
                Slider(value = frame, valueRange = 0f..60f, onValueChange = { frame = it })
                Text("frame ${frame.toInt()} · opacity ${opacity.toInt()}%", color = Color(0xFFCCCCCC), fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Text("Tap to close", color = Color(0xFF888888), fontSize = 11.sp)
            }
        }
    }
}
