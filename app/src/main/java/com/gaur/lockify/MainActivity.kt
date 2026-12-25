package com.gaur.lockify

import android.os.Bundle
import android.os.Build
import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class LockTheme(
    val id: String,
    val name: String,
    val subtitle: String,
    val background: Color,
    val accent: Color,
    val glow: Color
)

private val themes = listOf(
    LockTheme("amoled", "AMOLED Minimal", "Pure black · calm typography", Color(0xFF030407), Color(0xFFE9F0FF), Color(0xFF536B91)),
    LockTheme("ice", "Arctic Glass", "Cool glass · soft blue glow", Color(0xFF101B2B), Color(0xFFB9E5FF), Color(0xFF397EB5)),
    LockTheme("violet", "Midnight Violet", "Deep tones · violet accents", Color(0xFF171020), Color(0xFFE0C8FF), Color(0xFF8756B5)),
    LockTheme("silver", "Silver Mist", "Monochrome · clean and quiet", Color(0xFF17191D), Color(0xFFF0F1F4), Color(0xFF858D9B))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("lockify", MODE_PRIVATE)
        setContent { LockifyGate(prefs) { LockifyApp(prefs.getString("theme", null), prefs) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } } }
    }
}

@Composable
private fun LockifyApp(initialTheme: String?, prefs: android.content.SharedPreferences, onAccessibility: () -> Unit) {
    val context = LocalContext.current
    var selectedThemeId by remember { mutableStateOf(initialTheme) }
    var screen by remember { mutableStateOf(if (initialTheme == null) "gallery" else "home") }
    var chosenId by remember { mutableStateOf(themes.first().id) }
    var editing by remember { mutableStateOf(false) }
    var clockX by remember { mutableFloatStateOf(0f) }
    var clockY by remember { mutableFloatStateOf(0f) }
    var savedDesigns by remember { mutableStateOf(prefs.getStringSet("designs", setOf("My first design"))?.toList() ?: listOf("My first design")) }
    var activeDesign by remember { mutableStateOf(savedDesigns.firstOrNull() ?: "My first design") }
    val theme = themes.firstOrNull { it.id == selectedThemeId } ?: themes.first()

    MaterialTheme(colorScheme = darkColorScheme(
        background = Color(0xFF080B12),
        surface = Color(0xFF151B27),
        primary = Color(0xFF9BD8FF),
        onPrimary = Color(0xFF07111D),
        onBackground = Color(0xFFF4F7FC),
        onSurface = Color(0xFFF4F7FC)
    )) {
        Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101827), Color(0xFF080B12), Color(0xFF05070B))))
        ) {
            when (screen) {
                "gallery" -> ThemeGallery(
                    chosenId = chosenId,
                    onChoose = { chosenId = it },
                    onApply = {
                        selectedThemeId = chosenId
                        prefs.edit().putString("theme", chosenId).apply()
                        screen = "home"
                    }
                )
                "home" -> HomeScreen(
                    theme = theme,
                    activeDesign = activeDesign,
                    designs = savedDesigns,
                    editing = editing,
                    clockX = clockX,
                    clockY = clockY,
                    onEdit = { editing = !editing },
                    onTheme = { screen = "gallery"; chosenId = theme.id },
                    onAccessibility = onAccessibility,
                    onFeatures = { screen = "features" },
                    onSave = {
                        val name = "Design ${savedDesigns.size + 1}"
                        savedDesigns = savedDesigns + name
                        activeDesign = name
                        prefs.edit().putStringSet("designs", savedDesigns.toSet()).apply()
                    },
                    onSelectDesign = { activeDesign = it },
                    onDrag = { dx, dy -> clockX = (clockX + dx).coerceIn(-180f, 180f); clockY = (clockY + dy).coerceIn(-220f, 220f) }
                )
                "features" -> FeatureStudio(
                    prefs = prefs,
                    onBack = { screen = "home" },
                    onStartAod = {
                        val serviceIntent = Intent(context, AodService::class.java).setAction(AodService.ACTION_START)
                        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(serviceIntent) else context.startService(serviceIntent)
                    },
                    onStopAod = { context.stopService(Intent(context, AodService::class.java)) },
                    onOverlayPermission = { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                    onMusicPermission = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                )
            }
        }
    }
}

