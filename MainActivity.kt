package com.proca.mdm

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.proca.mdm.data.MdmStorage
import com.proca.mdm.data.StudentSession
import com.proca.mdm.mdm.ChromePolicyManager
import com.proca.mdm.network.SupabaseMdmClient
import com.proca.mdm.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var storage: MdmStorage
    private lateinit var chromeManager: ChromePolicyManager
    private val api = SupabaseMdmClient()

    private var blockedUrlNotice = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storage = MdmStorage(this)
        chromeManager = ChromePolicyManager(this)
        handleIncomingIntent(intent)

        setContent {
            var isEnrolled by remember { mutableStateOf(storage.isEnrolled) }
            var branding by remember { mutableStateOf(storage.getBranding()) }
            var policy by remember { mutableStateOf(storage.getPolicy()) }
            var session by remember { mutableStateOf(storage.getSession()) }
            var isLocked by remember { mutableStateOf(storage.isDeviceLocked) }
            var isLoading by remember { mutableStateOf(false) }
            var errorMsg by remember { mutableStateOf<String?>(null) }
            var showAdminExit by remember { mutableStateOf(false) }
            var adminExitActive by remember { mutableStateOf(storage.adminExitActive) }
            var isOnline by remember { mutableStateOf(hasNetwork()) }

            // Only trap Back button on managed Device Owner school devices; never on a personal test phone
            BackHandler(enabled = chromeManager.isDeviceOwner() && !adminExitActive) {}

            // Periodic heartbeat, policy sync, trace upload, and remote command polling
            LaunchedEffect(isEnrolled, session) {
                if (!isEnrolled) return@LaunchedEffect
                chromeManager.applyPolicy(policy)

                while (true) {
                    isOnline = hasNetwork()
                    if (isOnline) {
                        val (newBrand, newPol) = api.fetchBrandingAndPolicy(
                            branding.schoolId,
                            session?.accessToken ?: ""
                        )
                        if (newBrand != null) {
                            branding = newBrand
                            storage.saveBranding(newBrand)
                        }
                        if (newPol != null) {
                            policy = newPol
                            storage.savePolicy(newPol)
                            chromeManager.applyPolicy(newPol)
                        }

                        val traces = storage.getTraces()
                        val cmds = api.sendHeartbeatAndTraces(
                            deviceId = storage.deviceId,
                            deviceSecret = storage.deviceSecret,
                            schoolId = branding.schoolId,
                            session = session,
                            foregroundTrace = storage.lastForegroundTrace,
                            traces = traces,
                            policyVersion = policy.version
                        )
                        if (traces.isNotEmpty() && session != null) {
                            storage.clearTraces()
                        }

                        cmds.forEach { cmd ->
                            when (cmd) {
                                "LOCK_DEVICE" -> {
                                    isLocked = true
                                    storage.isDeviceLocked = true
                                    chromeManager.lockDeviceNow()
                                }
                                "UNLOCK_DEVICE" -> {
                                    isLocked = false
                                    storage.isDeviceLocked = false
                                }
                                "FORCE_LOGOUT" -> {
                                    chromeManager.wipeSessionAndChromeData()
                                    storage.saveSession(null)
                                    session = null
                                }
                                "SYNC_POLICY", "SYNC_APPS" -> {
                                    chromeManager.applyPolicy(policy)
                                }
                            }
                        }
                    }
                    delay(15_000L)
                }
            }

            when {
                !isEnrolled -> {
                    EnrollmentScreen(
                        isDeviceOwner = chromeManager.isDeviceOwner(),
                        isLoading = isLoading,
                        errorMessage = errorMsg,
                        onEnroll = { token, label ->
                            isLoading = true
                            errorMsg = null
                            lifecycleScope.launch {
                                val androidId = Settings.Secure.getString(
                                    contentResolver,
                                    Settings.Secure.ANDROID_ID
                                ) ?: "android-unknown"
                                val res = api.enrollDevice(token, label, androidId)
                                if (res.success) {
                                    storage.isEnrolled = true
                                    storage.deviceId = res.deviceId
                                    storage.deviceSecret = res.deviceSecret
                                    storage.deviceLabel = label
                                    storage.labName = res.labName

                                    val (b, p) = api.fetchBrandingAndPolicy(res.schoolId, "")
                                    if (b != null) {
                                        branding = b
                                        storage.saveBranding(b)
                                    } else {
                                        branding = branding.copy(schoolId = res.schoolId)
                                        storage.saveBranding(branding)
                                    }
                                    if (p != null) {
                                        policy = p
                                        storage.savePolicy(p)
                                        chromeManager.applyPolicy(p)
                                    }
                                    isEnrolled = true
                                } else {
                                    errorMsg = res.error
                                }
                                isLoading = false
                            }
                        }
                    )
                }

                isLocked -> {
                    LockedScreen(
                        schoolName = branding.schoolName,
                        onUnlockWithPin = { pin ->
                            if (pin == storage.masterPinLocal) {
                                isLocked = false
                                storage.isDeviceLocked = false
                                true
                            } else false
                        }
                    )
                }

                session == null -> {
                    LoginScreen(
                        branding = branding,
                        labName = storage.labName,
                        policyVersion = policy.version,
                        isLoading = isLoading,
                        errorMessage = errorMsg,
                        onLogin = { email, pass ->
                            isLoading = true
                            errorMsg = null
                            lifecycleScope.launch {
                                val res = api.signInStudent(email, pass, branding.schoolId)
                                res.onSuccess { stSession ->
                                    storage.adminExitActive = false
                                    storage.saveSession(stSession)
                                    session = stSession
                                    chromeManager.applyPolicy(policy)
                                    storage.appendTrace("${nowStamp()} [LOGIN] ${stSession.email}")
                                }.onFailure { err ->
                                    errorMsg = err.message ?: "Sign-in failed"
                                }
                                isLoading = false
                            }
                        },
                        onOfflinePinLogin = { studentId, pin ->
                            if (studentId.isNotBlank() && pin.length >= 4) {
                                val offlineSession = StudentSession(
                                    userId = "offline-$studentId",
                                    email = studentId,
                                    displayName = studentId.substringBefore("@"),
                                    offlineMode = true,
                                    startedAtMs = System.currentTimeMillis()
                                )
                                storage.saveSession(offlineSession)
                                session = offlineSession
                                chromeManager.applyPolicy(policy)
                                storage.appendTrace("${nowStamp()} [OFFLINE_LOGIN] $studentId")
                            } else {
                                errorMsg = "Enter student ID and valid PIN."
                            }
                        },
                        onAdminFiveTap = { showAdminExit = true }
                    )
                }

                else -> {
                    LauncherHomeScreen(
                        branding = branding,
                        session = session!!,
                        policy = policy,
                        isOnline = isOnline,
                        blockedNotice = blockedUrlNotice.value,
                        onLaunchApp = { app ->
                            blockedUrlNotice.value = null
                            launchApprovedApp(app)
                        },
                        onChromeSearch = { query ->
                            blockedUrlNotice.value = null
                            launchChromeSearch(query)
                        },
                        onSignOutAndWipe = {
                            storage.appendTrace("${nowStamp()} [LOGOUT_WIPE] ${session?.email}")
                            chromeManager.wipeSessionAndChromeData()
                            chromeManager.applyPolicy(policy)
                            storage.saveSession(null)
                            session = null
                        },
                        onAdminFiveTap = { showAdminExit = true }
                    )
                }
            }

            if (showAdminExit) {
                AdminExitDialog(
                    adminExitEnabled = policy.adminExitEnabled,
                    isDeviceOwner = chromeManager.isDeviceOwner(),
                    recentTraces = storage.getTraces(),
                    onDismiss = { showAdminExit = false },
                    onVerifyAndExit = { pin ->
                        if (pin == storage.masterPinLocal || (!chromeManager.isDeviceOwner() && pin == "123456")) {
                            storage.adminExitActive = true
                            adminExitActive = true
                            chromeManager.releaseForAdminMaintenance()
                            showAdminExit = false
                            moveTaskToBack(true)
                            true
                        } else {
                            false
                        }
                    },
                    onOpenAccessibilitySettings = {
                        showAdminExit = false
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onResetEnrollment = {
                        showAdminExit = false
                        storage.isEnrolled = false
                        storage.saveSession(null)
                        isEnrolled = false
                        session = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val blocked = intent?.getStringExtra("blocked_url")
        if (!blocked.isNullOrBlank()) {
            blockedUrlNotice.value = "Blocked by school Chrome policy: $blocked"
        }
    }

    private fun launchApprovedApp(app: LauncherAppItem) {
        storage.appendTrace("${nowStamp()} [APP_OPEN] ${app.packageName}")
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
        } else if (app.packageName == "com.android.chrome") {
            launchChromeSearch(storage.getPolicy().chromeHomepage.ifBlank { "https://www.google.com" })
        } else {
            Toast.makeText(this, "${app.label} is not installed on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchChromeSearch(query: String) {
        val policy = storage.getPolicy()
        val targetUrl = if (query.startsWith("http://") || query.startsWith("https://") || (!query.contains(" ") && query.contains("."))) {
            if (query.startsWith("http")) query else "https://$query"
        } else {
            "https://www.google.com/search?q=" + URLEncoder.encode(query, "UTF-8")
        }

        val lower = targetUrl.lowercase(Locale.ROOT)
        if (policy.chromeUrlBlocklist.any { it.isNotBlank() && lower.contains(it.lowercase(Locale.ROOT)) }) {
            blockedUrlNotice.value = "Blocked by school Chrome policy: $targetUrl"
            storage.appendTrace("${nowStamp()} [BLOCKED_SEARCH] $targetUrl")
            return
        }

        storage.appendTrace("${nowStamp()} [CHROME_OPEN] $targetUrl")
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            setPackage("com.android.chrome")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(viewIntent)
        } catch (_: Exception) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun hasNetwork(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun nowStamp(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
}
