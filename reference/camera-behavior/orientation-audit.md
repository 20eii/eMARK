# eMARK camera orientation audit

Baseline: release/release-configuration, commit 3393a48a53d3a217eac507b3525f7a6f22592ef5.

## Findings

- The Activity is intentionally portrait-locked in AndroidManifest.xml.
- Device orientation is normalized into physical quadrants and mapped to CameraX surface rotations for photo/video output.
- The Preview use case correctly needs the physical targetRotation so CameraX/PreviewView can transform the sensor buffer into the requested landscape orientation. The bug was the additional Compose graphicsLayer rotation applied to PreviewView after CameraX had already transformed it.
- The visible preview frame is sized directly from the selected aspect ratio; in physical landscape, PreviewView fills that landscape-sized frame without an extra Compose rotation.
- Focus and AE/AF points are converted from overlay coordinates into PreviewView-local coordinates using Compose LayoutCoordinates. Keep this transform-based mapping; do not replace it with hard-coded 90/270 coordinate swaps.
- The video watermark is authored in display coordinates and its bitmap must not be pre-rotated a second time. Preserve the existing Media3 orientation policy.
- Touch arbitration, pinch zoom, swipe ownership, and focus lifecycle are independent of sensor rotation and should remain unchanged.

## Implemented policy

1. Keep CameraX Preview, ImageCapture, VideoCapture, and ViewPort on the same physical targetRotation so CameraX crop and output orientation remain coherent.
2. The outer Compose preview frame already switches to landscape dimensions when the device is physically landscape. PreviewView, its border, and grid must fill that frame directly; do not apply a second graphicsLayer rotation to PreviewView.
3. Continue rotating only the camera controls' icon/label contents. Do not rotate the parent Activity, preview container, or watermark UI.
4. Preserve transform-based focus mapping: Compose LayoutCoordinates maps the portrait UI overlay point into the actual PreviewView bounds, and CameraX meteringPointFactory maps that into sensor space.
5. Preserve the display-oriented watermark pipeline; it remains anchored to the visible preview frame and saved output metadata handles the recording orientation.

## Verification required

- Run unit tests and Android debug build on the release branch.
- On the target phone, verify physical 0°, 90° right, 180°, and 270° left.
- Confirm live preview image orientation, 3:4 / 9:16 / 1:1 / FULL framing, tap focus and AE/AF points, photo EXIF, video playback orientation, and watermark placement with and without watermark enabled.
- CI success verifies compilation/tests only. Real-device camera HAL behavior still requires device validation.


## Follow-up: runtime transform diagnostics

- Do not use PreviewView's package-private `PreviewTransformation.getSensorToViewTransform()`; it is not a public app API.
- The debug build now displays the actual `SurfaceRequest.TransformationInfo` delivered to PreviewView: raw OrientationEventListener angle, normalized quadrant, selected target rotation, display rotation, PreviewView dimensions, stream resolution, CameraX rotation degrees, crop rectangle, camera-transform flag, and mirroring flag.
- The Preview surface provider remains delegated to PreviewView's own `surfaceProvider`; the diagnostic listener observes metadata only and does not modify the buffer or its transform.
- The readout is guarded by `BuildConfig.DEBUG`, so it is absent from release builds.
- Next device check: compare the readout at physical 0°, 90° right, 180°, and 270° left. If target/display/rotation metadata are correct but the preview remains portrait, inspect the TextureView transform path and actual PreviewView frame dimensions before changing sensor mapping.


## Follow-up: full-screen device evidence and viewport alignment (2026-12-30)

The user supplied one full-screen capture showing the live camera UI at three physical orientations:

| Physical orientation | Raw sensor | CameraX target | PreviewView | Stream | rotationDegrees |
|---|---:|---:|---:|---:|---:|
| Upright | 0° | ROTATION_0 | 706×941 | 960×720 | 90° |
| Turned right | 89° | ROTATION_270 | 706×529 | 960×720 | 180° |
| Turned left | 270° | ROTATION_90 | 706×529 | 960×720 | 0° |

- The 90° right and 270° left screenshots show the preview frame switching to landscape dimensions while controls remain anchored in the portrait UI; their labels/icons rotate independently.
- All three Surface rotations match CameraX's documented OrientationEventListener mapping for an Activity locked to portrait.
- `hasCameraTransform=true` and `mirrored=false` in all three samples. `rotationDegrees` is CameraX transformation metadata, not an instruction to apply a second Compose rotation to PreviewView.
- Do not rotate PreviewView manually based only on `rotationDegrees`. PreviewView in `COMPATIBLE` mode is responsible for the remaining texture transformation.
- ViewPort alignment now prefers `PreviewView.getViewPort(targetRotation)` when the measured PreviewView bounds match the intended target ratio. During the Compose frame-size animation, it falls back to the explicit target-ratio ViewPort so a temporary old-orientation measurement cannot be bound.
- CameraX is moved from 1.4.1 to 1.5.3. The 1.5.1 release notes include a fix for target-rotation information being lost when ImageCapture/VideoCapture use cases are recreated, which is directly relevant to this app's orientation-driven rebinding. This does not by itself certify on-device preview orientation; physical-device validation is still required.

## Next verification

- Confirm the visual preview against a scene with clear horizontal and vertical reference lines at 0°, 90° right, and 270° left.
- Confirm the preview remains correctly framed during rotation transitions, not only after the frame animation settles.
- Recheck photo EXIF and video playback orientation after the CameraX update.
