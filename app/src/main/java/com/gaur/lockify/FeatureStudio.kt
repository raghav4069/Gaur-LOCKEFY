package com.gaur.lockify

import android.content.ComponentName
import android.content.SharedPreferences
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.media.session.MediaSessionManager
import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val chargeStyles = listOf(
    "Neon Ring", "Liquid Battery", "Electric Pulse", "Digital Flow", "Energy Particles",
    "Holographic", "Energy Core", "Orbit", "Wave Flow", "Glass Charge"
)
private val chargeAccents = listOf(
    Color(0xFF55D8FF), Color(0xFF65F0C2), Color(0xFF9D7CFF), Color(0xFFFFC46B),
    Color(0xFF65A8FF), Color(0xFFDA9BFF), Color(0xFFFF6E9A), Color(0xFF7CE7EA),
    Color(0xFF9BD8FF), Color(0xFFC6D7F2)
)

@Composable
fun FeatureStudio(
    prefs: SharedPreferences,
    onBack: () -> Unit,
    onStartAod: () -> Unit,
    onStopAod: () -> Unit,
    onOverlayPermission: () -> Unit,
    onMusicPermission: () -> Unit
) {
    val context = LocalContext.current
    var aodEnabled by remember { mutableStateOf(prefs.getBoolean("aod_enabled", false)) }
    var selectedStyle by remember { mutableIntStateOf(prefs.getInt("charge_style", 0).coerceIn(0, 9)) }
    var musicController by remember { mutableStateOf<MediaController?>(null) }
    var trackTitle by remember { mutableStateOf("No active music session") }
    var artist by remember { mutableStateOf("Start music to show controls") }
    var playing by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val manager = context.getSystemService(MediaSessionManager::class.java)
                val sessions = manager.getActiveSessions(ComponentName(context, MusicNotificationListener::class.java))
                val controller = sessions.firstOrNull()
                musicController = controller
                val metadata = controller?.metadata
                trackTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "No active music session"
                artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Start music to show controls"
                playing = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
            } catch (_: SecurityException) {
                musicController = null
                trackTitle = "Music access not enabled"
                artist = "Enable notification access below"
                playing = false
            } catch (_: Exception) {
                musicController = null
                trackTitle = "No active music session"
                artist = "Start music to show controls"
                playing = false
            }
            refresh++
            delay(1200)
        }
    }

    val infinite = rememberInfiniteTransition(label = "fingerprint")
    val pulse by infinite.animateFloat(0.72f, 1.12f, infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF15263C), Color(0xFF080C15), Color(0xFF03050A))))
            .statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("GAUR LOCKIFY", color = Color(0xFF9BD8FF), fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("AOD Feature Studio", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
        }

        GlassPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Always-On Display", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("Screen-off clock · dim AMOLED overlay", color = Color(0xFF9BA8BB), fontSize = 11.sp)
                }
                Switch(checked = aodEnabled, onCheckedChange = { enabled ->
                    if (enabled) {
                        if (!Settings.canDrawOverlays(context)) onOverlayPermission()
                        else {
                            aodEnabled = true
                            prefs.edit().putBoolean("aod_enabled", true).apply()
                            onStartAod()
                        }
                    } else {
                        aodEnabled = false
                        prefs.edit().putBoolean("aod_enabled", false).apply()
                        onStopAod()
                    }
                })
            }
            Text("For fastest activation, keep the service enabled. Android may still delay screen-off events; the display must remain dimly powered while AOD is visible.", color = Color(0xFF8494AA), fontSize = 11.sp)
            OutlinedButton(onClick = onOverlayPermission, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text("Allow display over other apps")
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("CHARGING ANIMATION GALLERY", color = Color(0xFF9BD8FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
        Text("10 animated styles · tap one to apply", color = Color(0xFF8998AC), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().height(560.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            userScrollEnabled = false
        ) {
            itemsIndexed(chargeStyles) { index, name ->
                val accent = chargeAccents[index]
                val selected = selectedStyle == index
                val phase by rememberInfiniteTransition(label = "charge$index").animateFloat(
                    initialValue = 0.18f, targetValue = 0.98f,
                    animationSpec = infiniteRepeatable(tween(1500 + index * 80, easing = LinearEasing), RepeatMode.Reverse),
                    label = "phase$index"
                )
                Column(
                    Modifier.clip(RoundedCornerShape(19.dp))
                        .background(Brush.linearGradient(listOf(Color.White.copy(alpha = .13f), Color.White.copy(alpha = .035f))))
                        .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = .12f), RoundedCornerShape(19.dp))
                        .clickable {
                            selectedStyle = index
                            prefs.edit().putInt("charge_style", index).apply()
                        }.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Canvas(Modifier.size(78.dp)) {
                        val stroke = 5.dp.toPx()
                        val inset = stroke
                        drawCircle(Color.White.copy(alpha = .09f), style = Stroke(stroke))
                        when (index) {
                            0, 5, 6, 9 -> drawArc(accent, -90f, 300f * phase, false, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round), topLeft = androidx.compose.ui.geometry.Offset(inset, inset), size = androidx.compose.ui.geometry.Size(size.width-2*inset,size.height-2*inset))
                            1, 3, 8 -> drawRoundRect(accent.copy(alpha=.85f), topLeft=androidx.compose.ui.geometry.Offset(size.width*.32f,size.height*(.75f-.48f*phase)), size=androidx.compose.ui.geometry.Size(size.width*.36f,size.height*.48f*phase), cornerRadius=androidx.compose.ui.geometry.CornerRadius(12f,12f))
                            2, 4, 7 -> {
                                drawCircle(accent.copy(alpha=.9f), radius=4.dp.toPx()+phase*4.dp.toPx(), center=center, style=Stroke(2.dp.toPx()))
                                drawCircle(accent.copy(alpha=.75f), radius=20.dp.toPx(), center=androidx.compose.ui.geometry.Offset(size.width*.5f,size.height*.5f), style=Stroke(2.dp.toPx()))
                            }
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (selected) "SELECTED" else "LIVE PREVIEW", color = if (selected) accent else Color(0xFF8796AA), fontSize = 8.sp, letterSpacing = 1.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        GlassPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MusicNote, null, tint = Color(0xFF9BD8FF))
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("Live music controls", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("Visible only while a media session is active", color = Color(0xFF9BA8BB), fontSize = 10.sp)
                }
            }
            Text(trackTitle, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, color = Color(0xFF9BA8BB), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (musicController != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { musicController?.transportControls?.skipToPrevious() }) { Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White) }
                    IconButton(onClick = { if (playing) musicController?.transportControls?.pause() else musicController?.transportControls?.play() }) {
                        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play or pause", tint = Color(0xFF9BD8FF))
                    }
                    IconButton(onClick = { musicController?.transportControls?.skipToNext() }) { Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White) }
                }
            } else {
                Text("Music controls will appear here when playback is detected.", color = Color(0xFF8998AC), fontSize = 11.sp)
            }
            OutlinedButton(onClick = onMusicPermission, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text("Enable music notification access")
            }
        }

        Spacer(Modifier.height(14.dp))
        GlassPanel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Fingerprint, null, tint = Color(0xFF9BD8FF), modifier = Modifier.size(23.dp))
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("Rear fingerprint visual", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("Visual-only unlock flourish · rear sensor stays native", color = Color(0xFF9BA8BB), fontSize = 10.sp)
                }
            }
            Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                val radius = 29.dp.toPx() * pulse
                drawCircle(Color(0xFF65CFFF).copy(alpha = .22f), radius = radius + 13.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
                drawCircle(Color(0xFF9BD8FF).copy(alpha = .8f), radius = radius, center = center, style = Stroke(2.dp.toPx()))
                drawCircle(Color(0xFF9BD8FF).copy(alpha = .65f), radius = 10.dp.toPx(), center = center, style = Stroke(1.5.dp.toPx()))
            }
            Text("A short glow-and-ripple animation; it does not imitate an in-display sensor or unlock the phone.", color = Color(0xFF8998AC), fontSize = 11.sp)
        }
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun GlassPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = .12f), Color.White.copy(alpha = .035f))))
            .border(1.dp, Color.White.copy(alpha = .13f), RoundedCornerShape(23.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}
