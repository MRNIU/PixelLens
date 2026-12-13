# PixelLens · PICO Store Listing (English)

> Copy each section into the store form. Character limits are noted in parentheses.

## App name (≤ 50 characters)

PixelLens

## One-line intro (≤ 60 characters)

Dozens of display checks for your PICO headset.

## Version notes (≤ 8000 characters)

1.0.0 · First public release

- Dozens of display checks covering basic patterns, color and brightness, defects and uniformity, motion, and VR-specific behavior.
- A report that records pass, issue or skipped per check, down to the individual frame, with optional observation notes.
- Four ways to operate: controller, hand drag, look down for the toolbar, or the on-panel buttons.
- Controller: thumbstick left/right to change frames, A for next, X to mark an issue, B/Y to go back.
- Chinese and English UI, following the system language.
- Static-image protection: retention warning plus a 30-second idle timeout that stops the run and returns to the menu.
- Fully on-device: no account, no network requests, no stored data.

## Full description (≤ 8000 characters)

PixelLens is a display test bench that lives inside your headset.

Spec sheets don't tell you about dead pixels, color casts, uneven brightness, motion blur or differences between the two eyes. Those only show up when the whole panel is lit and every frame is inspected in order. PixelLens turns that into a guided run: dozens of checks in six groups, each made of a few static or moving frames. Advance one frame at a time, mark anything suspicious, and get a report at the end.

What it covers

· Basics: solid color cycle, pixel locator, gray steps, single gray levels, gradients, checkerboard, sharpness, text clarity, full-field check.
· Color and brightness: banding and dithering, gamma, black and white clipping, white balance consistency, brightness ladder, saturation. Compare a smooth ramp with 64 known steps side by side, or match solid grays to fine black-and-white stripes.
· Defects and uniformity: gray-field uniformity, solid-color uniformity, low-light gray sweep, image retention and burn-in, surface defects, local dimming zones.
· Motion: motion blur, afterimage, flicker (PWM), moving text, app frame rate and frame interval jitter. Moving targets travel within the dynamic panel.
· VR-specific: single-eye mask, binocular alignment, eye brightness and white balance match, chromatic aberration, distortion, sweet spot, field-of-view boundary, screen door effect, fusion and IPD fit. Single-eye white fields fill the view. Fusion and IPD checks use central targets.

Controls

Use a controller, your hands, or your gaze. Thumbstick left/right steps through frames, A goes to the next frame, X marks an issue, B/Y goes back. The toolbar hides when you enter a check or change frames. Without a controller, drag left or right on the panel to change frames, or look down to bring up the toolbar. Every action also has a button, so no single input method is required.

Report and safety

Each check ends as pass, issue or skipped, and issues are recorded per frame. Individual checks accumulate until the app closes. Retesting replaces that result. Add notes, review the recorded time and system display mode, and scroll to capture longer reports. A static image left on screen for too long can cause retention, so PixelLens warns on the menu and stops automatically after 30 seconds without input, returning to the menu. If it stays idle there, the app exits and gives the display back to the system.

Privacy

Everything runs locally. Results exist only for the current run and are cleared when the app closes; there is no account, no network request and no persistent data.

Languages and compatibility

Chinese and English, following the system language. Built with PICO Spatial SDK for PICO OS 6, tested on PICO Space Pro.
