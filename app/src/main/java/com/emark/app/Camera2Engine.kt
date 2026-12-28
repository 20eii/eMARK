package com.emark.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.graphics.RectF
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.StreamConfigurationMap
import android.media.ImageReader
import android.media.MediaRecorder
import java.io.File
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Size
import android.view.Surface
import android.view.TextureView
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Native Camera2 owner for eMARK.
 *
 * The controller deliberately owns one CameraDevice/session. CameraX must not be
 * bound at the same time: Android does not permit two independent clients to
 * open the same physical camera concurrently.
 *
 * Preview orientation is driven by the physical device-orientation bucket, not
 * Activity/display rotation (eMARK keeps its Activity portrait-locked).
 */
internal class Camera2Engine(
    private val context: Context,
    private val textureView: TextureView,
    initialFront: Boolean = false,
    initialPhysicalOrientation: Int = 0,
    private val onStateChanged: (State, String?) -> Unit = { _, _ -> },
    private val onJpegCaptured: (ByteArray) -> Unit = {},
    private val requestedPhotoResolution: String = "",
    private val enableStillCapture: Boolean = true,
    private val onCameraInfo: (jpegSizes: List<Size>, minZoom: Float, maxZoom: Float, exposureRange: android.util.Range<Int>, recorderSizes: List<Size>, recorderFrameDurations: Map<Size, Long>, fpsRanges: List<android.util.Range<Int>>, stabilizationSupported: Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
) {
    internal enum class State { CLOSED, OPENING, PREVIEW, CAPTURING, ERROR }

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val closed = AtomicBoolean(false)
    private val closeCallbackLock = Any()
    private var closeCompleted = false
    private val closeCallbacks = mutableListOf<() -> Unit>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var workerThread: HandlerThread? = null
    private var worker: Handler? = null
    private var cameraDevice: CameraDevice? = null
    // Prevent duplicate openCamera() calls while the asynchronous onOpened callback is pending.
    private var cameraOpening: Boolean = false
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var previewSurface: Surface? = null
    private var previewRequest: CaptureRequest? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStarted = false
    private var recordingPreparing = false
    private val stillCapturePending = AtomicBoolean(false)
    // Reject delayed timeout/failure callbacks after a later shutter request takes ownership.
    private var stillCaptureGeneration: Long = 0L
    // Camera2 callbacks and ImageReader share the camera worker; pair JPEGs to the
    // exact capture by SENSOR_TIMESTAMP so a delayed frame cannot satisfy a newer shutter.
    private var expectedStillTimestamp: Long? = null
    private val waitingStillImages = LinkedHashMap<Long, ByteArray>()
    private var activeCameraId: String? = null
    // Invalidates asynchronous CameraDevice callbacks after every close/reopen.
    private var cameraGeneration: Long = 0L
    // Invalidates asynchronous capture-session callbacks when a newer session takes ownership.
    private var sessionGeneration: Long = 0L
    private var sensorOrientation = 90
    // Seed the requested lens/orientation before attach() opens the first device.
    // This avoids briefly opening the rear camera when the UI is already on selfie.
    private var lensFacing = if (initialFront) {
        CameraCharacteristics.LENS_FACING_FRONT
    } else {
        CameraCharacteristics.LENS_FACING_BACK
    }
    private var deviceOrientation = when (((initialPhysicalOrientation % 360) + 360) % 360) {
        in 45..134 -> 90
        in 135..224 -> 180
        in 225..314 -> 270
        else -> 0
    }
    @Volatile private var previewSize = Size(1280, 720)
    @Volatile private var diagnosticSensorOrientation = 90
    @Volatile private var diagnosticDeviceOrientation = 0
    @Volatile private var diagnosticRelativeRotation = 90
    private val textureUpdateCount = AtomicLong(0L)
    private val lastTextureUpdateElapsedMs = AtomicLong(0L)
    private val previewCaptureCount = AtomicLong(0L)
    private val lastPreviewFrameNumber = AtomicLong(-1L)
    private val lastPreviewSensorTimestampNs = AtomicLong(0L)
    private val lastPreviewCaptureElapsedMs = AtomicLong(0L)

    fun previewDiagnosticSnapshot(): String {
        val now = android.os.SystemClock.elapsedRealtime()
        val textureAt = lastTextureUpdateElapsedMs.get()
        val captureAt = lastPreviewCaptureElapsedMs.get()
        return buildString {
            append("buffer=${previewSize.width}x${previewSize.height}")
            append(" sensor=${diagnosticSensorOrientation}")
            append(" device=${diagnosticDeviceOrientation}")
            append(" relative=${diagnosticRelativeRotation}")
            append(" texture_updates=${textureUpdateCount.get()}")
            append(" texture_age_ms=${if (textureAt > 0L) now - textureAt else -1L}")
            append(" capture_frames=${previewCaptureCount.get()}")
            append(" last_frame=${lastPreviewFrameNumber.get()}")
            append(" sensor_timestamp_ns=${lastPreviewSensorTimestampNs.get()}")
            append(" capture_age_ms=${if (captureAt > 0L) now - captureAt else -1L}")
        }
    }

    private val previewCaptureCallback = object : CameraCaptureSession.CaptureCallback() {
        override fun onCaptureCompleted(
            session: CameraCaptureSession,
            request: CaptureRequest,
            result: android.hardware.camera2.TotalCaptureResult
        ) {
            previewCaptureCount.incrementAndGet()
            lastPreviewFrameNumber.set(result.frameNumber)
            lastPreviewSensorTimestampNs.set(result.get(android.hardware.camera2.CaptureResult.SENSOR_TIMESTAMP) ?: 0L)
            lastPreviewCaptureElapsedMs.set(android.os.SystemClock.elapsedRealtime())
        }
    }
    private var zoomCropRegion: android.graphics.Rect? = null
    private var flashMode: String = "AUTO"
    private var focusMeteringRegion: android.hardware.camera2.params.MeteringRectangle? = null
    private var exposureCompensation: Int = 0
    private var requestedVideoFps: Int = 30
    private var videoStabilizationEnabled: Boolean = false

    private val textureListener = object : TextureView.SurfaceTextureListener {
        override fun onSurfaceTextureAvailable(surface: android.graphics.SurfaceTexture, width: Int, height: Int) {
            open()
        }

        override fun onSurfaceTextureSizeChanged(surface: android.graphics.SurfaceTexture, width: Int, height: Int) {
            applyPreviewTransform(width, height)
        }

        override fun onSurfaceTextureDestroyed(surface: android.graphics.SurfaceTexture): Boolean {
            // Returning false keeps release responsibility with this engine. Returning true
            // would let TextureView release the texture as soon as this callback returns, while
            // Camera2 may still own a Surface backed by it. Tear down first, then release once.
            val handler = worker
            val cleanup = Runnable {
                closeCamera()
                runCatching { surface.release() }
            }
            if (handler == null || !handler.post(cleanup)) {
                cleanup.run()
            }
            return false
        }

        override fun onSurfaceTextureUpdated(surface: android.graphics.SurfaceTexture) {
            textureUpdateCount.incrementAndGet()
            lastTextureUpdateElapsedMs.set(android.os.SystemClock.elapsedRealtime())
        }
    }

    fun attach() {
        // close() is terminal for this engine instance. Reusing a closed instance can
        // race its queued worker teardown and let an old close callback kill a new camera.
        if (closed.get()) return
        startWorker()
        // Install the listener in both cases: an already-available TextureView still
        // needs size-change and destruction callbacks after the first camera open.
        textureView.surfaceTextureListener = textureListener
        if (textureView.isAvailable) open()
    }

    fun setPhysicalOrientation(degrees: Int) {
        val orientation = when (((degrees % 360) + 360) % 360) {
            in 45..134 -> 90
            in 135..224 -> 180
            in 225..314 -> 270
            else -> 0
        }
        // Camera2 state is owned by its worker. Do not publish orientation on the
        // Compose/UI thread while an in-flight capture or recording reads it.
        worker?.post {
            deviceOrientation = orientation
            diagnosticDeviceOrientation = orientation
            diagnosticRelativeRotation = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
                (sensorOrientation + orientation) % 360
            } else {
                (sensorOrientation - orientation + 360) % 360
            }
            applyPreviewTransform(textureView.width, textureView.height)
            updateRepeatingRequest()
        }
    }

    fun setZoomRatio(ratio: Float) {
        worker?.post {
            val id = activeCameraId ?: return@post
            val characteristics = runCatching { cameraManager.getCameraCharacteristics(id) }.getOrNull()
                ?: return@post
            val maxDigital = characteristics.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f
            val activeArray = characteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                ?: return@post
            val zoom = ratio.coerceIn(1f, maxDigital)
            val halfWidth = (activeArray.width() / (2f * zoom)).toInt()
            val halfHeight = (activeArray.height() / (2f * zoom)).toInt()
            val centerX = activeArray.centerX()
            val centerY = activeArray.centerY()
            zoomCropRegion = android.graphics.Rect(
                centerX - halfWidth, centerY - halfHeight,
                centerX + halfWidth, centerY + halfHeight
            )
            updateRepeatingRequest()
        }
    }

    /** OFF, AUTO, or ON. ON enables continuous torch in preview/video. */
    fun setFlashMode(mode: String) {
        val normalized = mode.uppercase().takeIf { it == "OFF" || it == "AUTO" || it == "ON" } ?: "AUTO"
        worker?.post {
            flashMode = normalized
            updateRepeatingRequest()
        }
    }

    /** Configure frame rate and optical/electronic video stabilization for the next recording. */
    fun setVideoOptions(fps: Int, stabilization: Boolean) {
        val normalizedFps = fps.coerceIn(15, 120)
        worker?.post {
            requestedVideoFps = normalizedFps
            videoStabilizationEnabled = stabilization
        }
    }

    /** Apply exposure compensation in the active camera's supported EV-step range. */
    fun setExposureCompensation(value: Int) {
        worker?.post {
            val id = activeCameraId ?: return@post
            val range = runCatching {
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
            }.getOrNull() ?: return@post
            exposureCompensation = value.coerceIn(range.lower, range.upper)
            updateRepeatingRequest()
        }
    }

    private fun hasFlash(characteristics: CameraCharacteristics?): Boolean =
        characteristics?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true

    private fun supportedAeMode(
        characteristics: CameraCharacteristics?,
        preferredMode: Int
    ): Int {
        val available = characteristics?.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES)
            ?: intArrayOf(CaptureRequest.CONTROL_AE_MODE_ON)
        return if (available.contains(preferredMode)) preferredMode
        else CaptureRequest.CONTROL_AE_MODE_ON
    }

    private fun supportedAfMode(
        characteristics: CameraCharacteristics,
        vararg preferredModes: Int
    ): Int {
        val available = characteristics.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
            ?: intArrayOf(CaptureRequest.CONTROL_AF_MODE_OFF)
        return preferredModes.firstOrNull { mode -> available.contains(mode) }
            ?: CaptureRequest.CONTROL_AF_MODE_OFF
    }

    /** Focus and meter at a normalized point inside the visible preview (0..1). */
    fun focusAt(x: Float, y: Float, viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val viewX = x.coerceIn(0f, 1f)
        val viewY = y.coerceIn(0f, 1f)
        // Read camera/session/orientation state only on the Camera2 worker. This keeps
        // focus mapping coherent with lens switches, physical rotation and zoom updates.
        worker?.post {
            val id = activeCameraId ?: return@post
            val characteristics = runCatching { cameraManager.getCameraCharacteristics(id) }.getOrNull()
                ?: return@post
            val active = characteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                ?: return@post
            val crop = zoomCropRegion ?: active
            // Camera2 may center-crop the requested sensor region again when its aspect
            // ratio differs from the configured preview stream. Map focus into that
            // effective stream-shaped sensor region, not the wider SCALER_CROP_REGION.
            val meteringCrop = android.graphics.Rect(crop)
            val streamAspect = previewSize.width.toFloat() / previewSize.height.toFloat()
            val cropAspect = crop.width().toFloat() / crop.height().toFloat()
            if (cropAspect > streamAspect) {
                val effectiveWidth = (crop.height() * streamAspect).toInt().coerceAtLeast(1)
                val centerX = crop.centerX()
                meteringCrop.left = centerX - effectiveWidth / 2
                meteringCrop.right = meteringCrop.left + effectiveWidth
            } else if (cropAspect < streamAspect) {
                val effectiveHeight = (crop.width() / streamAspect).toInt().coerceAtLeast(1)
                val centerY = crop.centerY()
                meteringCrop.top = centerY - effectiveHeight / 2
                meteringCrop.bottom = meteringCrop.top + effectiveHeight
            }
            // The preview uses a centered FILL crop; remove the portions outside the view
            // before inverse-mapping the rotated coordinates into the effective sensor crop.
            val relativeRotation = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
                (sensorOrientation + deviceOrientation) % 360
            } else {
                (sensorOrientation - deviceOrientation + 360) % 360
            }
            val swapsBufferAxes = relativeRotation == 90 || relativeRotation == 270
            val bufferWidth = if (swapsBufferAxes) previewSize.height else previewSize.width
            val bufferHeight = if (swapsBufferAxes) previewSize.width else previewSize.height
            val fillScale = maxOf(
                viewHeight.toFloat() / bufferHeight,
                viewWidth.toFloat() / bufferWidth
            )
            val visibleBufferWidth = (viewWidth / fillScale).coerceIn(0f, bufferWidth.toFloat())
            val visibleBufferHeight = (viewHeight / fillScale).coerceIn(0f, bufferHeight.toFloat())
            // CameraX PreviewView mirrors front-camera preview by default. The Camera2
            // TextureView does the same below, so undo that horizontal view-space mirror
            // before mapping a tap back into the unmirrored sensor coordinate system.
            val mappedViewX = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) 1f - viewX else viewX
            val bufferX = (
                (bufferWidth - visibleBufferWidth) / 2f + mappedViewX * visibleBufferWidth
            ) / bufferWidth
            val bufferY = (
                (bufferHeight - visibleBufferHeight) / 2f + viewY * visibleBufferHeight
            ) / bufferHeight
            val (sensorXRatio, sensorYRatio) = when (relativeRotation) {
                90 -> bufferY to (1f - bufferX)
                180 -> (1f - bufferX) to (1f - bufferY)
                270 -> (1f - bufferY) to bufferX
                else -> bufferX to bufferY
            }
            val sensorX = meteringCrop.left + (meteringCrop.width() * sensorXRatio).toInt()
            val sensorY = meteringCrop.top + (meteringCrop.height() * sensorYRatio).toInt()
            val halfW = (meteringCrop.width() * 0.06f).toInt().coerceAtLeast(1)
            val halfH = (meteringCrop.height() * 0.06f).toInt().coerceAtLeast(1)
            val rect = android.graphics.Rect(
                (sensorX - halfW).coerceAtLeast(meteringCrop.left),
                (sensorY - halfH).coerceAtLeast(meteringCrop.top),
                (sensorX + halfW).coerceAtMost(meteringCrop.right),
                (sensorY + halfH).coerceAtMost(meteringCrop.bottom)
            )
            focusMeteringRegion = android.hardware.camera2.params.MeteringRectangle(
                rect, android.hardware.camera2.params.MeteringRectangle.METERING_WEIGHT_MAX
            )
            val maxAfRegions = characteristics.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0
            val maxAeRegions = characteristics.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0
            val tapAfMode = supportedAfMode(
                characteristics,
                CaptureRequest.CONTROL_AF_MODE_AUTO,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
            )
            val device = cameraDevice ?: return@post
            val session = captureSession ?: return@post
            val surface = previewSurface ?: return@post
            try {
                val recording = recordingStarted
                val recorderSurface = if (recording) runCatching { mediaRecorder?.surface }.getOrNull() else null
                val requestAfMode = if (recording) supportedAfMode(
                    characteristics,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                    CaptureRequest.CONTROL_AF_MODE_AUTO
                ) else tapAfMode
                val request = device.createCaptureRequest(
                    if (recording) CameraDevice.TEMPLATE_RECORD else CameraDevice.TEMPLATE_PREVIEW
                ).apply {
                    addTarget(surface)
                    recorderSurface?.let { addTarget(it) }
                    set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                    set(CaptureRequest.CONTROL_AF_MODE, requestAfMode)
                    if (maxAfRegions > 0) {
                        set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(focusMeteringRegion!!))
                        if (requestAfMode != CaptureRequest.CONTROL_AF_MODE_OFF) {
                            set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START)
                        }
                    }
                    if (maxAeRegions > 0) {
                        set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(focusMeteringRegion!!))
                    }
                    set(CaptureRequest.CONTROL_AE_MODE, supportedAeMode(
                        characteristics,
                        if (flashMode == "AUTO" && lensFacing == CameraCharacteristics.LENS_FACING_BACK && hasFlash(characteristics))
                            CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH else CaptureRequest.CONTROL_AE_MODE_ON
                    ))
                    set(CaptureRequest.FLASH_MODE, if (flashMode == "ON" && lensFacing == CameraCharacteristics.LENS_FACING_BACK && hasFlash(characteristics))
                        CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF)
                    zoomCropRegion?.let { set(CaptureRequest.SCALER_CROP_REGION, it) }
                    set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, exposureCompensation)
                    if (recording) {
                        val fpsRanges = characteristics.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                        val fpsRange = fpsRanges?.filter { requestedVideoFps in it.lower..it.upper }
                            ?.minByOrNull { it.upper - it.lower }
                            ?: fpsRanges?.minByOrNull {
                                kotlin.math.abs(it.upper - requestedVideoFps) + kotlin.math.abs(it.lower - requestedVideoFps)
                            }
                        fpsRange?.let { set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, it) }
                        val stabilizationModes = characteristics.get(
                            CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
                        )
                        val stabilizationAvailable = stabilizationModes?.contains(
                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                        ) == true
                        set(
                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                            if (videoStabilizationEnabled && stabilizationAvailable)
                                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                            else CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                        )
                    }
                }.build()
                session.capture(request, object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: android.hardware.camera2.TotalCaptureResult
                    ) {
                        // A tap-focus capture can finish after a lens switch or session
                        // replacement. Never let its late callback rewrite the newer
                        // session's repeating request.
                        if (closed.get() || cameraDevice !== device || captureSession !== session) return
                        updateRepeatingRequest()
                    }
                }, worker)
            } catch (error: Exception) {
                emitState(State.ERROR, error.message ?: "Gagal mengatur fokus")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun open() {
        val handler = worker ?: return
        // SurfaceTexture callbacks arrive on the UI thread, while lens switching and
        // teardown are serialized on the Camera2 worker. Keep every open operation on
        // that same worker to prevent open/close racing during fast orientation/lens changes.
        if (Looper.myLooper() != handler.looper) {
            handler.post { open() }
            return
        }
        if (closed.get() || !textureView.isAvailable || cameraDevice != null || cameraOpening) return
        cameraOpening = true
        emitState(State.OPENING, null)
        try {
            val selected = chooseCamera() ?: throw IllegalStateException("Kamera tidak ditemukan")
            activeCameraId = selected.first
            sensorOrientation = selected.second.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            diagnosticSensorOrientation = sensorOrientation
            diagnosticDeviceOrientation = deviceOrientation
            lensFacing = selected.second.get(CameraCharacteristics.LENS_FACING) ?: CameraCharacteristics.LENS_FACING_BACK
            val maxDigitalZoom = selected.second.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f
            val map = selected.second.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                ?: throw IllegalStateException("Konfigurasi stream kamera tidak tersedia")
            val sizes = map.getOutputSizes(android.graphics.SurfaceTexture::class.java)?.toList().orEmpty()
            previewSize = choosePreviewSize(sizes, textureView.width, textureView.height)
            diagnosticRelativeRotation = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
                (sensorOrientation + deviceOrientation) % 360
            } else {
                (sensorOrientation - deviceOrientation + 360) % 360
            }
            val jpegSizes = map.getOutputSizes(android.graphics.ImageFormat.JPEG)?.toList().orEmpty()
            val requestedDimensions = requestedPhotoResolution.substringAfter("·", "")
                .trim().replace("×", "x")
            val requestedWidth = requestedDimensions.substringBefore("x").trim().toIntOrNull()
            val requestedHeight = requestedDimensions.substringAfter("x", "").trim().toIntOrNull()
            val exactRequestedSize = if (requestedWidth != null && requestedHeight != null) {
                jpegSizes.firstOrNull { size ->
                    (size.width == requestedWidth && size.height == requestedHeight) ||
                        (size.width == requestedHeight && size.height == requestedWidth)
                }
            } else null
            val requestedMp = requestedPhotoResolution.substringBefore("MP").toDoubleOrNull()
            val closestRequestedSize = requestedMp?.let { megapixels ->
                jpegSizes.minByOrNull { size ->
                    kotlin.math.abs(size.width.toDouble() * size.height / 1_000_000.0 - megapixels)
                }
            }
            val jpegSize = exactRequestedSize ?: closestRequestedSize
                ?: jpegSizes.maxByOrNull { it.width.toLong() * it.height.toLong() }
                ?: Size(1920, 1080)
            mainHandler.post {
                if (!closed.get() && activeCameraId == selected.first) {
                    onCameraInfo(
                        jpegSizes,
                        1f,
                        maxDigitalZoom.coerceAtLeast(1f),
                        selected.second.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
                            ?: android.util.Range(0, 0),
                        map.getOutputSizes(MediaRecorder::class.java)?.toList().orEmpty(),
                        map.getOutputSizes(MediaRecorder::class.java)?.associateWith { size ->
                            runCatching { map.getOutputMinFrameDuration(MediaRecorder::class.java, size) }.getOrDefault(0L)
                        }.orEmpty(),
                        selected.second.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)?.toList().orEmpty(),
                        selected.second.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                            ?.contains(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON) == true
                    )
                }
            }

            textureView.surfaceTexture?.setDefaultBufferSize(previewSize.width, previewSize.height)
            previewSurface = Surface(textureView.surfaceTexture)
            imageReader = if (enableStillCapture) ImageReader.newInstance(
                jpegSize.width, jpegSize.height, android.graphics.ImageFormat.JPEG, 2
            ).apply {
                setOnImageAvailableListener({ reader ->
                    // A callback can already be queued when a lens switch closes this reader
                    // and installs another one. Ignore the obsolete reader before it can add
                    // JPEG bytes to the new camera's pending timestamp queue.
                    if (reader !== imageReader) return@setOnImageAvailableListener
                    // ImageReader may be closed while a queued callback is already in flight.
                    // Never let that lifecycle race terminate the camera worker thread.
                    try {
                        val image = reader.acquireNextImage() ?: return@setOnImageAvailableListener
                        val imageTimestamp = image.timestamp
                        val bytes = try {
                            val buffer = image.planes[0].buffer
                            ByteArray(buffer.remaining()).also(buffer::get)
                        } finally {
                            image.close()
                        }
                        // ImageReader can deliver an older frame after a capture transition.
                        // Pair by SENSOR_TIMESTAMP instead of consuming whichever JPEG arrives next.
                        if (reader === imageReader && stillCapturePending.get()) {
                            val expectedTimestamp = expectedStillTimestamp
                            if (expectedTimestamp == null) {
                                waitingStillImages[imageTimestamp] = bytes
                                while (waitingStillImages.size > 2) {
                                    waitingStillImages.keys.firstOrNull()?.let { waitingStillImages.remove(it) }
                                }
                            } else if (imageTimestamp == expectedTimestamp) {
                                deliverStillJpeg(bytes)
                            }
                        }
                    } catch (_: IllegalStateException) {
                        // Expected when camera teardown closes the reader before callback delivery.
                    } catch (error: Exception) {
                        emitState(State.ERROR, error.message ?: "Gagal membaca hasil foto Camera2")
                    }
                }, handler)
            } else null
            val openGeneration = ++cameraGeneration
            cameraManager.openCamera(selected.first, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    // openCamera() is asynchronous: the TextureView or selected lens may
                    // change before the callback arrives. Reject callbacks for an obsolete
                    // camera ID instead of letting an old device replace the active owner.
                    if (closed.get() || cameraGeneration != openGeneration ||
                        activeCameraId != selected.first || !textureView.isAvailable ||
                        textureView.surfaceTexture == null
                    ) {
                        camera.close()
                        if (cameraGeneration == openGeneration && cameraDevice == null && activeCameraId == selected.first) closeCamera()
                        return
                    }
                    cameraOpening = false
                    cameraDevice = camera
                    createPreviewSession()
                }

                override fun onDisconnected(camera: CameraDevice) {
                    if (cameraGeneration == openGeneration && activeCameraId == selected.first) {
                        // onDisconnected may arrive before onOpened assigns cameraDevice.
                        // Treat it as an active-open failure instead of silently ignoring it
                        // and leaving the engine in OPENING until the watchdog expires.
                        if (cameraDevice == null) cameraDevice = camera
                        else if (cameraDevice !== camera) {
                            camera.close()
                            return
                        }
                        closeCamera()
                        emitState(State.ERROR, "Kamera terputus")
                    } else {
                        camera.close()
                    }
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    if (cameraGeneration == openGeneration && activeCameraId == selected.first) {
                        // CameraAccess errors (including a transient CameraX -> Camera2
                        // ownership overlap) can be delivered before onOpened. The previous
                        // identity-only guard discarded that failure, delaying CameraX
                        // fallback until the 10-second OPENING watchdog fired.
                        if (cameraDevice == null) cameraDevice = camera
                        else if (cameraDevice !== camera) {
                            camera.close()
                            return
                        }
                        closeCamera()
                        emitState(State.ERROR, "Camera2 error: $error")
                    } else {
                        camera.close()
                    }
                }
            }, handler)
            // Some camera services can accept openCamera() but never deliver a callback.
            // Bound OPENING so the UI is not left waiting forever.
            handler.postDelayed({
                if (!closed.get() && cameraGeneration == openGeneration &&
                    cameraDevice == null && activeCameraId == selected.first
                ) {
                    closeCamera()
                    emitState(State.ERROR, "Waktu membuka kamera habis — coba lagi")
                }
            }, 10_000L)
        } catch (error: Exception) {
            // Surface/ImageReader creation and openCamera() can fail independently.
            // Release any partially-created resources so a later attach/retry starts clean.
            closeCamera()
            emitState(State.ERROR, error.message ?: "Gagal membuka Camera2")
        }
    }

    private fun deliverStillJpeg(bytes: ByteArray) {
        if (!stillCapturePending.compareAndSet(true, false)) return
        stillCaptureGeneration++
        expectedStillTimestamp = null
        waitingStillImages.clear()
        mainHandler.post {
            // The Activity may dispose the engine after the JPEG leaves the camera worker.
            if (closed.get()) return@post
            try {
                onJpegCaptured(bytes)
                emitState(State.PREVIEW, null)
            } catch (error: Exception) {
                emitState(State.ERROR, error.message ?: "Gagal memproses hasil foto Camera2")
            }
        }
    }

    private fun chooseCamera(): Pair<String, CameraCharacteristics>? {
        val desiredFacing = lensFacing
        val candidates = cameraManager.cameraIdList.mapNotNull { id ->
            runCatching {
                id to cameraManager.getCameraCharacteristics(id)
            }.getOrNull()
        }.filter { (_, characteristics) ->
            characteristics.get(CameraCharacteristics.LENS_FACING) == desiredFacing
        }
        if (candidates.isEmpty()) return null

        // Prefer the logical rear camera when the device exposes one. It is the
        // camera that owns the coordinated physical lenses/zoom behavior on many
        // multi-camera phones; choosing the first BACK ID can silently select an
        // ultra-wide/tele module and reduce the available zoom range.
        return if (desiredFacing == CameraCharacteristics.LENS_FACING_BACK) {
            candidates.firstOrNull { (_, characteristics) ->
                characteristics.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                    ?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA) == true
            } ?: candidates.first()
        } else {
            // For selfie, prefer the first usable front-facing camera. Keep the
            // selection deterministic instead of falling through to a rear camera.
            candidates.first()
        }
    }

    fun switchLens(front: Boolean) {
        val targetFacing = if (front) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        // Lens identity and all camera-owned state change on the same worker as
        // open/close callbacks, preventing a late callback from observing a mixed lens.
        worker?.post {
            lensFacing = targetFacing
            zoomCropRegion = null
            focusMeteringRegion = null
            closeCamera()
            open()
        }
    }

    private fun choosePreviewSize(sizes: List<Size>, viewWidth: Int, viewHeight: Int): Size {
        if (sizes.isEmpty()) return Size(1280, 720)
        val targetRatio = if (viewWidth > 0 && viewHeight > 0) {
            maxOf(viewWidth, viewHeight).toDouble() / minOf(viewWidth, viewHeight)
        } else 16.0 / 9.0
        val candidates = sizes.filter { it.width <= 1920 && it.height <= 1080 }
            .ifEmpty { sizes }
        // Aspect-ratio mismatch changes the visible crop. Rank ratio first, then
        // choose a moderate resolution among equally-shaped outputs; combining
        // both into a weak weighted score could prefer a 4:3 stream over an
        // available 16:9 stream simply because its width is closer to 1280.
        return candidates.minWithOrNull(
            compareBy<Size> { kotlin.math.abs(it.width.toDouble() / it.height - targetRatio) }
                .thenBy { kotlin.math.abs(it.width - 1280) }
        ) ?: Size(1280, 720)
    }

    private fun createPreviewSession() {
        val sessionToken = ++sessionGeneration
        val device = cameraDevice ?: return
        val preview = previewSurface ?: return
        val outputs = listOfNotNull(preview, imageReader?.surface)
        try {
            device.createCaptureSession(outputs, object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    // Session configuration is asynchronous. A lens switch or a newer
                    // session can supersede this callback before it arrives; only the
                    // session for the currently active device may become the preview owner.
                    if (closed.get() || sessionGeneration != sessionToken ||
                        cameraDevice !== device || activeCameraId == null ||
                        !textureView.isAvailable || textureView.surfaceTexture == null
                    ) {
                        session.close()
                        if (cameraDevice === device && (closed.get() || !textureView.isAvailable)) {
                            closeCamera()
                        }
                        return
                    }
                    captureSession?.takeIf { it !== session }?.let { previous ->
                        runCatching { previous.stopRepeating() }
                        runCatching { previous.close() }
                    }
                    captureSession = session
                    // Do not publish PREVIEW-ready if the first repeating request failed.
                    // updateRepeatingRequest emits ERROR on failure; publishing PREVIEW after
                    // that would race the fallback callback and briefly mark a dead session ready.
                    if (!updateRepeatingRequest()) return
                    applyPreviewTransform(textureView.width, textureView.height)
                    emitState(State.PREVIEW, null)
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    session.close()
                    if (sessionGeneration == sessionToken && cameraDevice === device && !closed.get()) {
                        closeCamera()
                        emitState(State.ERROR, "Gagal mengonfigurasi sesi Camera2")
                    }
                }
            }, worker)
            // Guard against HALs that never deliver either session callback.
            // A successfully configured session keeps captureSession non-null.
            worker?.postDelayed({
                if (!closed.get() && sessionGeneration == sessionToken &&
                    cameraDevice === device && captureSession == null
                ) {
                    closeCamera()
                    emitState(State.ERROR, "Waktu menyiapkan preview Camera2 habis")
                }
            }, 10_000L)
        } catch (error: Exception) {
            if (sessionGeneration == sessionToken && cameraDevice === device) {
                closeCamera()
                emitState(State.ERROR, error.message ?: "Gagal membuat sesi preview Camera2")
            }
        }
    }

    private fun updateRepeatingRequest(): Boolean {
        val device = cameraDevice ?: return false
        val session = captureSession ?: return false
        val preview = previewSurface ?: return false
        val recording = recordingStarted
        val recorderSurface = if (recording) runCatching { mediaRecorder?.surface }.getOrNull() else null
        if (recording && recorderSurface == null) return false
        val characteristics = activeCameraId?.let { id ->
            runCatching { cameraManager.getCameraCharacteristics(id) }.getOrNull()
        }
        return try {
            val request = device.createCaptureRequest(
                if (recording) CameraDevice.TEMPLATE_RECORD else CameraDevice.TEMPLATE_PREVIEW
            ).apply {
                addTarget(preview)
                recorderSurface?.let { addTarget(it) }
                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                set(
                    CaptureRequest.CONTROL_AF_MODE,
                    characteristics?.let {
                        if (recording) supportedAfMode(
                            it,
                            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO,
                            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                            CaptureRequest.CONTROL_AF_MODE_AUTO
                        ) else supportedAfMode(
                            it,
                            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                            CaptureRequest.CONTROL_AF_MODE_AUTO,
                            CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
                        )
                    } ?: CaptureRequest.CONTROL_AF_MODE_OFF
                )
                set(CaptureRequest.CONTROL_AE_MODE, supportedAeMode(
                    characteristics,
                    if (flashMode == "AUTO" && lensFacing == CameraCharacteristics.LENS_FACING_BACK && hasFlash(characteristics))
                        CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH else CaptureRequest.CONTROL_AE_MODE_ON
                ))
                set(CaptureRequest.FLASH_MODE, if (flashMode == "ON" && lensFacing == CameraCharacteristics.LENS_FACING_BACK && hasFlash(characteristics))
                    CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF)
                zoomCropRegion?.let { set(CaptureRequest.SCALER_CROP_REGION, it) }
                focusMeteringRegion?.let { region ->
                    if ((characteristics?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0) > 0) {
                        set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(region))
                    }
                    if ((characteristics?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0) > 0) {
                        set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(region))
                    }
                }
                set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, exposureCompensation)
                if (recording) {
                    val fpsRanges = characteristics?.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                    val fpsRange = fpsRanges?.filter { requestedVideoFps in it.lower..it.upper }
                        ?.minByOrNull { it.upper - it.lower }
                        ?: fpsRanges?.minByOrNull {
                            kotlin.math.abs(it.upper - requestedVideoFps) + kotlin.math.abs(it.lower - requestedVideoFps)
                        }
                    fpsRange?.let { set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, it) }
                    val stabilizationModes = characteristics?.get(
                        CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
                    )
                    val stabilizationAvailable = stabilizationModes?.contains(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                    ) == true
                    set(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                        if (videoStabilizationEnabled && stabilizationAvailable)
                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                        else CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                    )
                }
            }.build()
            previewRequest = request
            session.setRepeatingRequest(request, previewCaptureCallback, worker)
            true
        } catch (error: CameraAccessException) {
            emitState(State.ERROR, error.message)
            false
        } catch (error: IllegalStateException) {
            emitState(State.ERROR, error.message ?: "Sesi kamera tidak tersedia")
            false
        } catch (error: IllegalArgumentException) {
            // Device-specific Camera2 HALs may reject a request key/value even after
            // capability checks (for example an out-of-range crop or vendor request
            // validation). Do not let this RuntimeException escape the camera worker
            // and terminate the app process.
            emitState(State.ERROR, error.message ?: "Konfigurasi request kamera tidak didukung")
            false
        } catch (error: Exception) {
            // Keep unexpected framework/Camera2 exceptions from escaping the camera worker.
            emitState(State.ERROR, error.message ?: "Gagal memperbarui request kamera")
            false
        }
    }

    fun captureStill(onError: (String) -> Unit = {}) {
        val handler = worker
        if (handler == null || closed.get()) {
            mainHandler.post { onError("Kamera belum siap untuk mengambil foto") }
            return
        }

        if (!handler.post {
            // Snapshot every camera-owned reference on the worker. Reading these fields
            // on the UI thread can race a lens switch or TextureView teardown.
            val device = cameraDevice
            val session = captureSession
            val jpeg = imageReader?.surface
            if (closed.get() || device == null || session == null || jpeg == null ||
                previewSurface == null || !textureView.isAvailable
            ) {
                mainHandler.post { onError("Kamera belum siap untuk mengambil foto") }
                return@post
            }
            if (!stillCapturePending.compareAndSet(false, true)) {
                mainHandler.post { onError("Pengambilan foto sebelumnya masih diproses") }
                return@post
            }
            val captureToken = ++stillCaptureGeneration
            fun reportFailure(message: String) {
                if (stillCaptureGeneration != captureToken ||
                    !stillCapturePending.compareAndSet(true, false)
                ) return
                stillCaptureGeneration++
                expectedStillTimestamp = null
                waitingStillImages.clear()
                // A still-capture failure does not necessarily invalidate the active preview
                // session. Keep the shutter available for retry; onError carries the message.
                emitState(State.PREVIEW, null)
                mainHandler.post { onError(message) }
            }
            // A camera callback can occasionally disappear without a terminal error.
            // Release the shutter lock after a bounded wait, without allowing an old
            // timeout to cancel a newer capture.
            handler.postDelayed({
                if (stillCaptureGeneration == captureToken && stillCapturePending.get()) {
                    reportFailure("Waktu pengambilan foto habis — coba lagi")
                }
            }, 7_000L)
            expectedStillTimestamp = null
            waitingStillImages.clear()
            try {
                val request = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                    addTarget(jpeg)
                    set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                    val stillCharacteristics = activeCameraId?.let { cameraManager.getCameraCharacteristics(it) }
                    set(
                        CaptureRequest.CONTROL_AF_MODE,
                        stillCharacteristics?.let {
                            supportedAfMode(
                                it,
                                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                                CaptureRequest.CONTROL_AF_MODE_AUTO,
                                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
                            )
                        } ?: CaptureRequest.CONTROL_AF_MODE_OFF
                    )
                    set(CaptureRequest.CONTROL_AE_MODE, supportedAeMode(
                        stillCharacteristics,
                        when {
                            !hasFlash(stillCharacteristics) -> CaptureRequest.CONTROL_AE_MODE_ON
                            flashMode == "ON" && lensFacing == CameraCharacteristics.LENS_FACING_BACK ->
                                CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH
                            flashMode == "AUTO" && lensFacing == CameraCharacteristics.LENS_FACING_BACK ->
                                CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH
                            else -> CaptureRequest.CONTROL_AE_MODE_ON
                        }
                    ))
                    zoomCropRegion?.let { set(CaptureRequest.SCALER_CROP_REGION, it) }
                    focusMeteringRegion?.let { region ->
                        if ((stillCharacteristics?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0) > 0) {
                            set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(region))
                        }
                        if ((stillCharacteristics?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0) > 0) {
                            set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(region))
                        }
                    }
                    set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, exposureCompensation)
                    set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation())
                }.build()
                emitState(State.CAPTURING, null)
                session.capture(request, object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: android.hardware.camera2.TotalCaptureResult
                    ) {
                        // A still-capture completion may arrive after a lens switch, session
                        // replacement, timeout, or a newer shutter request. Only the capture
                        // that still owns the pending token may claim its JPEG timestamp or
                        // restore the preview repeating request.
                        if (stillCaptureGeneration != captureToken || !stillCapturePending.get() ||
                            closed.get() || cameraDevice !== device || captureSession !== session
                        ) return
                        val timestamp = result.get(android.hardware.camera2.CaptureResult.SENSOR_TIMESTAMP)
                        if (timestamp != null) {
                            expectedStillTimestamp = timestamp
                            val matchingJpeg = waitingStillImages.remove(timestamp)
                            waitingStillImages.clear()
                            if (matchingJpeg != null) deliverStillJpeg(matchingJpeg)
                        }
                        runCatching { updateRepeatingRequest() }
                    }

                    override fun onCaptureFailed(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        failure: android.hardware.camera2.CaptureFailure
                    ) {
                        reportFailure("Pengambilan foto gagal (reason ${failure.reason})")
                    }

                    override fun onCaptureSequenceAborted(session: CameraCaptureSession, sequenceId: Int) {
                        reportFailure("Pengambilan foto dibatalkan")
                    }
                }, handler)
            } catch (error: Exception) {
                reportFailure(error.message ?: "Gagal mengambil foto")
            }
        }) {
            mainHandler.post { onError("Layanan kamera sedang ditutup") }
        }
    }

    /**
     * Starts a native Camera2 recording session. The caller owns post-processing
     * (eMARK watermark/filter pipeline) after onFinalized returns the source file.
     */
    fun startVideoRecording(
        outputFile: File,
        withAudio: Boolean,
        requestedSize: Size = previewSize,
        onStarted: () -> Unit,
        onFinalized: (File?, String?) -> Unit
    ) {
        val handler = worker
        if (handler == null || closed.get()) {
            outputFile.delete()
            mainHandler.post { onFinalized(null, "Layanan kamera sedang ditutup") }
            return
        }
        if (!handler.post {
            val device = cameraDevice
            val preview = previewSurface
            if (device == null || preview == null || recordingStarted || recordingPreparing) {
                mainHandler.post { onFinalized(null, "Camera2 belum siap untuk merekam") }
                return@post
            }
            recordingPreparing = true
            try {
                runCatching { captureSession?.stopRepeating() }
                runCatching { captureSession?.close() }
                captureSession = null
                val recorder = if (android.os.Build.VERSION.SDK_INT >= 31) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                mediaRecorder = recorder
                recordingFile = outputFile
                // MediaRecorder accepts only sizes advertised for its own output class.
                // ImageReader/JPEG sizes are not interchangeable with encoder sizes.
                val requestedArea = requestedSize.width.toLong() * requestedSize.height
                val supportedRecorderSizes = activeCameraId?.let { id ->
                    runCatching {
                        cameraManager.getCameraCharacteristics(id)
                            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                            ?.getOutputSizes(MediaRecorder::class.java)
                            ?.toList()
                    }.getOrNull()
                }.orEmpty()
                val recordingSize = supportedRecorderSizes.firstOrNull {
                    it.width == requestedSize.width && it.height == requestedSize.height
                } ?: supportedRecorderSizes
                    .filter { it.width.toLong() * it.height <= requestedArea }
                    .minByOrNull {
                        kotlin.math.abs(it.width.toDouble() / it.height -
                            requestedSize.width.toDouble() / requestedSize.height) * 100_000_000.0 +
                            kotlin.math.abs(requestedArea - it.width.toLong() * it.height).toDouble()
                    } ?: supportedRecorderSizes.minByOrNull {
                        kotlin.math.abs(it.width.toDouble() / it.height -
                            requestedSize.width.toDouble() / requestedSize.height) * 1_000_000.0 +
                            kotlin.math.abs(requestedArea - it.width.toLong() * it.height).toDouble()
                    } ?: requestedSize
                val recordingAspectError = kotlin.math.abs(
                    recordingSize.width.toDouble() / recordingSize.height -
                        requestedSize.width.toDouble() / requestedSize.height
                )
                if (supportedRecorderSizes.isEmpty() || recordingAspectError > 0.035) {
                    recordingPreparing = false
                    // The recorder has already been allocated and assigned above. Release it
                    // on this early capability-rejection path before handing the camera back
                    // to the preview session; otherwise a failed start retains native resources.
                    runCatching { recorder.reset() }
                    runCatching { recorder.release() }
                    if (mediaRecorder === recorder) mediaRecorder = null
                    outputFile.delete()
                    if (recordingFile === outputFile) recordingFile = null
                    createPreviewSession()
                    mainHandler.post {
                        onFinalized(null, "Rasio video tidak didukung oleh Camera2; gunakan CameraX")
                    }
                    return@post
                }
                val recordingBitrate = (recordingSize.width.toLong() * recordingSize.height *
                    requestedVideoFps * 0.08).toLong().coerceIn(4_000_000L, 40_000_000L).toInt()
                recorder.apply {
                    if (withAudio) setAudioSource(MediaRecorder.AudioSource.MIC)
                    setVideoSource(MediaRecorder.VideoSource.SURFACE)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    if (withAudio) {
                        setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                        setAudioEncodingBitRate(128_000)
                        setAudioSamplingRate(44_100)
                    }
                    setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                    setVideoEncodingBitRate(recordingBitrate)
                    setVideoFrameRate(requestedVideoFps)
                    setVideoSize(recordingSize.width, recordingSize.height)
                    setOutputFile(outputFile.absolutePath)
                    setOrientationHint(videoOrientationHint())
                    prepare()
                }
                val recordingSessionToken = ++sessionGeneration
                device.createCaptureSession(
                    listOf(preview, recorder.surface),
                    object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                            // createCaptureSession() completes asynchronously. A lens switch or
                            // Activity teardown can invalidate this recorder before configuration.
                            if (closed.get() || sessionGeneration != recordingSessionToken ||
                                cameraDevice !== device || activeCameraId == null ||
                                !textureView.isAvailable || textureView.surfaceTexture == null ||
                                mediaRecorder !== recorder
                            ) {
                                session.close()
                                val stillOwnsRecorder = mediaRecorder === recorder || recordingFile === outputFile
                                if (stillOwnsRecorder) recordingPreparing = false
                                runCatching { recorder.reset() }
                                runCatching { recorder.release() }
                                if (mediaRecorder === recorder) mediaRecorder = null
                                outputFile.delete()
                                if (recordingFile === outputFile) recordingFile = null
                                // The attempt was superseded by a newer session or teardown.
                                // Do not let its late completion mutate the caller's newer UI state.
                                return
                            }
                            try {
                                captureSession = session
                                val request = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                                    addTarget(preview)
                                    addTarget(recorder.surface)
                                    set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                    val characteristics = activeCameraId?.let {
                                        cameraManager.getCameraCharacteristics(it)
                                    }
                                    set(
                                        CaptureRequest.CONTROL_AF_MODE,
                                        characteristics?.let {
                                            supportedAfMode(
                                                it,
                                                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO,
                                                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                                                CaptureRequest.CONTROL_AF_MODE_AUTO
                                            )
                                        } ?: CaptureRequest.CONTROL_AF_MODE_OFF
                                    )
                                    focusMeteringRegion?.let { region ->
                                        if ((characteristics?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0) > 0) {
                                            set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(region))
                                        }
                                        if ((characteristics?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0) > 0) {
                                            set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(region))
                                        }
                                    }
                                    set(CaptureRequest.CONTROL_AE_MODE, supportedAeMode(
                                        characteristics,
                                        if (flashMode == "AUTO" && lensFacing == CameraCharacteristics.LENS_FACING_BACK && hasFlash(characteristics))
                                            CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH else CaptureRequest.CONTROL_AE_MODE_ON
                                    ))
                                    set(CaptureRequest.FLASH_MODE, if (flashMode == "ON" && lensFacing == CameraCharacteristics.LENS_FACING_BACK && hasFlash(characteristics))
                                        CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF)
                                    zoomCropRegion?.let { set(CaptureRequest.SCALER_CROP_REGION, it) }
                                    set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, exposureCompensation)
                                    val fpsRanges = characteristics?.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                                    val fpsRange = fpsRanges?.filter { requestedVideoFps in it.lower..it.upper }
                                        ?.minByOrNull { it.upper - it.lower }
                                        ?: fpsRanges?.minByOrNull { kotlin.math.abs(it.upper - requestedVideoFps) + kotlin.math.abs(it.lower - requestedVideoFps) }
                                    fpsRange?.let { set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, it) }
                                    val stabilizationModes = characteristics?.get(
                                        CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
                                    )
                                    val stabilizationAvailable = stabilizationModes?.contains(
                                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                                    ) == true
                                    set(
                                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                                        if (videoStabilizationEnabled && stabilizationAvailable)
                                            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON
                                        else CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                                    )
                                }.build()
                                session.setRepeatingRequest(request, null, worker)
                                recorder.start()
                                recordingStarted = true
                                recordingPreparing = false
                                emitState(State.CAPTURING, null)
                                // Compose/UI state callbacks must always run on the main thread.
                                mainHandler.post {
                                    if (!closed.get() && sessionGeneration == recordingSessionToken &&
                                        cameraDevice === device && mediaRecorder === recorder && recordingStarted
                                    ) onStarted()
                                }
                            } catch (error: Exception) {
                                recordingPreparing = false
                                // The configured session may already be streaming to the
                                // recorder surface even if MediaRecorder.start() fails.
                                // Relinquish that surface from the HAL before releasing the
                                // recorder, then create a fresh preview-only session.
                                runCatching { session.stopRepeating() }
                                runCatching { session.abortCaptures() }
                                runCatching { session.close() }
                                if (captureSession === session) captureSession = null
                                runCatching { recorder.reset() }
                                runCatching { recorder.release() }
                                if (mediaRecorder === recorder) mediaRecorder = null
                                outputFile.delete()
                                if (recordingFile === outputFile) recordingFile = null
                                createPreviewSession()
                                mainHandler.post { onFinalized(null, error.message ?: "Gagal memulai perekaman") }
                            }
                        }

                        override fun onConfigureFailed(session: CameraCaptureSession) {
                            session.close()
                            val isCurrentAttempt = sessionGeneration == recordingSessionToken &&
                                cameraDevice === device && mediaRecorder === recorder
                            if (mediaRecorder === recorder || recordingFile === outputFile) {
                                recordingPreparing = false
                            }
                            runCatching { recorder.reset() }
                            runCatching { recorder.release() }
                            if (mediaRecorder === recorder) mediaRecorder = null
                            outputFile.delete()
                            if (recordingFile === outputFile) recordingFile = null
                            // A delayed failure from an obsolete recording session must not
                            // replace a newer preview/recording session.
                            if (isCurrentAttempt) {
                                createPreviewSession()
                                mainHandler.post { onFinalized(null, "Sesi perekaman Camera2 gagal") }
                            }
                        }
                    },
                    worker
                )
                // Some camera HALs can leave session configuration pending indefinitely.
                // Time out only this attempt; a delayed callback must not reclaim the camera.
                handler.postDelayed({
                    if (sessionGeneration == recordingSessionToken && recordingPreparing &&
                        cameraDevice === device && mediaRecorder === recorder
                    ) {
                        // The session callback has not arrived, so captureSession may still
                        // be null while the camera service is configuring recorder.surface.
                        // Close the owning CameraDevice before releasing that surface; a late
                        // onConfigured callback is then rejected by the invalidated generation.
                        closeCamera()
                        emitState(State.ERROR, "Waktu menyiapkan kamera video habis — coba lagi")
                        mainHandler.post {
                            onFinalized(null, "Waktu menyiapkan kamera video habis — coba lagi")
                        }
                    }
                }, 10_000L)
            } catch (error: Exception) {
                recordingPreparing = false
                runCatching { mediaRecorder?.release() }
                mediaRecorder = null
                outputFile.delete()
                if (recordingFile === outputFile) recordingFile = null
                createPreviewSession()
                mainHandler.post { onFinalized(null, error.message ?: "Tidak dapat menyiapkan perekaman") }
            }
        }) {
            outputFile.delete()
            mainHandler.post { onFinalized(null, "Layanan kamera sedang ditutup") }
        }
    }

    fun pauseVideoRecording(onResult: (Boolean) -> Unit = {}) {
        val handler = worker
        if (android.os.Build.VERSION.SDK_INT < 24 || handler == null || closed.get()) {
            mainHandler.post { onResult(false) }
            return
        }
        if (!handler.post {
            val success = recordingStarted && runCatching {
                mediaRecorder?.pause() ?: throw IllegalStateException("MediaRecorder tidak tersedia")
            }.isSuccess
            mainHandler.post { onResult(success) }
        }) mainHandler.post { onResult(false) }
    }

    fun resumeVideoRecording(onResult: (Boolean) -> Unit = {}) {
        val handler = worker
        if (android.os.Build.VERSION.SDK_INT < 24 || handler == null || closed.get()) {
            mainHandler.post { onResult(false) }
            return
        }
        if (!handler.post {
            val success = recordingStarted && runCatching {
                mediaRecorder?.resume() ?: throw IllegalStateException("MediaRecorder tidak tersedia")
            }.isSuccess
            mainHandler.post { onResult(success) }
        }) mainHandler.post { onResult(false) }
    }

    fun stopVideoRecording(onFinalized: (File?, String?) -> Unit) {
        val handler = worker
        if (handler == null || closed.get()) {
            mainHandler.post { onFinalized(null, "Layanan kamera sedang ditutup") }
            return
        }
        if (!handler.post {
            val file = recordingFile
            val recorder = mediaRecorder
            // Stop can race the asynchronous createCaptureSession phase. Invalidate that
            // setup and report cancellation instead of returning an empty MP4 as finalized.
            if (recordingPreparing && !recordingStarted) {
                // createCaptureSession() may still be configuring recorder.surface while
                // captureSession is null. Closing only the (not-yet-assigned) session and
                // releasing MediaRecorder here races the camera service just like the
                // preparation timeout path. Tear down the owning CameraDevice first, then
                // reopen a clean preview session after the pending callback is invalidated.
                closeCamera()
                open()
                mainHandler.post { onFinalized(null, "Perekaman dibatalkan sebelum dimulai") }
                return@post
            }
            var error: String? = null
            // Stop submitting new camera frames before asking MediaRecorder to finalize.
            // stopRepeating() leaves already in-flight captures to complete, allowing the
            // encoder to drain its final buffers instead of racing a still-active stream.
            runCatching { captureSession?.stopRepeating() }
            if (recordingStarted && recorder != null) {
                try {
                    recorder.stop()
                } catch (exception: RuntimeException) {
                    error = exception.message ?: "Rekaman terlalu singkat"
                    file?.delete()
                }
            }
            recordingStarted = false
            // After the recorder has finalized, abort any remaining session work and close
            // the session before releasing its Surface.
            runCatching { captureSession?.abortCaptures() }
            runCatching { captureSession?.close() }
            captureSession = null
            runCatching { recorder?.reset() }
            runCatching { recorder?.release() }
            mediaRecorder = null
            recordingFile = null
            // createPreviewSession() configures asynchronously. Do not publish PREVIEW
            // here: its onConfigured callback is the only point that proves the new
            // repeating request is active and safe for another capture/recording.
            createPreviewSession()
            val finalizedFile = if (error == null && file?.exists() == true && file.length() > 0L) file else null
            mainHandler.post { onFinalized(finalizedFile, error) }
        }) {
            mainHandler.post { onFinalized(null, "Layanan kamera sedang ditutup") }
        }
    }

    private fun videoOrientationHint(): Int {
        // Match Camera2 JPEG orientation convention and eMARK's confirmed
        // physical mapping: rear = sensor - device, front = sensor + device.
        return jpegOrientation()
    }

    private fun jpegOrientation(): Int {
        val deviceDegrees = when (deviceOrientation) {
            90 -> 90
            180 -> 180
            270 -> 270
            else -> 0
        }
        return if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            (sensorOrientation + deviceDegrees) % 360
        } else {
            (sensorOrientation - deviceDegrees + 360) % 360
        }
    }

    private fun applyPreviewTransform(viewWidth: Int, viewHeight: Int) {
        val handler = worker ?: return
        // Calculate from Camera2-owned orientation/stream state on its worker. TextureView
        // matrix mutation itself is posted back to the main thread after the matrix is ready.
        if (Looper.myLooper() != handler.looper) {
            handler.post { applyPreviewTransform(viewWidth, viewHeight) }
            return
        }
        if (viewWidth <= 0 || viewHeight <= 0) return
        val relativeRotation = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            (sensorOrientation + deviceOrientation) % 360
        } else {
            (sensorOrientation - deviceOrientation + 360) % 360
        }
        val matrix = Matrix()
        val viewRect = RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
        // Camera2 reports the stream in sensor coordinates. Swap the buffer axes
        // only when the preview itself needs a quarter-turn. For physical 90°/270°
        // positions the relative rotation can be 0°/180°; swapping unconditionally
        // makes the landscape preview use portrait buffer geometry and distorts framing.
        val swapsBufferAxes = relativeRotation == 90 || relativeRotation == 270
        val bufferWidth = if (swapsBufferAxes) previewSize.height else previewSize.width
        val bufferHeight = if (swapsBufferAxes) previewSize.width else previewSize.height
        val bufferRect = RectF(0f, 0f, bufferWidth.toFloat(), bufferHeight.toFloat())
        val centerX = viewRect.centerX()
        val centerY = viewRect.centerY()
        bufferRect.offset(centerX - bufferRect.centerX(), centerY - bufferRect.centerY())
        matrix.setRectToRect(viewRect, bufferRect, Matrix.ScaleToFit.FILL)
        // TextureView's transform maps the view rectangle back into the camera
        // buffer. For a quarter-turn, bufferRect is already axis-swapped above,
        // but the fill scale must still be measured against the ORIGINAL stream
        // dimensions. Using bufferWidth/bufferHeight here cancels the required
        // enlargement (often producing a narrow/undersized preview after rotation).
        val scale = maxOf(
            viewHeight.toFloat() / previewSize.height,
            viewWidth.toFloat() / previewSize.width
        )
        matrix.postScale(scale, scale, centerX, centerY)
        matrix.postRotate(relativeRotation.toFloat(), centerX, centerY)
        // Match PreviewView's default front-camera mirroring. Apply it after sensor
        // rotation so the selfie image is mirrored horizontally in the visible frame.
        if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            matrix.postScale(-1f, 1f, centerX, centerY)
        }
        mainHandler.post {
            if (!closed.get() && textureView.isAvailable &&
                textureView.width == viewWidth && textureView.height == viewHeight
            ) {
                textureView.setTransform(matrix)
            }
        }
    }

    private fun emitState(state: State, message: String?) {
        if (Looper.myLooper() == Looper.getMainLooper()) onStateChanged(state, message)
        else mainHandler.post { onStateChanged(state, message) }
    }

    private fun startWorker() {
        if (workerThread != null) return
        workerThread = HandlerThread("eMARK-Camera2").also { it.start() }
        worker = Handler(workerThread!!.looper)
    }

    private fun closeCamera() {
        // Invalidate openCamera callbacks that may still arrive after close/reopen.
        cameraGeneration++
        sessionGeneration++
        cameraOpening = false
        stillCapturePending.set(false)
        stillCaptureGeneration++
        expectedStillTimestamp = null
        waitingStillImages.clear()
        // A lens switch or surface teardown can interrupt a recording before its
        // normal finalize callback. Such a partial MP4 must never be left behind.
        val interruptedRecording = recordingFile
        val hadInterruptedRecording = recordingStarted || recordingPreparing
        // Stop submitting frames before interrupting MediaRecorder. Even on teardown,
        // let the active repeating request stop before finalization is attempted.
        runCatching { captureSession?.stopRepeating() }
        if (recordingStarted) runCatching { mediaRecorder?.stop() }
        if (hadInterruptedRecording) interruptedRecording?.delete()
        recordingStarted = false
        recordingPreparing = false
        // The session must relinquish the recorder surface before MediaRecorder release.
        runCatching { captureSession?.abortCaptures() }
        runCatching { captureSession?.close() }
        captureSession = null
        // Closing CameraDevice also cancels any createCaptureSession request whose
        // asynchronous callback has not arrived yet. Only then release recorder.surface.
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        recordingFile = null
        runCatching { previewSurface?.release() }
        previewSurface = null
        runCatching { imageReader?.close() }
        imageReader = null
    }

    fun close(onClosed: () -> Unit = {}) {
        // Register callbacks before checking whether teardown has started. A second owner
        // must wait for the first owner's physical camera release, not race CameraX handoff.
        val alreadyCompleted = synchronized(closeCallbackLock) {
            if (closeCompleted) true else {
                closeCallbacks += onClosed
                false
            }
        }
        if (alreadyCompleted) {
            mainHandler.post { onClosed() }
            return
        }
        if (!closed.compareAndSet(false, true)) return

        val handler = worker
        val cleanup = Runnable {
            closeCamera()
            workerThread?.quitSafely()
            workerThread = null
            worker = null
            emitState(State.CLOSED, null)
            val callbacks = synchronized(closeCallbackLock) {
                closeCompleted = true
                closeCallbacks.toList().also { closeCallbacks.clear() }
            }
            // Signal camera ownership handoff only after Camera2 released all resources.
            callbacks.forEach { callback -> mainHandler.post { callback() } }
        }
        if (handler == null || !handler.post(cleanup)) cleanup.run()
    }
}
