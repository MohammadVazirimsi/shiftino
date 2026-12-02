# Shiftino — Deployment & CI/CD Specification

---

## Build Environment Requirements

| Tool | Version | Notes |
|---|---|---|
| **JDK** | Java 17 | JDK Temurin 17 |
| **Android SDK** | CompileSDK 37, MinSDK 26, TargetSDK 36 | Android 15 ready |
| **Gradle** | 8.13 | Wrapper configured |
| **Kotlin** | 2.0.21 | KSP Enabled |
| **macOS Runner** | macos-14 | GitHub Actions Cloud Build for iOS |

---

## Build Commands

### Android APK Build
```bash
./gradlew assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Unit Test Execution
```bash
./gradlew testDebugUnitTest
```

---

## GitHub Actions Workflow (`.github/workflows/ios.yml`)
- Runs on `ubuntu-latest` for Android APK compilation.
- Runs on `macos-14` for Kotlin Multiplatform iOS framework build and test execution.
- Uploads `Shiftino-Android-APK` as a downloadable GitHub Release Artifact.
