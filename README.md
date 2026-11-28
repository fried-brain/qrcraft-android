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
- Keep a local generation history.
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

QRCraft v0.5 includes offline URL, text, Wi-Fi and vCard contact QR generation; URL/contact/Wi-Fi/text validation; CameraX scanning; flashlight control; local scan history; PNG export and image sharing. QR styling includes four contrast-checked palettes, square/rounded/dot modules, optional centre logo, and 640/1024/1600-pixel export. Supplied brand logo, app icon and starting-screen artwork are copied from `Assets/` into generated Android resources during the Gradle build. Release signing remains a future milestone.

## Privacy

QR content is processed on-device. Avoid generating QR codes containing sensitive information unless you understand that anyone who scans the code can read its contents.

## License

MIT. See [LICENSE](LICENSE).