@Composable
private fun ThemeGallery(chosenId: String, onChoose: (String) -> Unit, onApply: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(26.dp))
        Text("GAUR", color = Color(0xFF9BD8FF), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
        Text("LOCKIFY", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
        Text("Choose the look of your lock screen.", color = Color(0xFFABB7C9), fontSize = 15.sp)
        Spacer(Modifier.height(26.dp))
        Text("THEME GALLERY", color = Color(0xFF9BD8FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(14.dp))
        themes.forEach { item ->
            ThemeCard(item, chosenId == item.id, Modifier.fillMaxWidth().padding(bottom = 12.dp)) { onChoose(item.id) }
        }
        Spacer(Modifier.weight(1f))
        Button(onClick = onApply, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) {
            Icon(Icons.Rounded.Check, null)
            Spacer(Modifier.width(8.dp))
            Text("Apply selected theme", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun ThemeCard(item: LockTheme, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(22.dp))
            .shadow(if (selected) 18.dp else 8.dp, RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = if (selected) .14f else .085f), Color.White.copy(alpha = .025f))))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) item.accent.copy(alpha = .85f) else Color.White.copy(alpha = .12f), RoundedCornerShape(22.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(78.dp).height(100.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.verticalGradient(listOf(item.glow.copy(alpha = 0.48f), item.background, Color.Black)))
                .border(1.dp, Color.White.copy(alpha = .16f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("09:41", color = item.accent, fontSize = 18.sp, fontWeight = FontWeight.Light)
                Text("MON, 21 DEC", color = item.accent.copy(alpha = .7f), fontSize = 6.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(13.dp))
                Box(Modifier.size(18.dp).border(1.dp, item.accent.copy(alpha = .55f), CircleShape))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(item.subtitle, color = Color(0xFF9BA8BB), fontSize = 12.sp)
        }
        if (selected) Icon(Icons.Rounded.Check, null, tint = item.accent)
    }
}

@Composable
private fun HomeScreen(
    theme: LockTheme,
    activeDesign: String,
    designs: List<String>,
    editing: Boolean,
    clockX: Float,
    clockY: Float,
    onEdit: () -> Unit,
    onTheme: () -> Unit,
    onAccessibility: () -> Unit,
    onFeatures: () -> Unit,
    onSave: () -> Unit,
    onSelectDesign: (String) -> Unit,
    onDrag: (Float, Float) -> Unit
) {
    var showDesigns by remember { mutableStateOf(false) }
    var aodPreview by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("GAUR LOCKIFY", color = theme.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(activeDesign, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onTheme) { Icon(Icons.Rounded.Palette, "Themes", tint = Color.White) }
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit", tint = Color.White) }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().weight(1f).shadow(24.dp, RoundedCornerShape(30.dp)).clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(theme.glow.copy(alpha = .42f), theme.background.copy(alpha = .96f), Color.Black)))
            .border(1.dp, Color.White.copy(alpha = .19f), RoundedCornerShape(30.dp))) {
            Box(Modifier.align(Alignment.TopEnd).offset(x = 32.dp, y = (-24).dp).size(170.dp).blur(42.dp).background(theme.accent.copy(alpha = .15f), CircleShape))
            Box(Modifier.align(Alignment.BottomStart).offset(x = (-30).dp, y = 24.dp).size(140.dp).blur(45.dp).background(theme.glow.copy(alpha = .24f), CircleShape))
            Text("MONDAY  ·  21 DECEMBER", Modifier.align(Alignment.TopCenter).padding(top = 35.dp), color = theme.accent.copy(alpha = .72f), fontSize = 10.sp, letterSpacing = 2.sp)
            Column(
                Modifier.align(Alignment.Center).offset { IntOffset(clockX.roundToInt(), clockY.roundToInt()) }
                    .pointerInput(editing) { if (editing) detectDragGestures { change, drag -> change.consume(); onDrag(drag.x, drag.y) } }
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), color = theme.accent, fontSize = 66.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-2).sp)
                Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()), color = theme.accent.copy(alpha = .72f), fontSize = 13.sp)
                Spacer(Modifier.height(28.dp))
                Box(Modifier.size(46.dp).border(1.dp, theme.accent.copy(alpha = .55f), CircleShape), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(7.dp).background(theme.accent.copy(alpha = .8f), CircleShape))
                }
            }
            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("BATTERY  100%", color = theme.accent.copy(alpha = .7f), fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(12.dp))
                Text("Swipe up to unlock", color = theme.accent.copy(alpha = .55f), fontSize = 11.sp)
            }
            if (editing) {
                Text("DRAG CLOCK TO POSITION", Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = .12f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White, fontSize = 9.sp, letterSpacing = 1.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Always-On preview", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("AMOLED-style screen preview", color = Color(0xFF9BA8BB), fontSize = 11.sp)
            }
            Switch(checked = aodPreview, onCheckedChange = { aodPreview = it })
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { showDesigns = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.PhoneAndroid, null); Spacer(Modifier.width(6.dp)); Text("My designs")
            }
            Button(onClick = onSave, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Save, null); Spacer(Modifier.width(6.dp)); Text("Save design")
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onFeatures,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) { Text("AOD, charging & music studio") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onAccessibility,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Accessibility setup") }
        Text("Optional helper only · does not replace Samsung's secure device lock", color = Color(0xFF8492A8), fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Text(if (editing) "Editor is on · drag the clock to reposition it" else "Preview mode · tap Edit to customize your layout", color = Color(0xFF8492A8), fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
    }
    if (showDesigns) {
        AlertDialog(
            onDismissRequest = { showDesigns = false },
            title = { Text("Your saved designs") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    designs.forEach { design ->
                        TextButton(onClick = { onSelectDesign(design); showDesigns = false }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (design == activeDesign) "✓  $design" else design, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Text("Long-press style switching is planned for a future update. Select a saved design here for now.", color = Color.Gray, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showDesigns = false }) { Text("Close") } }
        )
    }
}
