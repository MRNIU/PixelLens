# PixelLens · Privacy Policy

Effective date: December 13, 2026

PixelLens is a display test tool that runs entirely on the device. This page describes what the
app can and cannot access.

## What we collect

Nothing.

The app does not collect, store or transmit any personal information, and does not request network
access. The APK declares no `uses-permission` entries at all, so the app is unable to make a
network request even at the operating-system level.

## What the app reads on the device

- **Input state**: controller buttons and thumbstick, hand joints, head orientation and gaze. These
  are used only to advance test frames during the current run, consumed in memory and never
  written to disk.
- **Device model**: shown in the result report so the report says which headset was tested. It
  stays on screen; nothing is written to a file or sent anywhere.

## What the app writes

Nothing.

- No files, no SharedPreferences or DataStore, no database.
- `android:allowBackup="false"` keeps system backup from carrying anything off, which is moot
  because there is nothing to carry.
- Test results exist only in memory and are cleared when the app exits.

## Permissions

None. The app declares no camera, microphone, storage, location, contacts or network permission.

## Third-party services

No SDKs, no analytics, no ads, no crash reporting. The app connects to no server.

## Children

The app is not directed at children and collects no age or identity information.

## Changes

If this policy changes with a release, both this repository and the store listing are updated
together, along with the effective date above.

## Contact

Questions and feedback are welcome through GitHub Issues:

<https://github.com/MRNIU/PixelLens/issues>
