# QRCraft

**An offline-first QR code studio for Android.**

Create, customize, save and share QR codes without an account or cloud service. QRCraft is being built with Kotlin, Jetpack Compose and on-device storage.

## Product goals

- Generate QR codes for URLs, text, Wi-Fi, contacts, email, phone numbers and SMS.
- Customize QR foreground/background colour presets and module shapes (square, rounded and dots).
- Optionally add the QRCraft mark using high error correction.
- Export at 640, 1024 or 1600 pixels.
- Export QR codes as PNG images using Android's system file picker.
- Share QR images with other apps through Android's share sheet.
- Save, search, rename, restore and delete QR designs in a private on-device gallery.
- Keep a local scan history.
- Scan QR codes using the device camera.
- Work offline for core generation, history and export features.

## Architecture

- Native Android application
- Kotlin + Jetpack Compose
- ZXing Core for offline QR generation
- SharedPreferences for local scan history
- CameraX + bundled ML Kit barcode model for offline QR scanning
- No backend, account system, cloud database or mandatory network access

## Build

The Android project lives in `android/`. A local Android SDK and JDK 17 are required.

```bash
cd android
gradle assembleDebug
```

The GitHub Actions workflow builds the debug APK on pushes and pull requests.

## Development status

QRCraft v0.7 adds email, phone and SMS QR generation with validated recipient details to the v0.6 feature set. QRCraft v0.7 includes offline URL, text, Wi-Fi and vCard contact QR generation; input validation; CameraX scanning; flashlight control; local scan history; PNG export and image sharing. The interface uses a pearl-white frosted-glass visual system with soft lavender/blue ambient gradients, translucent panels, thin white borders, restrained orange actions and floating Home/Create/Gallery navigation. QR styling includes four contrast-checked palettes, square/rounded/dot modules, optional centre logo, and 640/1024/1600-pixel export. My QR Gallery stores PNGs and design metadata in app-private storage, supports search, rename, delete and restore, and has no cloud dependency. Saving a Wi-Fi QR requires a confirmation because its QR payload contains the network password; the password is not stored in a separate metadata field. Supplied brand logo, app icon and starting-screen artwork are bundled during the Gradle build. Release signing remains a future milestone.

## Privacy

QR content is processed on-device. Avoid generating QR codes containing sensitive information unless you understand that anyone who scans the code can read its contents.

## License

MIT. See [LICENSE](LICENSE).
