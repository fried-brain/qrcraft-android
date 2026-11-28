# QRCraft v0.6 Glass Studio and My QR Gallery Implementation Plan

> **For agentic workers:** Use the host's available task-by-task implementation workflow. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver QRCraft v0.6 with balanced icon-inspired glassmorphism, three-destination navigation, and a searchable private on-device QR gallery.

**Architecture:** Preserve the existing single-activity Kotlin/Compose app and QR generation pipeline. Add a small gallery model/repository that stores PNGs in app-private files and metadata in SharedPreferences JSON; Compose screens call this repository and restore saved designs into the existing generator state. Reuse the existing scanner, validation, PNG export, and FileProvider share flow.

**Tech Stack:** Kotlin, Android SDK 35, Jetpack Compose Material3, SharedPreferences, org.json, Android Bitmap/Canvas, JUnit 4, GitHub Actions.

## Global Constraints

- Balanced Glass visual system: deep near-black/navy base, restrained violet-to-electric-blue-to-magenta gradients inspired by the supplied app icon, translucent dark glass surfaces, subtle light borders, soft elevation, rounded geometry, and clear typography.
- Preserve readable contrast and touch targets. Avoid excessive glow and decorative blur that harms legibility.
- Use gradient treatment for brand moments and primary actions; keep form fields and QR preview high-contrast and practical.
- Responsive Compose layouts must avoid narrow chips, clipping, horizontal overflow, and vertically wrapped option labels on phone widths.
- Primary destinations: Home, Create, Gallery. Scanner remains a dedicated full-screen flow.
- Gallery stores QR PNGs in app-private internal storage and metadata locally. No backend, account, cloud sync, analytics, or network dependency.
- Metadata includes stable ID, title, QR type, original input fields/payload, palette, module style, export size, logo flag, image filename, and timestamps.
- Never persist Wi-Fi passwords in gallery metadata. Wi-Fi QR save requires explicit confirmation and stores the generated payload only when explicitly accepted.
- Deleting a gallery item removes both metadata and its image. Missing/corrupt images must not crash the app.
- Saving is explicit; generation alone does not silently save content.
- Keep existing URL, text, Wi-Fi, contact validation, scanner, export, and share behavior working.
- No cloud backup, additional QR formats, paid tier, ads, or account system in this milestone.

---

### Task 1: Local gallery data model and repository

**Files:**
- Create: `android/app/src/main/java/com/friedbrain/qrcraft/QrGallery.kt`
- Create: `android/app/src/test/java/com/friedbrain/qrcraft/QrGalleryTest.kt`

**Interfaces:**
- `QrGalleryEntry(id: String, title: String, type: String, payload: String, paletteIndex: Int, moduleStyle: String, exportSize: Int, includeLogo: Boolean, imageFileName: String, createdAt: Long, updatedAt: Long)`
- `QrGalleryRepository(context).list(): List<QrGalleryEntry>`
- `QrGalleryRepository.save(entry, bitmap): QrGalleryEntry`
- `QrGalleryRepository.rename(id, title): QrGalleryEntry?`
- `QrGalleryRepository.delete(id): Boolean`
- `QrGalleryRepository.loadBitmap(entry): Bitmap?`
- Wi-Fi payload save requires a separate explicit confirmation flag at the UI boundary; no password field exists in the persisted model.

- [ ] **Step 1: Add focused tests** for JSON round-trip, title rename, delete metadata and image, safe generated filenames, missing image, malformed metadata, and Wi-Fi metadata containing payload but no password property.
- [ ] **Step 2: Verify expected failures** with `cd android && gradle --no-daemon testDebugUnitTest`.
- [ ] **Step 3: Implement repository** using SharedPreferences + org.json and app-private `filesDir/qr_gallery`; write PNG before metadata, clean up partial writes on failure, ignore malformed individual entries, and delete image on successful metadata deletion.
- [ ] **Step 4: Verify focused tests** with `cd android && gradle --no-daemon testDebugUnitTest`.
- [ ] **Step 5: Run integration build** with `cd android && gradle --no-daemon assembleDebug`.
- [ ] **Step 6: Commit** the repository and tests as `feat: add private local QR gallery storage`.

### Task 2: Balanced Glass design system and navigation shell

