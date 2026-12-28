# Build status

The Android project source and GitHub Actions workflow are committed on the default branch.

Workflow: [Build Android APK](.github/workflows/build-apk.yml)

Open the repository Actions tab to inspect the build. A successful run uploads the debug APK as the `gate-access-debug-apk` artifact.

This first version only scans NFC tags supported by the phone. It does not read 125 kHz RFID fobs or operate the gate until a compatible, authorized controller integration is configured.
