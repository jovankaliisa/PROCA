package com.proca.mdm.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SchoolBranding(
    val schoolId: String = "",
    val schoolName: String = "Archbishop SS",
    val welcomeTitle: String = "Welcome to Archbishop SS",
    val tagline: String = "Managed by Proca",
    val primaryColorHex: String = "#0B2242",
    val accentColorHex: String = "#38BDF8"
)

data class MdmPolicy(
    val version: Int = 1,
    val mode: String = "allowlist",
    val allowedPackages: List<String> = listOf(
        "com.android.chrome",
        "com.microsoft.office.word",
        "com.microsoft.office.excel",
        "com.microsoft.office.powerpoint",
        "com.microsoft.office.onenote",
        "com.microsoft.office.outlook",
        "com.google.android.apps.docs",
        "us.zoom.videomeetings",
        "com.google.android.calculator",
        "com.microsoft.teams",
        "com.microsoft.skydrive"
    ),
    val blockedPackages: List<String> = listOf(
        "com.zhiliaoapp.musically",
        "com.instagram.android",
        "com.facebook.katana",
        "com.whatsapp",
        "com.snapchat.android"
    ),
    val chromeUrlBlocklist: List<String> = listOf("facebook.com", "tiktok.com", "instagram.com", "snapchat.com"),
    val chromeUrlAllowlist: List<String> = emptyList(),
    val chromeHomepage: String = "https://portal.archbishopss.edu",
    val adminExitEnabled: Boolean = true,
    val disallowFactoryReset: Boolean = true,
    val disallowSafeBoot: Boolean = true,
    val disallowDebugging: Boolean = true,
    val disallowUsbTransfer: Boolean = true,
    val offlineLeaseDays: Int = 7
)

data class StudentSession(
    val userId: String = "",
    val email: String = "",
    val displayName: String = "Student",
    val accessToken: String = "",
    val sessionId: String = "",
    val activeClass: String = "S.4 Physics",
    val teacherName: String = "Mr. Okello",
    val offlineMode: Boolean = false,
    val startedAtMs: Long = 0L
)

class MdmStorage(context: Context) {
    private val prefs = context.getSharedPreferences("proca_mdm_prefs", Context.MODE_PRIVATE)

    var isEnrolled: Boolean
        get() = prefs.getBoolean("enrolled", false)
        set(v) = prefs.edit().putBoolean("enrolled", v).apply()

    var deviceId: String
        get() = prefs.getString("device_id", "") ?: ""
        set(v) = prefs.edit().putString("device_id", v).apply()

    var deviceSecret: String
        get() = prefs.getString("device_secret", "") ?: ""
        set(v) = prefs.edit().putString("device_secret", v).apply()

    var deviceLabel: String
        get() = prefs.getString("device_label", "Lab 02 - Device") ?: "Lab 02 - Device"
        set(v) = prefs.edit().putString("device_label", v).apply()

    var labName: String
        get() = prefs.getString("lab_name", "Lab 02") ?: "Lab 02"
        set(v) = prefs.edit().putString("lab_name", v).apply()

    var isDeviceLocked: Boolean
        get() = prefs.getBoolean("device_locked", false)
        set(v) = prefs.edit().putBoolean("device_locked", v).apply()

    var adminExitActive: Boolean
        get() = prefs.getBoolean("admin_exit_active", false)
        set(v) = prefs.edit().putBoolean("admin_exit_active", v).apply()

    var masterPinLocal: String
        get() = prefs.getString("master_pin_fallback", "123456") ?: "123456"
        set(v) = prefs.edit().putString("master_pin_fallback", v).apply()

    var lastForegroundTrace: String
        get() = prefs.getString("last_fg_trace", "com.proca.mdm") ?: "com.proca.mdm"
        set(v) = prefs.edit().putString("last_fg_trace", v).apply()

    fun saveBranding(b: SchoolBranding) {
        prefs.edit()
            .putString("school_id", b.schoolId)
            .putString("school_name", b.schoolName)
            .putString("welcome_title", b.welcomeTitle)
            .putString("tagline", b.tagline)
            .putString("primary_hex", b.primaryColorHex)
            .putString("accent_hex", b.accentColorHex)
            .apply()
    }

