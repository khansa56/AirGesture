package com.example.airgesture.gesture

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.hypot

data class GesturePrediction(val label: String, val confidence: Float)

/**
 * Runs the gesture model that was trained on your own hand data.
 * It sees the 21 hand points and says which gesture it is.
 */
object GestureClassifier {

    private var interpreter: Interpreter? = null
    private var labels: List<String> = emptyList()

    /** True when the model file was found and loaded. */
    val isReady: Boolean
        get() = interpreter != null

    /** Call once. It is safe to call many times. */
    fun init(context: Context) {
        if (interpreter != null) return
        try {
            val app = context.applicationContext
            val bytes = app.assets.open("gesture_model.tflite").use { it.readBytes() }
            val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
            buffer.put(bytes)
            buffer.rewind()
            interpreter = Interpreter(buffer)
            labels = app.assets.open("labels.txt").bufferedReader().readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        } catch (e: Exception) {
            e.printStackTrace()
            interpreter = null
        }
    }

    /**
     * Returns the most likely gesture and how sure the model is (0 to 1),
     * or null if the model is not loaded.
     */
    @Synchronized
    fun classify(points: List<Point>): GesturePrediction? {
        val tflite = interpreter ?: return null
        if (points.size < 21 || labels.isEmpty()) return null

        // The same preparation as when the data was recorded:
        // position and hand size are removed, so only the hand shape remains
        val wrist = points[0]
        val scale = hypot(points[9].x - wrist.x, points[9].y - wrist.y)
        if (scale < 0.0001f) return null

        val input = Array(1) { FloatArray(42) }
        for (i in 0 until 21) {
            input[0][i * 2] = (points[i].x - wrist.x) / scale
            input[0][i * 2 + 1] = (points[i].y - wrist.y) / scale
        }

        val output = Array(1) { FloatArray(labels.size) }
        return try {
            tflite.run(input, output)
            var best = 0
            for (i in output[0].indices) {
                if (output[0][i] > output[0][best]) best = i
            }
            GesturePrediction(labels[best], output[0][best])
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}