**Files:**
- Create: `android/app/src/main/java/com/friedbrain/qrcraft/QrGlassTheme.kt`
- Modify: `android/app/src/main/java/com/friedbrain/qrcraft/MainActivity.kt`

**Interfaces:**
- `QrGlassTheme` owns palette, gradient brush, glass surface modifier/composable, and reusable primary/secondary action styling.
- `QrDestination` contains HOME, CREATE, GALLERY.
- Main screen owns selected destination; scanner overlays the shell and returns to the previous destination.

- [ ] **Step 1: Add focused tests** for palette contrast and destination labels/selection mapping.
- [ ] **Step 2: Verify expected failures** with `cd android && gradle --no-daemon testDebugUnitTest`.
- [ ] **Step 3: Implement theme and shell** with a dark gradient background, translucent cards, subtle gradient strokes, branded header, responsive bottom navigation, and separate Home/Create content. Keep scanner full-screen.
- [ ] **Step 4: Verify focused tests** and confirm no horizontal overflow in the colour preset, module style, and export quality controls by using weighted/wrapping rows.
- [ ] **Step 5: Run integration build** with `cd android && gradle --no-daemon assembleDebug`.
- [ ] **Step 6: Commit** as `feat: add balanced glass studio navigation`.

### Task 3: Gallery UI, save, restore, search, rename, delete

**Files:**
- Create: `android/app/src/main/java/com/friedbrain/qrcraft/QrGalleryScreen.kt`
- Modify: `android/app/src/main/java/com/friedbrain/qrcraft/MainActivity.kt`
- Modify: `android/app/src/test/java/com/friedbrain/qrcraft/QrGalleryTest.kt` (create in Task 1; extend here)

**Interfaces:**
- `QrGalleryScreen(entries, onOpen, onRename, onDelete)` displays saved designs and invokes explicit callbacks.
- Generator screen exposes a Save to Gallery action only when a valid generated bitmap and payload exist.
- Opening an entry restores type, input values/payload, palette, module style, export size, and logo setting into the existing Create screen.

- [ ] **Step 1: Add focused tests** for case-insensitive search, title/type/content matching, restoring settings, and Wi-Fi save confirmation requirement.
- [ ] **Step 2: Verify expected failures** with `cd android && gradle --no-daemon testDebugUnitTest`.
- [ ] **Step 3: Implement gallery UI** with thumbnail cards, empty state, search, rename dialog, delete confirmation, and error/success messages. Save QR content explicitly; for Wi-Fi show a confirmation warning that the QR payload contains the network password, and save only after confirmation.
- [ ] **Step 4: Verify focused tests** with `cd android && gradle --no-daemon testDebugUnitTest`.
- [ ] **Step 5: Run integration checks** with `cd android && gradle --no-daemon assembleDebug testDebugUnitTest`.
- [ ] **Step 6: Commit** as `feat: add searchable QR gallery and restore flow`.

### Task 4: Version, documentation, and CI verification

**Files:**
- Modify: `android/app/build.gradle.kts`
- Modify: `README.md`
- Existing: `.github/workflows/android-ci.yml`

**Interfaces:**
- App version advances to 0.6.0 / versionCode 6.
- README describes only implemented v0.6 features and local-storage privacy behavior.
- CI continues to run assembleDebug and testDebugUnitTest and uploads the debug APK.

- [ ] **Step 1: Add tests** for repository and gallery behavior if any regressions appeared during integration.
- [ ] **Step 2: Run full verification** with `cd android && gradle --no-daemon assembleDebug testDebugUnitTest`.
- [ ] **Step 3: Update version and README**, explicitly noting Wi-Fi gallery save confirmation and local-only storage.
- [ ] **Step 4: Verify CI** by pushing commits and checking both Gradle tasks pass and the `qrcraft-debug-apk` artifact is uploaded.
- [ ] **Step 5: Commit** as `release: prepare QRCraft v0.6`.

## Unresolved product decisions

- Gallery sort order: recommended default is newest saved first; user-facing sort controls are not in the approved scope.
- Rename policy: recommended non-empty trimmed title with a 40-character limit; confirm this if the product later needs a different title policy.
- Wi-Fi save: use an explicit warning dialog on every save; never silently persist the credential-bearing QR payload.
