package com.proca.mdm.network

import android.os.Build
import com.proca.mdm.BuildConfig
import com.proca.mdm.data.MdmPolicy
import com.proca.mdm.data.SchoolBranding
import com.proca.mdm.data.StudentSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SupabaseMdmClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val baseUrl = BuildConfig.SUPABASE_URL
    private val anonKey = BuildConfig.SUPABASE_ANON_KEY

    data class EnrollResult(
        val success: Boolean,
        val deviceId: String = "",
        val deviceSecret: String = "",
        val schoolId: String = "",
        val labName: String = "Lab 02",
        val error: String = ""
    )

    suspend fun enrollDevice(token: String, label: String, androidId: String): EnrollResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("enrollment_token", token.trim())
                put("label", label.ifBlank { "${Build.MANUFACTURER} ${Build.MODEL}" })
                put("model", "${Build.MANUFACTURER} ${Build.MODEL}")
                put("os_version", "Android ${Build.VERSION.RELEASE}")
                put("hardware_id", androidId)
            }
            val req = Request.Builder()
                .url("$baseUrl/functions/v1/enroll-device")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                val body = res.body?.string() ?: "{}"
                val j = JSONObject(body)
                if (!res.isSuccessful) {
                    return@withContext EnrollResult(
                        success = false,
                        error = j.optString("error", j.optString("message", "HTTP ${res.code}"))
                    )
                }
                val dev = j.optJSONObject("device") ?: j
                EnrollResult(
                    success = true,
                    deviceId = dev.optString("id", j.optString("device_id", "")),
                    deviceSecret = j.optString("device_secret", dev.optString("secret", "")),
                    schoolId = dev.optString("school_id", j.optString("school_id", "")),
                    labName = j.optString("lab_name", "Lab 02")
                )
            }
        } catch (e: Exception) {
            EnrollResult(success = false, error = e.message ?: "Network error")
        }
    }

    suspend fun signInStudent(
        email: String,
        password: String,
        expectedSchoolId: String
    ): Result<StudentSession> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                val body = res.body?.string() ?: "{}"
                val j = JSONObject(body)
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        Exception(j.optString("error_description", j.optString("msg", "Invalid email or password")))
                    )
                }
                val accessToken = j.getString("access_token")
                val userObj = j.getJSONObject("user")
                val userId = userObj.getString("id")
                val fullName = userObj.optJSONObject("user_metadata")?.optString("full_name")
                    ?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")

                // Verify school membership if schoolId is known
                if (expectedSchoolId.isNotBlank()) {
                    val memReq = Request.Builder()
                        .url("$baseUrl/rest/v1/memberships?user_id=eq.$userId&school_id=eq.$expectedSchoolId&is_active=eq.true&select=id,role")
                        .addHeader("apikey", anonKey)
                        .addHeader("Authorization", "Bearer $accessToken")
                        .get()
                        .build()
                    client.newCall(memReq).execute().use { mRes ->
                        val arr = JSONArray(mRes.body?.string() ?: "[]")
                        if (arr.length() == 0) {
                            return@withContext Result.failure(Exception("Account is not assigned to this school."))
                        }
                    }
                }

                Result.success(
                    StudentSession(
                        userId = userId,
                        email = email.trim(),
                        displayName = fullName,
                        accessToken = accessToken,
                        startedAtMs = System.currentTimeMillis()
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchBrandingAndPolicy(
        schoolId: String,
        bearerToken: String
    ): Pair<SchoolBranding?, MdmPolicy?> = withContext(Dispatchers.IO) {
        if (schoolId.isBlank()) return@withContext Pair(null, null)
        val authHeader = bearerToken.ifBlank { anonKey }
        var branding: SchoolBranding? = null
        var policy: MdmPolicy? = null

        try {
            val bReq = Request.Builder()
                .url("$baseUrl/rest/v1/school_branding?school_id=eq.$schoolId&select=*,schools(name)")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $authHeader")
                .get()
                .build()
            client.newCall(bReq).execute().use { res ->
                if (res.isSuccessful) {
                    val arr = JSONArray(res.body?.string() ?: "[]")
                    if (arr.length() > 0) {
                        val b = arr.getJSONObject(0)
                        val sName = b.optJSONObject("schools")?.optString("name") ?: "School"
                        branding = SchoolBranding(
                            schoolId = schoolId,
                            schoolName = sName,
                            welcomeTitle = b.optString("welcome_title", "Welcome to $sName"),
                            tagline = b.optString("tagline", "Managed by Proca"),
                            primaryColorHex = b.optString("primary_color", "#0B2242"),
                            accentColorHex = b.optString("accent_color", "#38BDF8")
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        try {
            val pReq = Request.Builder()
                .url("$baseUrl/rest/v1/app_policies?school_id=eq.$schoolId&is_active=eq.true&select=version,mode,signed_payload&order=version.desc&limit=1")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $authHeader")
                .get()
                .build()
            client.newCall(pReq).execute().use { res ->
                if (res.isSuccessful) {
                    val arr = JSONArray(res.body?.string() ?: "[]")
                    if (arr.length() > 0) {
                        val row = arr.getJSONObject(0)
                        val sp = row.optJSONObject("signed_payload") ?: JSONObject()
                        val chrome = sp.optJSONObject("chrome") ?: JSONObject()
                        val rest = sp.optJSONObject("restrictions") ?: JSONObject()
                        val off = sp.optJSONObject("offline") ?: JSONObject()
                        policy = MdmPolicy(
                            version = row.optInt("version", 1),
                            mode = row.optString("mode", "allowlist"),
                            allowedPackages = arrToList(sp.optJSONArray("allowed_packages")),
                            blockedPackages = arrToList(sp.optJSONArray("blocked_packages")),
                            chromeUrlBlocklist = arrToList(chrome.optJSONArray("url_blocklist")),
                            chromeUrlAllowlist = arrToList(chrome.optJSONArray("url_allowlist")),
                            chromeHomepage = chrome.optString("homepage_location", ""),
                            adminExitEnabled = rest.optBoolean("admin_exit_enabled", true),
                            disallowFactoryReset = rest.optBoolean("disallow_factory_reset", true),
                            disallowSafeBoot = rest.optBoolean("disallow_safe_boot", true),
                            disallowDebugging = rest.optBoolean("disallow_debugging_features", true),
                            disallowUsbTransfer = rest.optBoolean("disallow_usb_file_transfer", true),
                            offlineLeaseDays = off.optInt("lease_days", 7)
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        Pair(branding, policy)
    }

    suspend fun sendHeartbeatAndTraces(
        deviceId: String,
        deviceSecret: String,
        schoolId: String,
        session: StudentSession?,
        foregroundTrace: String,
        traces: List<String>,
        policyVersion: Int
    ): List<String> = withContext(Dispatchers.IO) {
        val commandsToRun = mutableListOf<String>()
        if (deviceId.isBlank()) return@withContext commandsToRun
        val authHeader = session?.accessToken?.takeIf { it.isNotBlank() } ?: anonKey

        try {
            // 1. Report heartbeat to device-heartbeat Edge Function (if deployed)
            val hbPayload = JSONObject().apply {
                put("device_id", deviceId)
                put("device_secret", deviceSecret)
                put("school_id", schoolId)
                put("foreground_package", foregroundTrace)
                put("policy_version", policyVersion)
                put("traces", JSONArray(traces))
                if (session != null) put("user_id", session.userId)
            }
            val hbReq = Request.Builder()
                .url("$baseUrl/functions/v1/device-heartbeat")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $authHeader")
                .addHeader("Content-Type", "application/json")
                .post(hbPayload.toString().toRequestBody(jsonType))
                .build()
            client.newCall(hbReq).execute().use { res ->
                if (res.isSuccessful) {
                    val j = JSONObject(res.body?.string() ?: "{}")
                    val cmds = j.optJSONArray("commands")
                    if (cmds != null) {
                        for (i in 0 until cmds.length()) {
                            commandsToRun.add(cmds.getJSONObject(i).optString("command_type"))
                        }
                    }
                }
            }

            // 2. Also log activity traces into audit_logs if user is signed in
            if (session != null && session.accessToken.isNotBlank() && traces.isNotEmpty() && schoolId.isNotBlank()) {
                val auditObj = JSONObject().apply {
                    put("school_id", schoolId)
                    put("action", "CHROME_APP_TRACE")
                    put("target_type", "android_device")
                    put("actor_type", "student")
                    put("metadata", JSONObject().apply {
                        put("device_id", deviceId)
                        put("student", session.email)
                        put("recent_traces", JSONArray(traces.take(10)))
                    })
                }
                val audReq = Request.Builder()
                    .url("$baseUrl/rest/v1/audit_logs")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .addHeader("Content-Type", "application/json")
                    .post(auditObj.toString().toRequestBody(jsonType))
                    .build()
                client.newCall(audReq).execute().close()
            }
        } catch (_: Exception) {}

        commandsToRun
    }

    private fun arrToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty()) list.add(s)
        }
        return list
    }
}
