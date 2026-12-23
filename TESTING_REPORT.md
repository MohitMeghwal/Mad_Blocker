# Testing & Verification Report

## Environment Note
This source project was generated and statically verified inside an offline sandbox environment without the Android SDK, Gradle daemon, or an Android emulator. **Live APK compilation and on-device VPN runtime testing must be performed in Android Studio / on a real Android 8.0–15 device.**

## Completed Static Checks
- All XML files (`AndroidManifest.xml`, `strings.xml`, `values-hi/strings.xml`, `colors.xml`, `themes.xml`, drawables, adaptive icons, backup rules) validated for well-formed XML syntax.
- All Kotlin source files checked for balanced braces, valid package declarations, consistent package names (`com.madblocker.*`), and absence of empty stub classes.
- Unit tests included for:
  - `DomainValidatorTest` (domain normalization, validation, subdomain matching).
  - `DnsPacketParserTest` (RFC 1035 query parsing and `0.0.0.0` blocked response generation).
- Bundled blocklist (`res/raw/default_blocklist.txt`) verified to contain only dedicated ad/analytics/tracker domains with **no major shared service domains** (such as `youtube.com`, `googlevideo.com`, `google.com`, `googleapis.com`).

## On-Device QA Checklist (Run After Opening in Android Studio)
1. **Fresh Install (Android 8.0–15, 4 GB RAM)**: Launch app, confirm Dark theme matches reference aesthetic, verify zero login/subscription prompts.
2. **Empty App Selection Guard**: Tap **START** before selecting any apps → confirm error banner guides user to the Apps tab.
3. **Select Apps Persistence**: Select Chrome + Instagram, tap **Save Selection**, force-close app, reopen → selections persist.
4. **VPN Permission Flow**: Tap **START**, deny permission → confirm `ERROR` state with clear message; tap **START** again and approve → confirm `PROTECTED` status and live timer.
5. **Real DNS Filtering**: Open a selected app loading a blocked domain (`doubleclick.net`) → verify **Blocked** counter increments and normal sites continue loading.
6. **Unselected App Isolation**: Open an unselected app → verify traffic does not route through MAD BLOCKER.
7. **Live Selection Update**: While `PROTECTED`, change selected apps and tap **Save Selection** → verify service safely reloads.
8. **Custom Blocklist & Allowlist Priority**: Add `ads.example.com` (Block) and `trusted.example.com` (Allow), restart app → verify persistence and that Allow overrides Block.
9. **Network Transition**: Switch Wi-Fi ↔ mobile data while `PROTECTED` → verify DNS cache clears and internet remains working.
10. **Language & Theme Switching**: Switch English ↔ Hindi and Dark ↔ Light → verify localized strings and clean contrast.
11. **SponsorBlock API**: Enter a known YouTube video ID in the Blocklist tab and tap **Check** → confirm segments or clean "no segments found" feedback.
12. **Clean Shutdown**: Tap **STOP** (and test notification **Stop** action) → verify foreground notification clears and status becomes `DISCONNECTED`.
