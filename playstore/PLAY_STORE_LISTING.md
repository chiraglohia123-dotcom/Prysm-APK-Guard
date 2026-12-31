# Google Play Store Submission Pack — Prysm APK Guard v1.0.0

Everything prepared for submitting **Prysm APK Guard** (`com.pocketguard.antivirus`) via [Google Play Console](https://play.google.com/console).

## 1. Upload Artifact
- **Signed App Bundle (`.aab`):** `Prysm-APK-Guard-1.0.0-play.aab` (built from flavor `playRelease`, **omits** `REQUEST_INSTALL_PACKAGES` and `KILL_BACKGROUND_PROCESSES` while keeping online `signatures.json` virus database updates enabled).
- **Version:** `1.0.0` (`versionCode: 18`)
- **Min / Target SDK:** `26` (Android 8.0) / `35` (Android 15)
- **Signing Keystore:** `signing/pocketguard-release.jks` (keep backed up safely! Never lose it.)

## 2. Store Listing Copy (Ready to Paste)

**App Name (max 30 chars):**
`Prysm APK Guard`

**Short Description (max 80 chars):**
`On-device APK & storage antivirus scanner with local privacy and zero ads.`

**Full Description (max 4000 chars):**
> Prysm APK Guard protects your Android device with fast, 100% on-device APK and storage malware scanning — no cloud file uploads, no ads, and no tracking.
>
> **Core Security Features**
> - **Unified Full Scan:** Inspects installed apps, APKs, Internal Storage, and removable SD cards in one tap, with live progress traced directly around the Prysm shield emblem.
> - **Separate Storage Scans:** Run targeted Internal Storage, SD Card, Downloads, folder, or single-file scans anytime.
> - **Deep Heuristic & Archive Engine:** Checks SHA-256/MD5 threat signatures, spoofed file types, double extensions, entropy anomalies, Zip-Slip archive exploits, and suspicious APK payloads.
> - **Installed App Auditor:** Real app icons, search, sort, risk scoring, sideload detection, sensitive permission breakdown, and one-tap App Info / Uninstall controls.
> - **Quarantine Vault:** Isolates flagged files safely as non-executable `.qtn` payloads with Restore and Delete controls.
> - **Unlimited Max File Size:** Scans files and APKs of any size by default (or set a custom 10–500 MB limit).
> - **Security Tools:** Shared thumbnail/temp cache cleanup, leftover APK & junk finder, offline phishing/scam URL checker (including UPI/KYC lures), and device security posture audit.
> - **Automatic Virus Database Updates:** HTTPS-only `signatures.json` definition syncing via Android JobScheduler (Wi-Fi only by default).
>
> **Privacy First**
> All scans execute locally on your phone. Your files and app lists never leave your device.

## 3. Store Graphics
- **Hi-Res Icon:** `playstore/icon-512.png` (`512×512` PNG)
- **Feature Graphic:** `playstore/feature-graphic-1024x500.png` (`1024×500` PNG)
- **Phone Screenshots:** Capture 4–6 screenshots from your phone running `Prysm APK Guard` (Shield screen, active scan with shield progress, Apps audit tab, Tools dropdowns, Vault & Updates, App Menu/About).

## 4. Public Privacy Policy URL
Commit/host `PRIVACY_POLICY.md` in your public GitHub repository and paste this HTTPS URL into Play Console:
```text
https://github.com/chiraglohia123-dotcom/Prysm-APK-Guard/blob/main/PRIVACY_POLICY.md
```

## 5. Data Safety Form Answers
- **Does your app collect or share any required user data types?** → **No**
- **Are files/app lists transmitted off-device?** → **No** (100% local scanning; HTTPS requests only download read-only `signatures.json` threat hashes).
- **Ads / Analytics SDKs?** → **No**

## 6. Restricted Permission Declarations (Play Console → App Content)
1. **`QUERY_ALL_PACKAGES` (Package Visibility)**
   - *Category:* Security / Antivirus
   - *Justification:* "Prysm APK Guard is an on-device antivirus and APK security auditor. Its core functionality requires inspecting installed user applications, APK SHA-256 hashes, installer sources, and dangerous permission combinations to detect malicious or high-risk sideloaded apps. No app inventory leaves the device."
2. **`MANAGE_EXTERNAL_STORAGE` (All Files Access)**
   - *Category:* Antivirus / Device Security
   - *Justification:* "Prysm APK Guard's core purpose is scanning Internal Storage and removable SD cards for malware, disguised executables, Zip-Slip archives, and leftover APK payloads, plus cleaning accessible thumbnail/temporary caches. Without All Files Access, users cannot run full-storage malware scans. Scanning single files or folders via SAF remains available if the user declines."
   - *Tip:* Record a short 30–60s screen recording showing: launching Prysm → granting All Files Access → running Full Scan → viewing/quarantining the safe EICAR Self-Test file.

## 7. Play Console Launch Checklist
1. Create a Google Play Console developer account (\$25 one-time fee) and complete identity verification.
2. Create app **Prysm APK Guard**, Default language **English**, App type **App**, Free, Category **Tools** (or **Security / Productivity**).
3. Complete **App content** (Privacy Policy URL, Ads = No, Content Rating, Target Audience, Data Safety, `QUERY_ALL_PACKAGES` & `MANAGE_EXTERNAL_STORAGE` declarations).
4. Upload `Prysm-APK-Guard-1.0.0-play.aab` to **Closed testing** (new personal developer accounts must run a closed test with **12+ testers opted in for 14 continuous days** before applying for Production access).
5. After approval, promote to **Production**!
