# Known Limitations

MAD BLOCKER prioritizes honesty and reliability over misleading claims. Please note these technical constraints of local DNS filtering on Android:

1. **YouTube In-Stream Ads**:
   YouTube serves advertisements and normal video streams from shared infrastructure/domains. DNS-level filtering cannot reliably remove all in-stream YouTube advertisements without breaking video playback.
2. **SponsorBlock Automatic Skipping**:
   MAD BLOCKER integrates the free public SponsorBlock community API (`sponsor.ajay.app`) to retrieve skip timestamps by video ID. It does **not** inject code into the official YouTube app, modify YouTube APKs, or claim automatic skipping inside the official YouTube app without a compatible playback environment.
3. **Apps Using DNS-over-HTTPS (DoH) or Hardcoded DNS**:
   Some apps and browsers bypass the system DNS resolver using built-in DoH/DoT or hardcoded IPs. Those requests may bypass local DNS-only VPN interception.
4. **Android Single-VPN Slot**:
   Android allows only one active `VpnService` at a time. Running another VPN simultaneously will revoke MAD BLOCKER's VPN session (handled gracefully via `onRevoke()`).
5. **IPv6-Only DNS Servers**:
   The current TUN configuration intercepts IPv4 DNS requests destined for `10.111.222.2:53`. Full IPv6 DNS packet handling (`fe80::`/ULA) can be added as a future enhancement if needed on IPv6-only cellular networks.
6. **Gradle Wrapper Binary**:
   This archive does not contain `gradlew`, `gradlew.bat`, or `gradle-wrapper.jar`. The included GitHub Actions workflow installs Gradle 8.7 directly and builds the APK without the wrapper. For local command-line builds, install Gradle 8.7 and run `gradle :app:assembleDebug`, or generate a wrapper with `gradle wrapper --gradle-version 8.7`.
7. **DNS Transport Coverage**:
   The current tunnel parser handles IPv4 UDP DNS packets. It does not provide full IPv6 packet processing or accept DNS-over-TCP traffic from apps through the tunnel. The upstream resolver fallback to TCP only applies when the upstream UDP response is truncated.