    fun getBranding(): SchoolBranding = SchoolBranding(
        schoolId = prefs.getString("school_id", "") ?: "",
        schoolName = prefs.getString("school_name", "Archbishop SS") ?: "Archbishop SS",
        welcomeTitle = prefs.getString("welcome_title", "Welcome to Archbishop SS") ?: "Welcome to Archbishop SS",
        tagline = prefs.getString("tagline", "Managed by Proca") ?: "Managed by Proca",
        primaryColorHex = prefs.getString("primary_hex", "#0B2242") ?: "#0B2242",
        accentColorHex = prefs.getString("accent_hex", "#38BDF8") ?: "#38BDF8"
    )

    fun savePolicy(p: MdmPolicy) {
        val json = JSONObject().apply {
            put("version", p.version)
            put("mode", p.mode)
            put("allowed", JSONArray(p.allowedPackages))
            put("blocked", JSONArray(p.blockedPackages))
            put("chrome_block", JSONArray(p.chromeUrlBlocklist))
            put("chrome_allow", JSONArray(p.chromeUrlAllowlist))
            put("chrome_home", p.chromeHomepage)
            put("admin_exit", p.adminExitEnabled)
            put("lease_days", p.offlineLeaseDays)
        }
        prefs.edit().putString("active_policy_json", json.toString()).apply()
    }

    fun getPolicy(): MdmPolicy {
        val raw = prefs.getString("active_policy_json", null) ?: return MdmPolicy()
        return try {
            val j = JSONObject(raw)
            MdmPolicy(
                version = j.optInt("version", 1),
                mode = j.optString("mode", "allowlist"),
                allowedPackages = jsonToList(j.optJSONArray("allowed")).ifEmpty { MdmPolicy().allowedPackages },
                blockedPackages = jsonToList(j.optJSONArray("blocked")),
                chromeUrlBlocklist = jsonToList(j.optJSONArray("chrome_block")),
                chromeUrlAllowlist = jsonToList(j.optJSONArray("chrome_allow")),
                chromeHomepage = j.optString("chrome_home", ""),
                adminExitEnabled = j.optBoolean("admin_exit", true),
                offlineLeaseDays = j.optInt("lease_days", 7)
            )
        } catch (_: Exception) {
            MdmPolicy()
        }
    }

    fun saveSession(s: StudentSession?) {
        if (s == null) {
            prefs.edit().remove("student_session_json").apply()
            return
        }
        val j = JSONObject().apply {
            put("user_id", s.userId)
            put("email", s.email)
            put("display_name", s.displayName)
            put("access_token", s.accessToken)
            put("session_id", s.sessionId)
            put("active_class", s.activeClass)
            put("teacher_name", s.teacherName)
            put("offline_mode", s.offlineMode)
            put("started_at", s.startedAtMs)
        }
        prefs.edit().putString("student_session_json", j.toString()).apply()
    }

    fun getSession(): StudentSession? {
        val raw = prefs.getString("student_session_json", null) ?: return null
        return try {
            val j = JSONObject(raw)
            StudentSession(
                userId = j.optString("user_id"),
                email = j.optString("email"),
                displayName = j.optString("display_name", "Student"),
                accessToken = j.optString("access_token"),
                sessionId = j.optString("session_id"),
                activeClass = j.optString("active_class", "Active Class"),
                teacherName = j.optString("teacher_name", "Teacher"),
                offlineMode = j.optBoolean("offline_mode", false),
                startedAtMs = j.optLong("started_at", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun appendTrace(entry: String) {
        val existing = getTraces().toMutableList()
        existing.add(0, entry)
        val trimmed = existing.take(40)
        prefs.edit().putString("trace_queue", JSONArray(trimmed).toString()).apply()
        lastForegroundTrace = entry
    }

    fun getTraces(): List<String> {
        val raw = prefs.getString("trace_queue", null) ?: return emptyList()
        return try {
            jsonToList(JSONArray(raw))
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearTraces() {
        prefs.edit().remove("trace_queue").apply()
    }

    private fun jsonToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i).trim()
            if (v.isNotEmpty()) list.add(v)
        }
        return list
    }
}
