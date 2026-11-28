# QRCraft

**An offline-first QR code studio for Android.**

Create, customize, save and share QR codes without an account or cloud service. QRCraft is being built with Kotlin, Jetpack Compose and on-device storage.

## Product goals

- Generate QR codes for URLs, text, Wi-Fi, contacts, email, phone numbers and SMS.
- Customize foreground and background colours.
- Export QR codes as PNG images using Android's system file picker.
- Share QR images with other apps through Android's share sheet.
- Keep a local generation history.
- Scan QR codes using the device camera.
- Work offline for core generation, history and export features.

## Architecture

- Native Android application
- Kotlin + Jetpack Compose
- ZXing Core for offline QR generation
- Room for local history (planned)
- CameraX + on-device decoding for scanning (planned)
- No backend, account system, cloud database or mandatory network access

## Build

The Android project lives in `android/`. A local Android SDK and JDK 17 are required.

```bash
cd android
gradle assembleDebug
```

The GitHub Actions workflow builds the debug APK on pushes and pull requests.

## Development status

The project currently includes offline URL, text, Wi-Fi and vCard contact QR generation, PNG export and image sharing. The camera-based QR scanner uses CameraX and the bundled on-device ML Kit barcode model. It supports flashlight control, copying scan results, opening detected HTTP(S) links, and a local recent-scan history. Advanced styling and release signing remain future milestones.

## Privacy

QR content is processed on-device. Avoid generating QR codes containing sensitive information unless you understand that anyone who scans the code can read its contents.

## License

MIT. See [LICENSE](LICENSE).
