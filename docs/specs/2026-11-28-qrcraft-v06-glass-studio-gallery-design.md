# QRCraft v0.6 — Glass Studio & My QR Gallery Design

## Goal
Upgrade QRCraft's visual system to a balanced glassmorphism treatment inspired by the supplied QRCraft app icon, and add a private on-device gallery for generated QR designs.

## Product experience
- Three primary destinations: Home, Create, and Gallery.
- Home provides a branded entry point, quick create action, scan action, and a small recent-design preview.
- Create retains the existing URL, text, Wi-Fi, and contact formats, validation, QR customisation, preview, PNG export, and Android share sheet.
- Gallery lists locally saved QR designs with thumbnail, title, QR type, and saved date. Search filters by title/type/content; rename and delete are supported. Opening an item restores its content and visual settings so it can be regenerated, exported, or shared.
- Saving to the gallery is an explicit user action; generation alone does not silently save personal content.

## Visual direction
- Balanced Glass: deep near-black/navy base, restrained violet-to-electric-blue-to-magenta gradients sampled to harmonize with the supplied icon, translucent dark glass surfaces, subtle light borders, soft elevation, rounded geometry, and clear typography.
- Preserve readable contrast and touch targets. Avoid excessive glow and decorative blur that harms legibility.
- Use gradient treatment for brand moments and primary actions; keep form fields and QR preview high-contrast and practical.
- Responsive Compose layouts must avoid narrow chips, clipping, horizontal overflow, and vertically wrapped option labels on phone widths.

## Architecture and storage
- Keep Kotlin + Jetpack Compose and the existing single-activity architecture.
- Add a small gallery repository with a clear model and CRUD operations.
- Store QR PNG files in app-private internal storage under a dedicated gallery directory.
- Store metadata locally (SharedPreferences with org.json, unless an existing serialization dependency is already available). Metadata includes stable ID, title, QR type, original input fields/payload, palette, module style, export size, logo flag, image filename, and creation/update timestamps.
- Never store Wi-Fi passwords in gallery metadata. Wi-Fi QR entries store the generated payload only if explicitly saved; because it contains the network password, show a clear warning before saving a Wi-Fi QR. Prefer defaulting Wi-Fi entries to unsaved and requiring confirmation.
- Deleting a gallery item removes both metadata and its image. Handle missing/corrupt image files gracefully.
- No backend, account, cloud sync, analytics, or network dependency.

## UI composition
- Introduce a reusable glass panel/gradient surface treatment and shared spacing/shape tokens.
- Add bottom navigation for Home, Create, and Gallery while retaining scanner as a dedicated full-screen flow.
- Gallery empty state explains that designs are saved only on this device.
- Provide clear feedback for save, rename, delete, missing files, and storage failures. Confirm destructive deletion.

## Quality and tests
- Unit-test gallery metadata serialization/deserialization, CRUD behavior, filename safety, and Wi-Fi sensitive-data confirmation rules.
- Keep existing QR validation and appearance tests passing.
- Run assembleDebug and testDebugUnitTest in GitHub Actions.
- Verify small-screen layout, state restoration when opening gallery entries, and share/export from restored entries.

## Non-goals
- No cloud backup or sync.
- No public web gallery.
- No additional QR formats in this milestone.
- No paid tier, ads, or account system.
