# PixelLens · Privacy Policy

Effective date: December 15, 2026

**NZHNB is the developer, publisher and operator of PixelLens (PixelLens 像素镜).**
This policy explains how NZHNB (“we”) handles information when you use PixelLens
(package name `com.mrniu.pixellens`).

## What we collect

PixelLens runs locally on your headset without an account. We do not collect or receive
your personal information through the app.

## What the app reads on the device

- **Controls.** PixelLens uses controller buttons, thumbstick input, head orientation and system
  events from hand and gaze interactions to change frames, show the toolbar, select checks and mark issues.
- **Device and display information.** The report shows your headset's manufacturer and model,
  along with the current display resolution and refresh rate when the system provides them.
- **Test records.** PixelLens builds your report from check results, marked frames, timestamps,
  reasons for ending a check early and any observation notes you choose to enter.

## Where information is stored and how long it is kept

PixelLens processes this information only in memory on your headset. Test records and notes
are cleared when the app process ends. Starting a full run clears the previous report.
Repeating a single check replaces its result. The app does not write this information to files
or databases, upload it to a server or include it in system backups.

If you take a system screenshot, it may include any test records and notes visible on screen.
The headset's operating system saves and manages screenshots. You can delete them in the system gallery.

## Permissions

The only permission the APK declares and requests is the app-specific AndroidX permission
`com.mrniu.pixellens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. It protects dynamically
registered broadcast receivers. Its `signature` protection level means only apps with a matching
signature can receive the permission. PixelLens does not request network access
(`android.permission.INTERNET`) or sensitive permissions for the camera, microphone, storage,
location or contacts.

## Third-party services

The app uses no analytics, advertising or crash reporting services and connects to no server.

## Children

The app is not directed at children and collects no age or identity information.

## Changes

If this policy changes with a release, both this repository and the store listing are updated
together, along with the effective date above.

## Contact

For privacy questions, email NZHNB, the developer and publisher of PixelLens, at <zhihong@nzhnb.com>.
You can also send general product feedback through [GitHub Issues](https://github.com/MRNIU/PixelLens/issues).
