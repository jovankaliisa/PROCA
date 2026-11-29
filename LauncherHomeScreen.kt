package com.proca.mdm.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proca.mdm.data.MdmPolicy
import com.proca.mdm.data.SchoolBranding
import com.proca.mdm.data.StudentSession
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LauncherAppItem(
    val packageName: String,
    val label: String,
    val shortBadge: String,
    val tileColor: Color,
    val icon: ImageVector
)

private val ALL_CATALOG_APPS = listOf(
    LauncherAppItem("com.android.chrome", "Google Chrome", "Chrome", Color(0xFF16A34A), Icons.Default.Language),
    LauncherAppItem("com.microsoft.office.word", "Microsoft Word", "W", Color(0xFF1D4ED8), Icons.Default.Description),
    LauncherAppItem("com.microsoft.office.excel", "Microsoft Excel", "X", Color(0xFF15803D), Icons.Default.TableChart),
    LauncherAppItem("com.microsoft.office.powerpoint", "Microsoft PowerPoint", "P", Color(0xFFEA580C), Icons.Default.Slideshow),
    LauncherAppItem("com.microsoft.office.onenote", "Microsoft OneNote", "N", Color(0xFF7E22CE), Icons.Default.NoteAlt),
    LauncherAppItem("com.microsoft.office.outlook", "Outlook", "O", Color(0xFF0284C7), Icons.Default.Email),
    LauncherAppItem("com.google.android.apps.docs", "Google Drive", "Drive", Color(0xFF0EA5E9), Icons.Default.AddToDrive),
    LauncherAppItem("us.zoom.videomeetings", "Zoom", "Zoom", Color(0xFF2563EB), Icons.Default.Videocam),
    LauncherAppItem("com.google.android.calculator", "Calculator", "Calc", Color(0xFF334155), Icons.Default.Calculate),
    LauncherAppItem("com.microsoft.teams", "Teams", "T", Color(0xFF4F46E5), Icons.Default.Groups),
    LauncherAppItem("com.microsoft.skydrive", "OneDrive", "Cloud", Color(0xFF0369A1), Icons.Default.CloudQueue),
    LauncherAppItem("org.khanacademy.android", "Khan Academy", "Khan", Color(0xFF0F766E), Icons.Default.School)
)

@Composable
fun LauncherHomeScreen(
    branding: SchoolBranding,
    session: StudentSession,
    policy: MdmPolicy,
    isOnline: Boolean,
    blockedNotice: String?,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onChromeSearch: (String) -> Unit,
    onSignOutAndWipe: () -> Unit,
    onAdminFiveTap: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var currentTime by remember { mutableStateOf("") }
    var currentDate by remember { mutableStateOf("") }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        val tFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        while (true) {
            val now = Date()
            currentTime = tFmt.format(now)
            currentDate = dFmt.format(now)
            delay(15_000L)
        }
    }

    val permittedApps = remember(policy, searchQuery) {
        ALL_CATALOG_APPS.filter { app ->
            val allowedByPolicy = if (policy.mode == "allowlist") {
                policy.allowedPackages.isEmpty() || policy.allowedPackages.contains(app.packageName)
            } else {
                !policy.blockedPackages.contains(app.packageName)
            }
            val matchesSearch = searchQuery.isBlank() || app.label.contains(searchQuery, ignoreCase = true)
            allowedByPolicy && matchesSearch
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0E344B),
                        Color(0xFF215B73),
                        Color(0xFF14425B),
                        Color(0xFF0B253A)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP CONNECTED PILL + SCHOOL CREST + WELCOME HEADER
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Top-center Connected pill
                    Surface(
                        color = if (isOnline) Color(0xFF16A34A) else Color(0xFFD97706),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.align(Alignment.TopCenter)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isOnline) "Connected" else "Offline Lease",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.clickable {
                                val now = System.currentTimeMillis()
                                tapCount = if (now - lastTapMs < 1500) tapCount + 1 else 1
                                lastTapMs = now
                                if (tapCount >= 5) {
                                    tapCount = 0
                                    onAdminFiveTap()
                                }
                            }
                        ) {
                            SchoolShieldCrest(
                                schoolName = branding.schoolName,
                                size = 46.dp,
                                showBadgePill = false
                            )
                        }
                        Column {
                            Text(
                                text = "Welcome back, ${session.displayName}!",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${branding.schoolName} • ${branding.tagline}",
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onSignOutAndWipe,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sign Out",
                            tint = Color.White
                        )
                    }
                }

                // 2. WIDGETS ROW (OneDrive Sync Ring + Clock & School Crest Widget)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // OneDrive Sync 100% Ring Widget
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(132.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF081A28).copy(alpha = 0.58f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                            .clickable {
                                onLaunchApp(ALL_CATALOG_APPS.first { it.packageName == "com.microsoft.skydrive" })
                            }
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(102.dp)) {
                            drawArc(
                                color = Color(0xFF334155),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = Color(0xFF2563EB),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Cloud, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Text("OneDrive", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Synced • 100%", color = Color(0xFFCBD5E1), fontSize = 10.sp)
                        }
                    }

                    // Clock & School Widget
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(132.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF081A28).copy(alpha = 0.58f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = currentTime.ifBlank { "10:09" },
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 28.sp
                            )
                            Text(
                                text = currentDate.ifBlank { "Mon, Oct 23" },
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = branding.schoolName,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Have a productive class!",
                                color = Color(0xFF93C5FD),
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // 3. SEARCH PILL BAR
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.85f))
                        .padding(horizontal = 14.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF475569), modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search approved apps, files, or web...",
                                color = Color(0xFF64748B),
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color(0xFF0F172A), fontSize = 13.5.sp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                if (searchQuery.isNotBlank()) onChromeSearch(searchQuery.trim())
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onChromeSearch(searchQuery.trim()) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = "Search in Chrome", tint = Color(0xFF1D4ED8))
                        }
                    }
                }

                // 4. ACTIVE CLASS STATUS BANNER
                Surface(
                    color = Color(0xFF081928).copy(alpha = 0.68f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1E293B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("P", color = Color(0xFF38BDF8), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Active Class: ${session.activeClass} • Teacher: ${session.teacherName}",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("online", color = Color(0xFF86EFAC), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (!blockedNotice.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFF991B1B).copy(alpha = 0.9f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = blockedNotice,
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // 5. 3x3 FROSTED GLASSMORPHIC APP GRID
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
            ) {
                items(permittedApps) { app ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.24f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .clickable { onLaunchApp(app) }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(app.tileColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = app.icon,
                                    contentDescription = app.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 13.sp,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 6. BOTTOM FROSTED DOCK + SIGN OUT & WIPE
            Surface(
                color = Color.White.copy(alpha = 0.26f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val dockPackages = listOf(
                        "com.android.chrome",
                        "com.microsoft.office.word",
                        "com.microsoft.teams",
                        "com.microsoft.skydrive"
                    )
                    dockPackages.forEach { pkg ->
                        val item = ALL_CATALOG_APPS.firstOrNull { it.packageName == pkg }
                        if (item != null) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(item.tileColor)
                                    .clickable { onLaunchApp(item) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(item.icon, contentDescription = item.label, tint = Color.White, modifier = Modifier.size(23.dp))
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(Color.White.copy(alpha = 0.4f))
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF991B1B).copy(alpha = 0.85f))
                            .clickable { onSignOutAndWipe() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sign Out & Wipe",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Sign Out\n& Wipe",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 11.sp
                        )
                    }
                }
            }
        }
    }
}
