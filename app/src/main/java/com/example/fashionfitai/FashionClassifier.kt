
package com.example.fashionfitai

import android.content.Context
import android.graphics.Bitmap
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.exp

class FashionClassifier(context: Context) {

    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession
    private val labels: List<String>

    private val inputSize = 192

    @Volatile
    private var closed = false

    init {
        // Copy model from assets to internal storage
        val modelFile = File(
            context.filesDir,
            "fashion_model.onnx"
        )

        if (!modelFile.exists() || modelFile.length() == 0L) {
            context.assets.open("fashion_model.onnx").use { input ->
                modelFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        // Load model directly from file
        session = env.createSession(modelFile.absolutePath)

        // Load labels
        labels = context.assets
            .open("labels.txt")
            .bufferedReader()
            .use { it.readLines() }
            .filter { it.isNotBlank() }

    }

    @Synchronized
    fun predict(
        bitmap: Bitmap,
        topK: Int = 3
    ): List<Pair<String, Float>> {

        check(!closed) {
            "AI model session is closed. Recreate the classifier."
        }

        val resized = Bitmap.createScaledBitmap(
            bitmap,
            inputSize,
            inputSize,
            true
        )

        try {

            val pixels = IntArray(inputSize * inputSize)

            resized.getPixels(
                pixels,
                0,
                inputSize,
                0,
                0,
                inputSize,
                inputSize
            )

            val area = inputSize * inputSize
            val data = FloatArray(3 * area)

            val mean = floatArrayOf(
                0.485f,
                0.456f,
                0.406f
            )

            val std = floatArrayOf(
                0.229f,
                0.224f,
                0.225f
            )

            for (i in pixels.indices) {

                val pixel = pixels[i]

                val r = ((pixel shr 16) and 255) / 255f
                val g = ((pixel shr 8) and 255) / 255f
                val b = (pixel and 255) / 255f

                data[i] = (r - mean[0]) / std[0]

                data[area + i] =
                    (g - mean[1]) / std[1]

                data[2 * area + i] =
                    (b - mean[2]) / std[2]
            }

            val shape = longArrayOf(
                1,
                3,
                inputSize.toLong(),
                inputSize.toLong()
            )

            return OnnxTensor.createTensor(
                env,
                FloatBuffer.wrap(data),
                shape
            ).use { input ->

                val inputName = session.inputNames.first()

                session.run(
                    mapOf(inputName to input)
                ).use { result ->

                    val logits = result[0].value as Array<FloatArray>

                    val scores = logits[0]

                    require(scores.size == labels.size) {
                        "Model output count does not match labels count."
                    }

                    val maxScore = scores.maxOrNull() ?: 0f

                    val probabilities = scores.map {
                        exp((it - maxScore).toDouble()).toFloat()
                    }

                    val total = probabilities.sum()

                    require(total > 0f) {
                        "Invalid AI model output."
                    }

                    probabilities.indices
                        .sortedByDescending {
                            probabilities[it]
                        }
                        .take(topK.coerceAtMost(labels.size))
                        .map {
                            labels[it] to (
                                    probabilities[it] / total
                                    )
                        }
                }
            }

        } finally {

            if (resized !== bitmap) {
                resized.recycle()
            }
        }
    }

    @Synchronized
    fun close() {

        if (!closed) {
            closed = true
            session.close()
        }

        // Do not close shared OrtEnvironment here.
    }
}
