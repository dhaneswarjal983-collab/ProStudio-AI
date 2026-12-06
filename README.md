# Lumen Photo Studio

An original Android photo-editing app built with Kotlin and Jetpack Compose. Lightroom Android research is used as a product-requirements reference only; this project does not use Adobe source code, branding, or proprietary assets.

## Current implementation

The feature branch currently includes:

- Home, Library, Editor, Projects, Looks, and Profile screens
- Android system photo picker and persisted editing-session/project state
- Non-destructive adjustment state with undo, redo, reset, and before/after comparison
- Light controls: exposure, contrast, highlights, shadows, whites, blacks, and tone controls
- Color controls: temperature, tint, saturation, vibrance, and an eight-range HSL color mixer
- Effects: clarity-style adjustment, dehaze-style adjustment, vignette, grain, sharpening, and noise reduction
- Tone curve controls, RGB/luminance histograms, clipping indicators, and sampled white-balance adjustment
- Crop ratios, positioning, rotation, straighten, flip, and horizontal/vertical perspective correction
- Linear, radial, and brush-based exposure masks
- Basic clone-style spot repair; this is not an AI content-aware healing engine
- Built-in Looks and user-saved custom Looks
- Image information and available EXIF camera details
- JPEG, PNG, and WebP export, output sizing, optional text watermark, safe camera metadata copy for JPEG, and batch export
- Native Android image-decoder bridge for a DNG import attempt on Android 11/API 30 and newer, with other decoder paths as fallbacks

## Important capability boundaries

This is an actively developed project, not a complete Lightroom replacement. A successful CI build verifies compilation and APK packaging, not full device behavior or parity with Lightroom.

- DNG import has a native platform-decoder path, but representative DNG files and real-device results have not yet been verified. Decoding to a bitmap is not equivalent to a full RAW development pipeline; sensor-linear data and Lightroom-level RAW controls are not claimed.
- Spot repair is a basic clone-style approximation, not advanced content-aware or AI healing.
- Brush, gradient, and radial masks are implemented as local adjustment workflows; their quality and performance need physical-device validation.
- Advanced lens profiles, full point-curve editing, HDR output workflows, AI/generative tools, video editing, cloud sync, and a Lightroom-scale catalog are not claimed as complete.
- Device compatibility, memory behavior on large images, export fidelity, EXIF behavior, and editing quality require physical Android testing.

## Build

Open with Android Studio or run:

`gradle :app:assembleDebug`

Package: `com.dhanesh.prostudiopro`

The GitHub Actions workflow builds a debug APK on the development branch. Debug artifacts are not production-signed release APKs.
