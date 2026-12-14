# iOS-style Launcher (Android)
1. Install Android Studio, then File > Open > this folder (let Gradle sync).
2. Build > Build Bundle(s) / APK(s) > Build APK(s). APK: app/build/outputs/apk/debug/
3. Install the APK, press Home, choose "iOS Launcher" > Always.
Use: tap = launch with bounce; long-press or Edit = icons wiggle, tap an app to change icon image / color / reset; Dark / Light button toggles theme.

## Build on GitHub (no Android Studio)
Push this folder to a GitHub repo. Open the Actions tab > "Build APK" > latest run > download the artifact "IosLauncher-debug-apk" (a zip containing app-debug.apk).
