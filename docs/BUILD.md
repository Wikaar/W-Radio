# Build Wikar Radio

GitHub Actions runs the Android debug build on every push to main and on pull requests.

To build locally, install JDK 17 and Gradle 8.9, then run:

```bash
gradle :app:assembleDebug
```

The APK is uploaded as the `wikar-radio-debug` workflow artifact.
