package com.proca.mdm.mdm

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.proca.mdm.MainActivity
import com.proca.mdm.data.MdmStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Monitors Chrome URL bar & foreground activity traces so:
 * 1. Blocked domains in policy.chromeUrlBlocklist are immediately blocked/redirected.
 * 2. Visited URLs and app usage traces are logged for the school admin in Supabase.
 */
class ProcaTraceService : AccessibilityService() {
    private var lastUrlLogged: String = ""
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val storage = MdmStorage(this)

        if (pkg == "com.android.chrome") {
            val root = rootInActiveWindow ?: return
            val urlNodes = root.findAccessibilityNodeInfosByViewId("com.android.chrome:id/url_bar")
            val urlText = urlNodes.firstOrNull()?.text?.toString()?.trim() ?: return

            if (urlText.isNotEmpty() && !urlText.contains(" ")) {
                val policy = storage.getPolicy()
                val lowerUrl = urlText.lowercase(Locale.ROOT)
                val isBlocked = policy.chromeUrlBlocklist.any { blocked ->
                    blocked.isNotBlank() && lowerUrl.contains(blocked.lowercase(Locale.ROOT))
                }

                if (isBlocked) {
                    storage.appendTrace("${timeFmt.format(Date())} [BLOCKED_URL] $urlText")
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    val returnIntent = Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra("blocked_url", urlText)
                    }
                    startActivity(returnIntent)
                } else if (urlText != lastUrlLogged && urlText.contains(".")) {
                    lastUrlLogged = urlText
                    storage.appendTrace("${timeFmt.format(Date())} [CHROME] $urlText")
                }
            }
        }
    }

    override fun onInterrupt() {}
}
