# Build, Release & GitHub Distribution Guide

## 1. Prerequisites
- **Android Studio** (Ladybug 2024.2+ recommended)
- **JDK 17**
- **Android SDK Platform 35** and Build-Tools 35

> Note: This project includes `gradle/wrapper/gradle-wrapper.properties` pointing to Gradle 8.7. When you open the project in Android Studio, Android Studio will sync and run Gradle automatically. If you want `gradlew` scripts in the repo, run `gradle wrapper --gradle-version 8.7` once inside the project root.

## 2. Building a Debug APK
From Android Studio:
1. **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
2. Output: `app/build/outputs/apk/debug/app-debug.apk`.

From Terminal:
```bash
./gradlew assembleDebug
```

## 3. Building a Signed Release APK
1. In Android Studio: **Build → Generate Signed Bundle / APK → APK**.
2. Create or select a keystore (`.jks`) — **never commit your keystore or passwords to GitHub**.
3. Choose **release** build variant.
4. Output: `app/build/outputs/apk/release/app-release.apk`.

## 4. Uploading to GitHub
```bash
cd MAD-BLOCKER
git init
git add .
git commit -m "Initial release: MAD BLOCKER v1.0.0"
git branch -M main
git remote add origin https://github.com/<your-username>/MAD-BLOCKER.git
git push -u origin main
```

## 5. Publishing via GitHub Releases (Free APK Distribution)
1. Go to your GitHub repository → **Releases → Draft a new release**.
2. Tag version: `v1.0.0`.
3. Title: `MAD BLOCKER v1.0.0`.
4. Drag and drop `app-release.apk` into the **Attach binaries** box.
5. Add release notes + SHA-256 checksum (`sha256sum app-release.apk`).
6. Click **Publish release**.

## 6. Optional GitHub Pages Download Site
You can enable **Settings → Pages** on the repository (deploy from `/docs` or a `gh-pages` branch) to provide a simple free download page linking directly to the latest GitHub Release APK.
