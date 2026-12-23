# MAD BLOCKER

**MAD BLOCKER** is a free, lightweight, privacy-first native Android application for per-app local DNS ad and tracker filtering.

> **Open the app → Select apps → Start Protection.**

No login. No email. No password. No subscription. No ad SDKs. No paid backend.

---

## Key Features

- **Dark Cybersecurity UI**: Deep charcoal background, subtle halftone texture, crisp typography, teal accents, animated dotted concentric connection rings, and a tactile capsule power button. Includes a Light theme toggle.
- **Per-App VPN Routing (`VpnService`)**: Uses `VpnService.Builder.addAllowedApplication(pkg)` so **only the apps you select** route their DNS requests through MAD BLOCKER.
- **Real Local DNS Filtering Engine**:
  - Split-tunnel DNS-only interception (`10.111.222.2:53`) so normal HTTP/HTTPS/video traffic stays at full native speed with zero TLS interception.
  - RFC 1035 DNS packet parser & safe response builder (`0.0.0.0` for `A`, `::` for `AAAA`, `NXDOMAIN` for other types).
  - Rule priority: **Allowlist → Custom Blocklist → Bundled Ad/Tracker Blocklist**.
  - Bounded in-memory LRU DNS cache (512 entries) tuned for 4 GB RAM devices.
  - Protected upstream forwarding to public DNS (`1.1.1.1`) over UDP with TCP fallback on truncated responses.
- **Live Truthful Statistics**: Displays real blocked requests, allowed requests, selected apps count, and live protection duration timer.
- **Custom Blocklist & Allowlist**: Add, search, filter, enable/disable, remove, and restore default rules persisted in Room.
- **YouTube & SponsorBlock Section**:
  - Clear, honest explanation of DNS filtering limits on YouTube's shared infrastructure.
  - Free public SponsorBlock API (`https://sponsor.ajay.app/api/skipSegments`) lookup by video ID with category toggles (`sponsor`, `selfpromo`, `intro`, `outro`, `interaction`).
- **Bilingual Support**: English and Hindi (`हिन्दी`) UI with in-app switcher.
- **Optional Auto-Reconnect**: `BootReceiver` restarts protection after reboot when enabled and previously active.

---

## Architecture & Project Structure

```text
MAD-BLOCKER/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/madblocker/
│       │   │   ├── MadBlockerApp.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/model/Models.kt
│       │   │   ├── database/
│       │   │   │   ├── Entities.kt
│       │   │   │   ├── Daos.kt
│       │   │   │   └── MadBlockerDatabase.kt
│       │   │   ├── dns/
│       │   │   │   ├── DnsCache.kt
│       │   │   │   ├── DnsFilterEngine.kt
│       │   │   │   └── DnsPacketParser.kt
│       │   │   ├── repository/
│       │   │   │   ├── AppSelectionRepository.kt
│       │   │   │   ├── BlocklistRepository.kt
│       │   │   │   └── SettingsRepository.kt
│       │   │   ├── sponsorblock/
│       │   │   │   ├── SponsorBlockApi.kt
│       │   │   │   └── SponsorBlockRepository.kt
│       │   │   ├── ui/
│       │   │   │   ├── apps/
│       │   │   │   ├── blocklist/
│       │   │   │   ├── components/
│       │   │   │   ├── home/
│       │   │   │   ├── settings/
│       │   │   │   └── theme/
│       │   │   ├── utils/
│       │   │   └── vpn/
│       │   │       ├── BootReceiver.kt
│       │   │       ├── Ipv4PacketUtils.kt
│       │   │       ├── MadBlockerVpnService.kt
│       │   │       └── VpnStateHolder.kt
│       │   └── res/
│       │       ├── drawable/
│       │       ├── mipmap-anydpi-v26/
│       │       ├── raw/default_blocklist.txt
│       │       ├── values/
│       │       ├── values-hi/
│       │       └── xml/
│       └── test/java/com/madblocker/
├── docs/
│   ├── BUILD_AND_RELEASE.md
│   ├── KNOWN_LIMITATIONS.md
│   └── TESTING_REPORT.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── LICENSE
```

---

## Tech Stack

- **Language**: Kotlin 2.0.21
- **UI**: Jetpack Compose + Material 3 (Compose BOM `2024.10.01`)
- **Storage**: Room `2.6.1` (KSP) + DataStore Preferences `1.1.1`
- **Networking**: Android `VpnService`, raw IPv4/UDP/TCP DNS forwarding, `HttpURLConnection` for SponsorBlock
- **Targets**: `minSdk 26` (Android 8.0), `targetSdk 35` / `compileSdk 35` (Android 15)

---

## Quick Start (Build in Android Studio)

1. Extract `MAD-BLOCKER-Android-Project.zip`.
2. Open the `MAD-BLOCKER` folder in **Android Studio Hedgehog / Jellyfish / Ladybug** or newer.
3. Let Gradle sync (requires JDK 17 and Android SDK 35).
4. Connect an Android 8.0+ device or start an emulator.
5. Press **Run** (`app` configuration).

For command-line APK builds, release signing, and GitHub Releases distribution, see [`docs/BUILD_AND_RELEASE.md`](docs/BUILD_AND_RELEASE.md).

---

## Privacy Notice

MAD BLOCKER processes DNS domain names **locally on your device**. It does **not**:
- Decrypt HTTPS traffic or install root certificates.
- Inspect passwords, messages, or page contents.
- Modify third-party APKs or inject code into YouTube.
- Require an account, collect analytics, or send browsing logs to any MAD BLOCKER server.

Allowed DNS queries are forwarded directly to the public resolver (`1.1.1.1`). Local activity logs are automatically capped at the most recent 10,000 rows and can be cleared anytime in **Settings**.

---

## License

Released under the [MIT License](LICENSE).


## Build an installable APK with GitHub

The repository includes `.github/workflows/android-apk.yml`. Upload the project to a GitHub repository, open **Actions**, run **Build MAD BLOCKER APK**, and download the `MAD-BLOCKER-APK` artifact after the workflow succeeds. The artifact is a debug-signed APK for personal testing. See [docs/GITHUB_INSTALLATION.md](docs/GITHUB_INSTALLATION.md) for installation and GitHub Release instructions.
