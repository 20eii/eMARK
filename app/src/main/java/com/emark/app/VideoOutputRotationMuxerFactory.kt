package com.emark.app

import android.media.MediaCodec
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Metadata
import androidx.media3.muxer.Muxer
import androidx.media3.transformer.DefaultMuxer
import androidx.media3.transformer.Transformer
import java.nio.ByteBuffer

/**
 * Corrects the 180-degree metadata emitted after Media3 has already rotated the
 * decoded frame pixels for encoding.
 *
 * Media3 1.5.1's VideoSampleExporter rotates decoded frames in the VideoGraph and
 * preserves an equivalent input rotation in the output Format. For a half-turn,
 * the resulting encoded pixels are already upright, so retaining 180 degrees in
 * the MP4 display matrix rotates the video a second time during playback.
 *
 * Keep quarter-turn metadata intact: those paths rely on the container rotation
 * to present landscape-encoded portrait footage.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@androidx.media3.common.util.UnstableApi
internal class VideoOutputRotationMuxerFactory(
    private val delegate: Muxer.Factory = DefaultMuxer.Factory()
) : Muxer.Factory {

    override fun create(path: String): Muxer {
        val outputMuxer = delegate.create(path)
        return object : Muxer {
            override fun addTrack(format: Format): Muxer.TrackToken {
                val isVideo = format.sampleMimeType?.startsWith("video/") == true
                val outputFormat = if (
                    isVideo && normalizeProcessedVideoRotationMetadata(format.rotationDegrees) == 0 &&
                    Math.floorMod(format.rotationDegrees, 360) == 180
                ) {
                    format.buildUpon().setRotationDegrees(0).build()
                } else {
                    format
                }
                return outputMuxer.addTrack(outputFormat)
            }

            override fun writeSampleData(
                trackToken: Muxer.TrackToken,
                byteBuffer: ByteBuffer,
                bufferInfo: MediaCodec.BufferInfo
            ) {
                outputMuxer.writeSampleData(trackToken, byteBuffer, bufferInfo)
            }

            override fun addMetadataEntry(metadataEntry: Metadata.Entry) {
                outputMuxer.addMetadataEntry(metadataEntry)
            }

            override fun close() {
                outputMuxer.close()
            }
        }
    }

    override fun getSupportedSampleMimeTypes(trackType: Int) =
        delegate.getSupportedSampleMimeTypes(trackType)
}

internal fun normalizeProcessedVideoRotationMetadata(rotationDegrees: Int): Int =
    if (Math.floorMod(rotationDegrees, 360) == 180) 0 else rotationDegrees
