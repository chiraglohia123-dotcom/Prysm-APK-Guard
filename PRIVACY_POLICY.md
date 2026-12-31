# Privacy Policy — Prysm APK Guard

**Effective Date:** December 31, 2026  
**Developer:** Chirag Lohia (`chiraglohia123@gmail.com`)  
**Package ID:** `com.pocketguard.antivirus`

Prysm APK Guard is designed to protect your Android device **locally on-device**. We respect your privacy and do **not** collect, sell, track, or upload your personal files, installed app lists, or browsing data.

## 1. Information We Do Not Collect
- We do **not** upload scanned files, APKs, folders, or SD card contents to any server.
- We do **not** collect personal identifiers, contacts, location, photos, messages, or analytics/telemetry.
- We do **not** include third-party advertising SDKs or trackers.

## 2. How Scanning & Storage Work
- All file, archive/APK, heuristic, signature hash, permission audit, and phishing URL checks run **100% locally** on your phone.
- Quarantined items (`.qtn`) are stored privately inside the app's own internal sandbox (`filesDir/quarantine/`) until you restore or permanently delete them.
- Scan history and preferences are stored locally in JSON files on your device and can be cleared anytime from **Vault → Scan History → Clear History**.

## 3. Permissions Used & Why
- **`QUERY_ALL_PACKAGES`:** Required strictly to audit installed user apps and APKs on your phone for known malicious hashes, debug/sideload risk markers, and high-risk permission combinations. No app list is ever transmitted off your device.
- **`MANAGE_EXTERNAL_STORAGE` (optional) / `READ_EXTERNAL_STORAGE` (Android 8–12):** Used solely when you grant it to scan Internal Storage and removable SD card files/folders for malware and clean temporary/thumbnail caches. You can also scan individual files or folders using Android's Storage Access Framework picker without granting full storage access.
- **`REQUEST_DELETE_PACKAGES`:** Launches Android's official uninstall confirmation dialog when you choose to remove a flagged app.
- **`INTERNET` & `ACCESS_NETWORK_STATE`:** Used strictly for HTTPS-only downloads of verified threat-signature definition feeds (`signatures.json`). No personal data is sent in these requests.
- **`RECEIVE_BOOT_COMPLETED`:** Keeps your optional automatic background virus-definition sync scheduled after device restart (`JobScheduler`, Wi-Fi only by default).

## 4. Network & Security
- All definition-feed requests enforce **HTTPS only** (`usesCleartextTraffic="false"`).
- Downloaded definition feeds are validated strictly for valid SHA-256 and MD5 formats before being stored.

## 5. Children's Privacy
Prysm APK Guard does not knowingly collect any personal information from anyone, including children under 13.

## 6. Changes & Contact
Updates to this policy will be posted in this repository (`PRIVACY_POLICY.md`).  
For questions or privacy requests, contact: **chiraglohia123@gmail.com**
