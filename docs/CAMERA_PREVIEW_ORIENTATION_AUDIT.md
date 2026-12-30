# eMARK Camera Preview Orientation Audit

Date: 2026-12-30
Branch: `release/release-configuration`

## Scope audited
- `MainActivity.kt`: OrientationEventListener, target rotation updates, Preview/UseCaseGroup binding, ViewPort, PreviewView surface provider, frame sizing, clipping and debug diagnostics.
- `CameraPreviewGeometry.kt`: orientation bucket, Surface rotation mapping, control rotation, oriented aspect ratio and frame fitting.
- CameraX dependency alignment: CameraX 1.7.0 across camera-core, camera-view, camera2, lifecycle and extensions.
- Manifest: portrait-locked Activity with orientation config changes handled without Activity recreation.

## Findings
1. The physical orientation buckets are correct: 0/180 remain portrait; 90/270 are landscape.
2. The mapping from OrientationEventListener buckets to Surface rotation is correct for a portrait-locked Activity:
   - sensor bucket 90 (raw orientation 45..134) -> ROTATION_270
   - sensor bucket 270 (raw orientation 225..314) -> ROTATION_90
   This matches the official PreviewView custom-rotation guidance.
3. `PreviewView.ImplementationMode.COMPATIBLE` is required for non-display target rotation and remains enabled.
4. Device tests show the PreviewView's settled dimensions match the requested 4:3 landscape / 3:4 portrait frame, and CameraX reports camera transform information. Frame geometry is not the remaining issue.
5. The previous custom SurfaceProvider wrapper added an app-owned transformation-info listener before forwarding the request to PreviewView. That listener was not proven to be the visual root cause, but it was redundant and obscured ownership of the SurfaceRequest transformation lifecycle. It has been removed so PreviewView receives and manages its own requests directly.
6. The rounded clipping A/B experiment made no visible difference. The temporary debug-only clipping bypass has been removed; rounded clipping is now consistent in debug and release.
7. Temporary sensor, texture-matrix and layout diagnostic overlays/state have been removed.

## Applied changes
- Use PreviewView's own SurfaceProvider directly, leaving SurfaceRequest transformation callbacks and TextureView correction entirely under PreviewView.
- Keep `COMPATIBLE`, `FILL_CENTER`, custom target rotation, ViewPort, and portrait-anchored controls.
- Restore the same rounded Preview clipping in debug and release.
- Remove temporary diagnostics.

## Protected behavior
No changes were made to ImageCapture output processing, video recording orientation, EXIF handling, watermark rendering, control rotation mapping, or saved-media orientation.

## Validation still required
A successful CI build validates compilation only. Physical device testing must confirm the live preview appearance in portrait, landscape-right and landscape-left. This integration cleanup is a controlled correction, not proof that the visual root cause is solved. If the visual orientation remains unchanged, inspect the actual displayed frame after this change before introducing any manual second rotation; a second rotation risks sideways imagery and double-transforming CameraX output.
