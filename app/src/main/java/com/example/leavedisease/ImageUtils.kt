package com.example.leavedisease

import android.graphics.Bitmap
import org.tensorflow.lite.DataType
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp

object ImageUtils {
    /**
     * Converts a Bitmap to a pre-processed TensorImage.
     * Uses ResizeMethod.BILINEAR to satisfy the 0.4.4 library requirements.
     */
    fun prepareImage(bitmap: Bitmap, targetSize: Int = 224): TensorImage {
        val imageProcessor = ImageProcessor.Builder()
            .add(ResizeOp(targetSize, targetSize, ResizeOp.ResizeMethod.BILINEAR))
            .add(NormalizeOp(0f, 255f))
            .build()

        val tensorImage = TensorImage(DataType.FLOAT32)
        tensorImage.load(bitmap)
        return imageProcessor.process(tensorImage)
    }
}