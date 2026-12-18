package com.emark.app

/**
 * Converts Android's 4x5 row-major ColorMatrix into the 4x4 column-major
 * matrix expected by Media3's OpenGL RgbMatrix shader.
 */
internal fun colorMatrix4x5ToOpenGl4x4(androidMatrix: FloatArray): FloatArray {
    require(androidMatrix.size == 20) { "Android ColorMatrix must contain exactly 20 values" }
    return floatArrayOf(
        androidMatrix[0], androidMatrix[5], androidMatrix[10], androidMatrix[15],
        androidMatrix[1], androidMatrix[6], androidMatrix[11], androidMatrix[16],
        androidMatrix[2], androidMatrix[7], androidMatrix[12], androidMatrix[17],
        androidMatrix[4], androidMatrix[9], androidMatrix[14], androidMatrix[19]
    )
}
