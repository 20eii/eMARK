package com.emark.app

import android.media.MediaCodec
import androidx.media3.common.Format
import androidx.media3.common.Metadata
import androidx.media3.common.util.UnstableApi
import androidx.annotation.OptIn
import androidx.media3.muxer.Muxer
import androidx.media3.transformer.DefaultMuxer
import androidx.media3.transformer.Transformer
import java.nio.ByteBuffer

/**
 * Applies the current, still-unverified 180-degree output metadata workaround.
 *
 * Device playback evidence contradicts the assumption that every 180-degree
 * Media3 transcode has already normalized its frame pixels. A processed filter-only
 * sample with this metadata cleared still plays upside down. Do not treat this
 * wrapper as a proven orientation fix; trace the Media3 1.5.1 input rotation,
 * VideoGraph transform, encoder input and muxer format together before changing
 * this behavior.
 *
 * Quarter-turn metadata is deliberately left untouched pending that audit.
 */
@OptIn(markerClass = [UnstableApi::class])
@UnstableApi
internal class VideoOutputRotationMuxerFactory(
    private val delegate: Muxer.Factory = DefaultMuxer.Factory()
) : Muxer.Factory {

    override fun create(path: String): Muxer {
        val outputMuxer = delegate.create(path)
        return object : Muxer {
            override fun addTrack(format: Format): Muxer.TrackToken {
                val isVideo = format.sampleMimeType?.startsWith("video/") == true
                val normalizedRotation = normalizeProcessedVideoRotationMetadata(format.rotationDegrees)
                val outputFormat = if (isVideo && normalizedRotation != format.rotationDegrees) {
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
