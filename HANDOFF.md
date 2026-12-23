# MENING OMBORIM — HANDOFF

## Completed

- Compose project foundation, offline manifest, and database-backed dashboard.
- Product/employee CRUD and search; employee archiving.
- Quantity stock and individual equipment issue/return flows.
- Asset inventory IDs, internal serials, QR values, Code 128 barcodes, and private label files.
- CameraX scanner using the bundled offline ML Kit barcode model and camera photo capture.
- Issue evidence capture, face-photo consent, and drawn PNG signatures saved in app-private storage.
- Room v2 migration for evidence fields and audit hash fields.
- SHA-256 chained audit events, verification screen, and no audit update/delete DAO operations.
- Gradle Wrapper and GitHub Actions JDK 17/API 35 APK workflow.
- No app-declared `INTERNET` permission.

## Current local verification limitation

The local environment has JDK 17 and Android SDK Platform 23 only. Gradle
distribution download failed certificate validation and the Google SDK host
could not resolve. Therefore no Android build, emulator test, or physical
camera test could run locally. GitHub Actions is configured to install API 35
and build the debug APK.

Static checks covered Gradle/XML configuration, offline permissions, Kotlin
block structure, SQLite migration/default behavior, and duplicate identifier
rejection. These do not substitute for an Android compile or device test.

## Remaining implementation stages

1. Test scan and evidence capture on a physical device.
2. Add return-time evidence photo capture and asset editing/label sharing.
3. PDF, CSV, and XLSX export.
4. Inventory sessions and reports.
5. ZIP backup/restore.
6. PIN and biometric lock.
7. App icons and database instrumentation tests.

Audit hashes are tamper-evident, not immutable against an attacker who can
edit or replace the SQLite file. The app exposes no audit update/delete DAO
operations; external anchoring and database encryption remain future work.
