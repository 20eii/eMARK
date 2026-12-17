# LMC Studio Dashboard

The native dashboard is presentation-only and reads live eMARK state.

## Sections

- Studio Filter: displays the active `CameraFilterConfig` values and opens the existing filter editor.
- XML Import: displays the latest `LmcImportResult` counters and invokes the existing XML document picker.
- Camera2 Diagnostics: displays the current Camera2 diagnostic state supplied by the camera runtime.
- Zoom Dial: displays the current zoom ratio and the device-reported minimum and maximum zoom values.

## Data integrity

Do not add sample camera IDs, fabricated diagnostics, hardcoded import counts, simulated captures, or local-only zoom controls. All actions must continue to call the existing eMARK workflows. This dashboard does not replace camera, filter, XML parsing, or media persistence implementations.
