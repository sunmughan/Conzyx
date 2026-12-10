# Conzyx app delivery — 2026-11-13

Delivered on the user's order in chat (21:43 IST 2026-11-13): "APP DENE BOLA NA".
Delivery agent run; the storage link goes to the user via the parent (no APK
attached in chat — chat attachments download without the .apk extension).

## What was delivered

- **File:** `app-online-release.apk` (the online variant; small download,
  runtime bundles fetched on demand)
- **Version:** 3.5.18, versionCode 82, package `com.codeair.mhe`
- **Size:** 8,853,915 bytes
- **SHA-256:** `8736b5db2cc016055a6fe6cc2d7edbef485307295c82a2e7526a25219154f025`
- **Built from:** commit `d139c1ea8e1861ef1e853683899f3f77b94e0613` (HEAD of
  branch `v3`, "Phase 5 (part 2): record run log and final CI result")
- **Storage link:** https://muse.ai/files/1335585102974481/956840527258531/h9rg95wxxkx3ihj5l9ubs4wb/app-online-release.apk
- **Link expires:** 2026-11-15T16:19:32Z (21:49 IST 2026-11-15)
- **Local copy:** `~/workspace/conzyx-delivery-2026-11-13/app-online-release.apk`
  (verification script `verify_apk.py` in the same directory)

## How it was verified (all firsthand, this run)

1. **Repo state:** branch `v3`, HEAD `d139c1ea` confirmed via git.
2. **CI run 43381140005 (#1174, "Android QA"):** headSha `d139c1ea`,
   conclusion SUCCESS, 2026-11-13T06:47:24Z → 07:08:14Z. The workflow's
   `release` job publishes freshly built APKs to the current release on
   every successful `v3` push.
3. **Release assets:** `v3.5.18` APKs uploaded 2026-11-13T07:07:47Z, inside
   run #1174's window. GitHub API digest for `app-online-release.apk`
   matches the downloaded file byte for byte (size + SHA-256).
4. **In-APK provenance:** `META-INF/version-control-info.textproto` inside
   the APK records `revision: "d139c1ea8e1861ef1e853683899f3f77b94e0613"`.
5. **Manifest (AXML parsed locally):** package `com.codeair.mhe`,
   versionCode 82, versionName `3.5.18`. Matches `app/build.gradle.kts`
   and `mobile-harness-update.json` (versionCode 82, versionName 3.5.18).
6. **Signing certificate (APK Signing Block v2, id 0x7109871a, DER cert
   scanned at 0x30 0x82, parsed with python cryptography):**
   subject/issuer `CN=Codeair Software Solutions, OU=Mobile Harness,
   O=Codeair Software Solutions, L=India, ST=Rajasthan, C=IN`,
   serial `0x9d86c6e8a5abb0ad`, valid 2026-10-04 → 2054-02-19,
   SHA-256 `86:D4:21:7F:86:E4:0A:B2:58:46:04:C5:6D:C3:6A:FB:54:DF:83:5D:38:2A:A4:FC:65:07:40:C6:00:1D:E0:F5`
   — exactly the permanent Codeair release signing key. Only CI holds it.
7. **Commit content:** `d139c1ea` is docs-only (one file,
   `docs/phase5-part2-run-log-2026-11-13.md`, 184 insertions) on top of
   `629ed5f2` (Phase 5 slice 4: offline-first editor state polish). The
   APK therefore contains all Phase 5 code: notifications (8afaafa2),
   oneTimeApprovals fix (33db1027), WorkManager SessionWatchdogWorker
   (a4386931), voice commands (d99e92a3), offline polish (629ed5f2).
   1406 tests passing, CI green (run #1174).

## Not delivered / still unproven

- **Offline variant not uploaded:** `app-offline-release.apk`,
  1,003,683,626 bytes, SHA-256
  `89178fd66c9530795ac9027c99b288e49dca188a8847f597d5439251ca73df19`,
  same build (same release, same manifest). Not uploaded because it is a
  ~1 GB download on the user's slow connection; it stays on the GitHub
  release v3.5.18 if he asks for it.
- **On-device install + run:** unproven by this agent (no Android device
  here). The user checks the app on his own phone and records the demo
  video himself after that.
- **Version bump:** none made. The app stays v3.5.18 per his order (no
  version bump until all 5 phases complete — Phase 5 is complete, the
  single bump is his call).
