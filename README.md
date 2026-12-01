# AURORA CAMERA – Phase 1

A native Kotlin Android camera starter project using CameraX.

## Current prototype features
- iPhone-inspired dark camera interface
- Camera permission request
- Live preview
- Front/back camera switching
- Photo capture saved to `Pictures/AuroraCamera`
- Basic zoom selector (device/lens range is checked)

## Build using cloud GitHub Actions
1. Create a GitHub repository and upload all project files.
2. Ensure `.github/workflows/build-apk.yml` is included.
3. Open the repository's **Actions** tab.
4. Select **Build AURORA CAMERA APK** and choose **Run workflow**.
5. When the run succeeds, open the run and download the `aurora-camera-debug-apk` artifact.
6. Extract the downloaded artifact ZIP to get `app-debug.apk`.
7. Transfer the APK to your Android phone and install it. Android may ask you to allow installs from the app used to open the APK.

## Notes
- This is an early prototype, not a finished premium camera.
- Flash, video recording, portrait processing, night processing, RAW and advanced manual controls are not implemented yet.
- Zoom buttons are clamped to the zoom range reported by the active camera. Actual optical lens switching is not guaranteed by this prototype.
- CameraX support and device-specific capabilities vary by Android device.
- Package name: `com.aurora.camera`
- Minimum Android API: 24

## Local build
Requires JDK 17, Android SDK platform 35, and Gradle 8.11.1:
`gradle assembleDebug`
