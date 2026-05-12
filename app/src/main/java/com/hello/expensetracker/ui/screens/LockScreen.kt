package com.hello.expensetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hello.expensetracker.ui.components.themedGlassEffect
import com.hello.expensetracker.ui.theme.*

@Composable
fun LockScreen(
    onPinVerified: () -> Unit,
    onBiometricRequest: () -> Unit,
    correctPin: String
) {
    var enteredPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    val isDark = MaterialTheme.colorScheme.background == DarkBackground
    val bgGradient = if (isDark) {
        Brush.linearGradient(listOf(GlassBackgroundDark1, GlassBackgroundDark2, GlassBackgroundDark3, GlassBackgroundDark4), start = Offset(0f, 0f), end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY))
    } else {
        Brush.linearGradient(listOf(GlassBackgroundLight1, GlassBackgroundLight2, GlassBackgroundLight3, GlassBackgroundLight4), start = Offset(0f, 0f), end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Expense Tracker", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Enter PIN to unlock", fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
        Spacer(Modifier.height(32.dp))

        // PIN dots in glass container
        Box(modifier = Modifier.themedGlassEffect(RoundedCornerShape(20.dp))) {
            Row(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                repeat(4) { index ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (index < enteredPin.length) {
                                    if (error) Color.Red else MaterialTheme.colorScheme.primary
                                } else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                    )
                }
            }
        }

        if (error) {
            Spacer(Modifier.height(8.dp))
            Text("Incorrect PIN", color = Color.Red, fontSize = 13.sp)
        }

        Spacer(Modifier.height(40.dp))

        // Number pad with glass buttons
        val numbers = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )

        numbers.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(Modifier.size(72.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            Color.White.copy(alpha = if (isDark) 0.12f else 0.50f),
                                            Color.White.copy(alpha = if (isDark) 0.05f else 0.20f)
                                        )
                                    )
                                )
                                .border(0.5.dp, Color.White.copy(alpha = if (isDark) 0.15f else 0.40f), CircleShape)
                                .clickable {
                                    error = false
                                    if (key == "DEL") {
                                        if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                    } else if (enteredPin.length < 4) {
                                        enteredPin += key
                                        if (enteredPin.length == 4) {
                                            if (enteredPin == correctPin) {
                                                onPinVerified()
                                            } else {
                                                error = true
                                                enteredPin = ""
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                key,
                                fontSize = if (key == "DEL") 14.sp else 22.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(16.dp))

        // Fingerprint button with glass effect
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                .border(0.5.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                .clickable { onBiometricRequest() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Fingerprint, "Use Fingerprint", modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(4.dp))
        Text("Use Fingerprint", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
    }
}
