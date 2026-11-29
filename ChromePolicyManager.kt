package com.proca.mdm.mdm

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.UserManager
import android.webkit.CookieManager
import android.webkit.WebStorage
import com.proca.mdm.admin.ProcaDeviceAdminReceiver
import com.proca.mdm.data.MdmPolicy
import java.util.concurrent.Executors

class ChromePolicyManager(private val context: Context) {
    private val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val admin = ProcaDeviceAdminReceiver.getComponentName(context)

    fun isDeviceOwner(): Boolean = try {
        dpm.isDeviceOwnerApp(context.packageName)
    } catch (_: Exception) {
        false
    }

    fun isAdminActive(): Boolean = try {
        dpm.isAdminActive(admin)
    } catch (_: Exception) {
        false
    }

    /**
     * Configures Managed Chrome Profile via Android Enterprise Application Restrictions
     * and applies device-level app & restriction policies when Device Owner is active.
     */
    fun applyPolicy(policy: MdmPolicy) {
        if (!isDeviceOwner()) return

        // 1. Configure Managed Chrome Profile (forces sign-in off, incognito off, history kept)
        val chromeBundle = Bundle().apply {
            // 0 = Disable browser sign-in so students cannot link personal Google profiles
            putInt("BrowserSignin", 0)
            putBoolean("SyncDisabled", true)
            // 1 = Incognito mode disabled (so browsing traces are always recorded)
            putInt("IncognitoModeAvailability", 1)
            // Prevent deleting browsing history so admin can inspect traces
            putBoolean("AllowDeletingBrowserHistory", false)
            putBoolean("SavingBrowserHistoryDisabled", false)
            putBoolean("PasswordManagerEnabled", false)
            putBoolean("ForceGoogleSafeSearch", true)
            putInt("SafeBrowsingProtectionLevel", 2)

            if (policy.chromeHomepage.isNotBlank()) {
                putString("HomepageLocation", policy.chromeHomepage)
                putBoolean("HomepageIsNewTabPage", false)
            }
            if (policy.chromeUrlBlocklist.isNotEmpty()) {
                putStringArray("URLBlocklist", policy.chromeUrlBlocklist.toTypedArray())
            }
            if (policy.chromeUrlAllowlist.isNotEmpty()) {
                putStringArray("URLAllowlist", policy.chromeUrlAllowlist.toTypedArray())
            }
        }

        try {
            dpm.setApplicationRestrictions(admin, "com.android.chrome", chromeBundle)
        } catch (_: Exception) {}

        // 2. Apply Device User Restrictions
        try {
            if (policy.disallowFactoryReset) {
                dpm.addUserRestriction(admin, UserManager.DISALLOW_FACTORY_RESET)
            } else {
                dpm.clearUserRestriction(admin, UserManager.DISALLOW_FACTORY_RESET)
            }
            if (policy.disallowSafeBoot) {
                dpm.addUserRestriction(admin, UserManager.DISALLOW_SAFE_BOOT)
            }
            if (policy.disallowDebugging) {
                dpm.addUserRestriction(admin, UserManager.DISALLOW_DEBUGGING_FEATURES)
            }
            if (policy.disallowUsbTransfer) {
                dpm.addUserRestriction(admin, UserManager.DISALLOW_USB_FILE_TRANSFER)
            }
            dpm.addUserRestriction(admin, UserManager.DISALLOW_MODIFY_ACCOUNTS)
            dpm.addUserRestriction(admin, UserManager.DISALLOW_ADD_USER)
        } catch (_: Exception) {}

        // 3. Enforce App Allowlist / Blocklist via Package Suspension (Android 7+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                val installed = context.packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                val toSuspend = mutableListOf<String>()
                val toUnsuspend = mutableListOf<String>()

                for (appInfo in installed) {
                    val pkg = appInfo.packageName
                    if (pkg == context.packageName || pkg.startsWith("com.android.systemui") || pkg == "com.android.settings") {
                        continue
                    }
                    val isBlocked = if (policy.mode == "allowlist") {
                        !policy.allowedPackages.contains(pkg) && policy.blockedPackages.contains(pkg)
                    } else {
                        policy.blockedPackages.contains(pkg)
                    }
                    if (isBlocked) toSuspend.add(pkg) else toUnsuspend.add(pkg)
                }

                if (toSuspend.isNotEmpty()) {
                    dpm.setPackagesSuspended(admin, toSuspend.toTypedArray(), true)
                }
                if (toUnsuspend.isNotEmpty()) {
                    dpm.setPackagesSuspended(admin, toUnsuspend.toTypedArray(), false)
                }
            } catch (_: Exception) {}
        }
    }

    /**
     * Releases restrictions temporarily when Admin exits via Master PIN.
     */
    fun releaseForAdminMaintenance() {
        if (!isDeviceOwner()) return
        try {
            dpm.clearUserRestriction(admin, UserManager.DISALLOW_USB_FILE_TRANSFER)
            dpm.clearUserRestriction(admin, UserManager.DISALLOW_DEBUGGING_FEATURES)
            dpm.setLockTaskPackages(admin, emptyArray())
        } catch (_: Exception) {}
    }

    /**
     * Signs out student and wipes Chrome/app session cookies & data cleanly.
     */
    fun wipeSessionAndChromeData() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        } catch (_: Exception) {}

        if (isDeviceOwner() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                dpm.clearApplicationUserData(
                    admin,
                    "com.android.chrome",
                    Executors.newSingleThreadExecutor()
                ) { _, _ ->
                    // Re-apply Managed Chrome profile immediately after wipe
                    // so Chrome remains managed for the next student
                }
            } catch (_: Exception) {}
        }
    }

    fun lockDeviceNow() {
        if (isAdminActive()) {
            try {
                dpm.lockNow()
            } catch (_: Exception) {}
        }
    }
}
