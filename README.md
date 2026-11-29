# Proca MDM Android App (Kotlin + Jetpack Compose)

Managed student launcher and Android Device Owner client for **PROCA**, connected to Supabase (`https://lidditmzydhtdkjjdhxz.supabase.co`).

## Build APK Using GitHub (No Android Studio Needed!)
1. Create a new GitHub repository (public or private) on your phone browser.
2. Upload the contents of this `ProcaMDM` folder (including `.github/workflows/build-apk.yml`) to the repository.
3. Open the **Actions** tab on GitHub — the **Build Proca MDM APK** workflow will run automatically (or tap **Run workflow**).
4. Once finished (~2 minutes), tap the completed workflow run and download **ProcaMDM-debug-apk** (`app-debug.apk`) straight to your phone!

## Testing Safely on Your Personal Phone (No Factory Reset Needed)
- Installing `app-debug.apk` directly on your phone runs in **Test Mode** (`Device Owner = false`).
- It **will NOT lock you out** of your phone, **will NOT suspend your personal apps**, and **will NOT disable factory reset or back navigation**.
- Tap the school logo **5 times** on the login or home screen anytime to open **Admin Diagnostics** and tap **Exit Test Mode** (default PIN: `123456`).

## Full School Deployment (Dedicated School Devices)
On a clean/factory-reset school device (before adding a Google account), grant Device Owner privileges via ADB for full Managed Chrome restrictions and app lock:
```bash
adb install app-debug.apk
adb shell dpm set-device-owner com.proca.mdm/.admin.ProcaDeviceAdminReceiver
```
