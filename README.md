# Prysm APK Guard — Android Offline Antivirus

Prysm APK Guard is a Kotlin + Jetpack Compose Android antivirus focused on **file & download malware scanning (signature + heuristic)**, paired with **installed app / APK auditing** and a private **Quarantine Vault**.

Everything runs **100% offline** on the device — no files or app lists are uploaded.

## Key Features (v2.0.0)

- **One-Click Full Storage Scan (Internal + SD Card)**
  - Discovers internal shared storage plus any mounted removable SD cards / external volumes and deep-scans them in one click (with canonical symlink-loop guards and OS-protected directory skipping).
- **Cyber Tools Hub (`Tools` tab)**
  - **Cache & Memory Cleaner:** Real RAM & per-volume storage telemetry (`ActivityManager` + `StatFs`), one-tap app cache cleanup with exact bytes freed, and shortcut to Android System Storage Settings for other apps' private caches.
  - **Junk & Leftover APK Cleaner:** Finds stale `.apk`/`.xapk` installers, `.tmp`/`.part` files, and large ≥50 MB downloads across Internal + SD storage.
  - **Offline Phishing & Scam Link Scanner:** Detects HTTP, raw IP hosts, Punycode, `@` masking, shorteners, risky TLDs, direct APK links, and banking/UPI/KYC spoofing lures.
  - **Device Security Posture Audit:** Real 0–100 score across Screen Lock, USB Debugging (ADB), Root indicators, Storage Encryption, OS Security Patch age, VPN status, and Full Storage Access.

- **File & Download Malware Scanner**
  - Streaming **SHA-256 & MD5** signature matching (includes the standard EICAR test signature).
  - **Magic-byte spoofing detection** (catches executables disguised as `.pdf`, `.jpg`, `.png`, `.txt`, etc.).
  - **Double-extension deception detection** (e.g., `receipt.pdf.apk`, `invoice.pdf.sh`).
  - **Deep archive & APK inspection** (with zip-bomb entry/byte caps): flags **Zip-Slip** path traversal (`../`), nested executables/APKs/DEX in assets, nested EICAR test payloads, and suspicious code markers (`DexClassLoader`, `Runtime.exec`, SMS/overlay patterns).
  - **Script heuristic analysis** for `curl | sh` droppers, Base64-decoded execution, silent `pm install`, root/remount commands, and phishing indicators.
  - **Shannon entropy analysis** to surface packed or encrypted binary payloads.
  - Supports **direct Downloads scanning** (optional all-files access on Android 11+), **single-file picking** (`OpenDocument`), and **recursive folder scanning** (`OpenDocumentTree` via Storage Access Framework).
  - **Safe EICAR Self-Test** built right in so you can test live detection and Quarantine immediately.

- **Installed App & APK Audit**
  - Hashes each installed user app's base APK (SHA-256) against the offline signature database.
  - Checks installer provenance (official store vs sideloaded/unknown), `FLAG_DEBUGGABLE`, and outdated `targetSdk`.
  - Detects **toxic permission combinations**: SMS/OTP stealer, notification listener exfiltration, Accessibility + overlay banking trojan, silent APK dropper, and stalkerware clusters.

- **Quarantine Vault & History**
  - Moves flagged local files into app-private storage (`files/quarantine/*.qtn`) with execute permissions stripped.
  - Supports **Restore** (with safe collision renaming) and **Permanent Delete**.
  - Tracks scan history and configurable engine settings (deep archive inspection, strict sideload warnings, hidden files, max file size 10–250 MB).

## Project Structure

```
Prysm-APK-Guard/
├── app/src/main/java/com/pocketguard/antivirus/
│   ├── MainActivity.kt
│   ├── model/ScanModels.kt
│   ├── data/
│   │   ├── QuarantineManager.kt
│   │   └── ScanRepository.kt
│   ├── scanner/
│   │   ├── HashUtils.kt
│   │   ├── SignatureDatabase.kt
│   │   ├── ArchiveInspector.kt
│   │   ├── HeuristicAnalyzer.kt
│   │   ├── FileScanner.kt
│   │   ├── AppPermissionAuditor.kt
│   │   └── AppScanner.kt
│   ├── updater/
│   │   ├── UpdateModels.kt
│   │   ├── UpdateParsers.kt
│   │   ├── SignatureFeedStore.kt
│   │   └── OnlineUpdater.kt
│   └── ui/
│       ├── PocketGuardViewModel.kt
│       ├── theme/Theme.kt
│       ├── components/SecurityComponents.kt
│       └── screens/
│           ├── ShieldScreen.kt
│           ├── FilesScreen.kt
│           ├── AppsScreen.kt
│           └── VaultScreen.kt
└── app/src/test/java/com/pocketguard/antivirus/
```

## Build & Run

Requirements: JDK 17+, Android SDK (API 35), Gradle 8.8+.

```bash
# Run unit tests for the scanning engine, updater & quarantine vault
./gradlew testDebugUnitTest

# Build release APK
./gradlew assembleRelease
```

The release APK is generated at:
`app/build/outputs/apk/release/app-release.apk`

Install onto a connected Android device with USB debugging enabled:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Online Updates (v1.3.0+)

Scanning stays 100% on-device — no files or app lists are ever uploaded. Prysm APK Guard uses HTTPS only to check for updates:

- **Automatic definition updates:** Uses Android's native `JobScheduler` (battery-not-low + reboot-persistent via `RECEIVE_BOOT_COMPLETED`) plus a silent startup check when stale. Configurable in **Vault → Online Updates** (**Every 12h / Daily / Weekly**, **Wi-Fi only** toggle).
- **Manual definition updates:** Fetches `https://raw.githubusercontent.com/chiraglohia123-dotcom/Prysm-APK-Guard/main/updates/signatures.json`, validates all hashes, saves them privately, and merges them into `SignatureDatabase`.
- **App updates:** Fetches `updates/version.json`, downloads the APK over HTTPS, **verifies its SHA-256 checksum**, and launches Android's installer via `FileProvider`.

## Security & Android Sandbox Notes

Prysm APK Guard follows Android's real security model and does not claim root/kernel powers:
- Third-party apps on unrooted Android cannot inspect other apps' private `/data/data/` directories or intercept kernel syscalls.
- For full real-time OS-level protection, keep **Google Play Protect** enabled alongside on-demand scanning.
- Granting "All files access" is **optional** — Prysm APK Guard works without it using Android's private file/folder pickers.
- The built-in EICAR test string is assembled dynamically at runtime so development machines and source scanners do not falsely flag the repository.
- The Android package ID (`com.pocketguard.antivirus`) is kept unchanged so existing v1.0.0 / v1.1.0 installs upgrade in place without losing Quarantine or history data.
