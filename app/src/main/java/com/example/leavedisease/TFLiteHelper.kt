package com.example.leavedisease

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.flex.FlexDelegate
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class TFLiteHelper(context: Context) {

    private var interpreter: Interpreter? = null
    private var flexDelegate: FlexDelegate? = null
    private val modelFileName = "leaf_disease_model_v2.tflite"

    init {
        try {
            // 1. Initialize the Flex Delegate
            // This is mandatory for models using newer TensorFlow ops (Opcode 12)
            flexDelegate = FlexDelegate()

            val options = Interpreter.Options().apply {
                addDelegate(flexDelegate)
                setNumThreads(4)

                /* * CRITICAL FIX FOR OPCODE 12:
                 * We MUST set UseXNNPACK to false.
                 * When true, XNNPACK tries to claim the FULLY_CONNECTED op,
                 * fails because it doesn't support v12, and prevents the
                 * FlexDelegate from ever seeing the op.
                 */
                setUseXNNPACK(false)
            }

            // 2. Load Model Buffer
            val modelBuffer = loadModelFile(context, modelFileName)

            // 3. Create Interpreter
            interpreter = Interpreter(modelBuffer, options)

            Log.d("TFLite", "Interpreter created successfully with Flex Delegate fallback.")
        } catch (e: Exception) {
            Log.e("TFLite", "Interpreter creation failed: ${e.message}")
            // Detailed stack trace helps identify if the .so library is missing
            e.printStackTrace()
        }
    }

    fun predict(bitmap: Bitmap): String {
        val currentInterpreter = interpreter ?: return "Error: Model Interpreter not initialized."

        return try {
            // Standardize image to 224x224 (or your model's specific input size)
            val tensorImage = ImageUtils.prepareImage(bitmap, 224)

            // Adjust '10' to the exact number of output labels in your model
            val outputBuffer = Array(1) { FloatArray(10) }

            // Using tensorImage.buffer (standard for TFLite Support Library)
            currentInterpreter.run(tensorImage.buffer, outputBuffer)

            val results = outputBuffer[0]
            val maxIndex = results.indices.maxByOrNull { results[it] } ?: -1
            val confidence = if (maxIndex != -1) results[maxIndex] * 100 else 0f

            "Detected Class: $maxIndex\nConfidence: ${"%.2f".format(confidence)}%"
        } catch (e: Exception) {
            Log.e("TFLite", "Inference failed: ${e.message}")
            "Inference Error: ${e.localizedMessage}"
        }
    }

    private fun loadModelFile(context: Context, modelPath: String): MappedByteBuffer {
        return try {
            val fileDescriptor = context.assets.openFd(modelPath)
            val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
            val fileChannel = inputStream.channel
            fileChannel.map(
                FileChannel.MapMode.READ_ONLY,
                fileDescriptor.startOffset,
                fileDescriptor.declaredLength
            )
        } catch (e: Exception) {
            Log.e("TFLite", "File error: Ensure $modelPath is in the assets folder.")
            throw e
        }
    }

    fun close() {
        try {
            interpreter?.close()
            flexDelegate?.close() // Must close to prevent native memory leaks
            Log.d("TFLite", "Resources closed.")
        } catch (e: Exception) {
            Log.e("TFLite", "Close error: ${e.message}")
        }
    }
}