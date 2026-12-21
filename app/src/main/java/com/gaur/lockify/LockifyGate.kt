package com.gaur.lockify

import android.content.SharedPreferences
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Composable
fun LockifyGate(prefs: SharedPreferences, content: @Composable () -> Unit) {
    var pinHash by remember { mutableStateOf(prefs.getString("app_pin_hash", null)) }
    var pinSalt by remember { mutableStateOf(prefs.getString("app_pin_salt", null)) }
    var entry by remember { mutableStateOf("") }
    var firstEntry by remember { mutableStateOf<String?>(null) }
    var unlocked by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf(if (pinHash == null) "Create a 4-digit app PIN" else "Enter your LOCKIFY PIN") }
    val creating = pinHash == null

    if (unlocked) {
        content()
        return
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF142238), Color(0xFF080B12), Color(0xFF030407)))
        ).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.align(Alignment.TopEnd).offset(x = 45.dp, y = 70.dp).size(190.dp).blur(65.dp).background(Color(0xFF4D9CEB).copy(alpha = .25f), CircleShape))
        Box(Modifier.align(Alignment.BottomStart).offset(x = (-50).dp, y = (-50).dp).size(210.dp).blur(75.dp).background(Color(0xFF8D65D6).copy(alpha = .19f), CircleShape))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.size(74.dp).clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = .08f))
                .border(1.dp, Color.White.copy(alpha = .16f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center) {
                Text("L", color = Color(0xFFB9E5FF), fontSize = 38.sp, fontWeight = FontWeight.Light)
            }
            Spacer(Modifier.height(22.dp))
            Text("GAUR LOCKIFY", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(8.dp))
            Text(message, color = Color(0xFF9BA8BB), fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(if (creating && firstEntry != null) 4 else 4) { i ->
                    Box(Modifier.size(12.dp).clip(CircleShape)
                        .background(if (i < entry.length) Color(0xFFB9E5FF) else Color.White.copy(alpha = .18f)))
                }
            }
            Spacer(Modifier.height(30.dp))
            val keys = listOf("1","2","3","4","5","6","7","8","9","", "0", "⌫")
            keys.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    row.forEach { key ->
                        Box(Modifier.padding(6.dp).size(76.dp).shadow(8.dp, CircleShape).clip(CircleShape)
                            .background(Brush.linearGradient(if (key.isEmpty()) listOf(Color.Transparent, Color.Transparent) else listOf(Color.White.copy(alpha = .14f), Color.White.copy(alpha = .045f))))
                            .border(1.dp, if (key.isEmpty()) Color.Transparent else Color.White.copy(alpha = .13f), CircleShape)
                            .clickable(enabled = key.isNotEmpty()) {
                                when (key) {
                                    "⌫" -> entry = entry.dropLast(1)
                                    else -> if (entry.length < 4) entry += key
                                }
                                if (entry.length == 4) {
                                    if (creating) {
                                        if (firstEntry == null) {
                                            firstEntry = entry
                                            entry = ""
                                            message = "Confirm your new app PIN"
                                        } else if (entry == firstEntry) {
                                            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                                            val hash = derivePinHash(entry, salt)
                                            val saltText = Base64.encodeToString(salt, Base64.NO_WRAP)
                                            val hashText = Base64.encodeToString(hash, Base64.NO_WRAP)
                                            prefs.edit().putString("app_pin_salt", saltText).putString("app_pin_hash", hashText).apply()
                                            pinSalt = saltText
                                            pinHash = hashText
                                            unlocked = true
                                        } else {
                                            firstEntry = null
                                            entry = ""
                                            message = "PINs did not match. Create a new PIN."
                                        }
                                    } else {
                                        val salt = Base64.decode(pinSalt, Base64.NO_WRAP)
                                        val candidate = Base64.encodeToString(derivePinHash(entry, salt), Base64.NO_WRAP)
                                        val expected = pinHash
                                        if (expected != null && MessageDigest.isEqual(candidate.toByteArray(), expected.toByteArray())) {
                                            unlocked = true
                                        } else {
                                            entry = ""
                                            message = "Incorrect PIN. Try again."
                                        }
                                    }
                                }
                            }, contentAlignment = Alignment.Center) {
                            if (key.isNotEmpty()) Text(key, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Light)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("App protection only · Android device security remains separate",
                color = Color(0xFF68778D), fontSize = 10.sp, textAlign = TextAlign.Center)
        }
    }
}

private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
}
