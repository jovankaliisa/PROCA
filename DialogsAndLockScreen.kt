package com.proca.mdm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LockedScreen(
    schoolName: String,
    onUnlockWithPin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF071326))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(56.dp))
            Text("Device Locked by $schoolName Admin", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Wait for remote unlock or enter Master Admin PIN.", color = Color(0xFF94A3B8), fontSize = 13.sp)
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it },
                placeholder = { Text("Master Admin PIN") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) Text(error!!, color = Color(0xFFFCA5A5), fontSize = 12.sp)
            Button(
                onClick = {
                    if (!onUnlockWithPin(pin.trim())) error = "Incorrect Master Admin PIN"
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Unlock with Admin PIN")
            }
        }
    }
}

@Composable
fun AdminExitDialog(
    adminExitEnabled: Boolean,
    isDeviceOwner: Boolean,
    recentTraces: List<String>,
    onDismiss: () -> Unit,
    onVerifyAndExit: (String) -> Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onResetEnrollment: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("PROCA Admin Diagnostics & Exit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isDeviceOwner)
                        "Device Owner: Active\nAdmin Exit Policy: ${if (adminExitEnabled) "Allowed" else "Disabled"}"
                    else
                        "Test Mode (Device Owner not set — phone will NOT lock you out).\nDefault PIN: 123456",
                    fontSize = 12.5.sp
                )
                if (recentTraces.isNotEmpty()) {
                    Text("Recent Chrome / App Traces:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(recentTraces.take(4).joinToString("\n"), fontSize = 11.sp, color = Color(0xFF475569))
                }
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("Enter Master Admin PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                if (err != null) Text(err!!, color = Color(0xFFDC2626), fontSize = 12.sp)
                TextButton(onClick = onOpenAccessibilitySettings) {
                    Text("Enable Chrome URL & Trace Guard")
                }
                TextButton(onClick = onResetEnrollment) {
                    Text("Re-Enter Enrollment Token", color = Color(0xFFDC2626))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = adminExitEnabled || !isDeviceOwner,
                onClick = {
                    if (!isDeviceOwner && pin.isBlank()) {
                        onVerifyAndExit("123456")
                    } else if (!onVerifyAndExit(pin.trim())) {
                        err = "Invalid Master Admin PIN"
                    }
                }
            ) {
                Text(if (isDeviceOwner) "Exit to Normal Phone" else "Exit Test Mode")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
