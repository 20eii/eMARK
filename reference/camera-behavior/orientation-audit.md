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
