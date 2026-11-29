package com.proca.mdm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EnrollmentScreen(
    isDeviceOwner: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onEnroll: (token: String, deviceLabel: String) -> Unit
) {
    var token by remember { mutableStateOf("") }
    var deviceLabel by remember { mutableStateOf("Lab 02 - Student Phone") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF051226), Color(0xFF0A2248), Color(0xFF071A36))
                )
            )
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 420.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            SchoolShieldCrest(schoolName = "PROCA MDM", size = 104.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Device Enrollment",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Enter the enrollment token from your PROCA Admin Dashboard",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(22.dp))

            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                placeholder = { Text("proca_enr_...") },
                leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = Color(0xFF475569)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color(0xFF0F172A),
                    unfocusedTextColor = Color(0xFF0F172A)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = deviceLabel,
                onValueChange = { deviceLabel = it },
                placeholder = { Text("Device Label (e.g. Lab 02 - 01)") },
                leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color(0xFF475569)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color(0xFF0F172A),
                    unfocusedTextColor = Color(0xFF0F172A)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            Button(
                onClick = { if (token.isNotBlank()) onEnroll(token.trim(), deviceLabel.trim()) },
                enabled = !isLoading && token.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D63ED)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (isLoading) "Enrolling Device..." else "Enroll Device",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (isDeviceOwner) "Device Owner: Active (Full Chrome & App Lock)" else "Device Owner: Not Set Yet (UI & Trace Ready)",
                        color = if (isDeviceOwner) Color(0xFF86EFAC) else Color(0xFFFDE68A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!isDeviceOwner) {
                        Text(
                            text = "Run via ADB before factory sign-in:\nadb shell dpm set-device-owner com.proca.mdm/.admin.ProcaDeviceAdminReceiver",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
