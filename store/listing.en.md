# PixelLens · PICO Store Listing (English)

> Copy each section into the store form. Character limits are noted in parentheses.

## App name (≤ 50 characters)

PixelLens

## One-line intro (≤ 180 characters)

A VR display test toolkit for PICO: 36 checks across solid colors, gray levels, uniformity, motion and stereo, so every frame of your headset is seen clearly.

## Version notes (≤ 8000 characters)

0.1.0 · First public release

- 36 display checks covering basic patterns, color and brightness, defects and uniformity, motion, and VR-specific behavior.
- A report that records pass, issue or skipped per check, down to the individual frame.
- Four ways to operate: controller, hand drag, look down for the toolbar, or the on-panel buttons.
- Controller: thumbstick left/right to change frames, A for next, X to mark an issue, B/Y to go back.
- Chinese and English UI, following the system language.
- Static-image protection: retention warning plus a 30-second idle timeout that stops the run and returns to the menu.
- Fully on-device: no account, no network requests, no stored data.

## Full description (≤ 8000 characters)

PixelLens is a display test bench that lives inside your headset.

Spec sheets don't tell you about dead pixels, color casts, uneven brightness, motion blur or differences between the two eyes. Those only show up when the whole panel is lit and every frame is inspected in order. PixelLens turns that into a guided run: 36 checks in six groups, each made of a few static or moving frames. Advance one frame at a time, mark anything suspicious, and get a report at the end.

What it covers

· Basics: solid color cycle, pixel locator, gray steps, single gray levels, gradients, checkerboard, sharpness, text clarity, full-field check.
· Color and brightness: banding and dithering, gamma, black and white clipping, white balance consistency, brightness ladder, saturation.
· Defects and uniformity: gray-field uniformity, solid-color uniformity, low-light gray sweep, image retention and burn-in, surface defects.
· Motion: motion blur, afterimage, flicker (PWM), moving text.
· VR-specific: single-eye mask, binocular alignment, eye brightness match, eye white balance match.

Controls

Use a controller, your hands, or your gaze. Thumbstick left/right steps through frames, A goes to the next frame, X marks an issue, B/Y goes back. Without a controller, drag left or right on the panel to change frames, or look down to bring up the toolbar. Every action also has a button, so no single input method is required.

Report and safety

Each check ends as pass, issue or skipped, and issues are recorded per frame. A static image left on screen for too long can cause retention, so PixelLens warns on the menu and stops automatically after 30 seconds without input, returning to the menu. If it stays idle there, the app exits and gives the display back to the system.

Privacy

Everything runs locally. Results exist only for the current run and are cleared when the app closes; there is no account, no network request and no persistent data.

Languages and compatibility

Chinese and English, following the system language. Built with PICO Spatial SDK for PICO OS 6, using the full field of view of PICO headsets.
