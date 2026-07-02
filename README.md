# Mobile Space Info

Android app for finding what occupies phone storage. It scans shared storage and draws a treemap: each rectangle is a folder or file group, and its area is proportional to used space.

## Features

- Android 11+ only (`minSdk 30`).
- Separate permission screen with a button that opens the system "All files access" settings page for this app.
- Full storage scan after permission is granted.
- Treemap visualization with tightly packed rectangles.
- Tap a folder rectangle to drill down; use `Up` or Android back to return.

## Build

Use JDK 17 and Android SDK 35. If they are installed locally, set `JAVA_HOME` and `ANDROID_HOME`, then build from PowerShell:

```powershell
$env:JAVA_HOME='C:\path\to\jdk-17'
$env:ANDROID_HOME='C:\path\to\Android\Sdk'
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME
$env:PATH="$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:PATH"
.\gradlew.bat assembleDebug --no-daemon
```

The debug APK is produced at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Permission note

Android does not expose full filesystem scanning through a normal runtime permission dialog on Android 11+. The app uses `MANAGE_EXTERNAL_STORAGE`, so the user must enable access on the special system settings page opened by the app.
