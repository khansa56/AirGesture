package com.example.airgesture.gesture

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import kotlin.math.hypot

/**
 * Saves hand data to a CSV file so a gesture model can be trained on it.
 * Each line: label, then 21 points x 2 numbers. The points are made independent of
 * where the hand is and how big it looks, so the model learns the hand shape only.
 */
object GestureRecorder {

    private var file: File? = null

    private val _recording = MutableStateFlow(false)
    val recording: StateFlow<Boolean> = _recording

    private val _label = MutableStateFlow("")
    val label: StateFlow<String> = _label

    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts

    private var lastT = 0L

    /** Call once when the app starts. It is safe to call many times. */
    fun init(context: Context) {
        if (file != null) return
        val f = File(context.applicationContext.filesDir, "gesture_data.csv")
        file = f
        _counts.value = readCounts(f)
    }

    fun csvFile(): File? = file

    fun start(name: String) {
        _label.value = name
        _recording.value = true
    }

    fun stop() {
        _recording.value = false
    }

    /** Deletes all recorded data. */
    fun clear() {
        _recording.value = false
        file?.delete()
        _counts.value = emptyMap()
    }

    /** Called for every camera frame by HandState. */
    fun onFrame(points: List<Point>) {
        if (!_recording.value || points.size < 21) return
        val f = file ?: return

        // About 10 samples per second, so the data is not all the same frame
        val now = System.currentTimeMillis()
        if (now - lastT < 100) return
        lastT = now

        val wrist = points[0]
        val scale = hypot(points[9].x - wrist.x, points[9].y - wrist.y)
        if (scale < 0.0001f) return

        val name = _label.value
        val sb = StringBuilder(name)
        for (p in points) {
            sb.append(',').append((p.x - wrist.x) / scale)
            sb.append(',').append((p.y - wrist.y) / scale)
        }
        sb.append('\n')
        f.appendText(sb.toString())

        val map = _counts.value.toMutableMap()
        map[name] = (map[name] ?: 0) + 1
        _counts.value = map
    }

    private fun readCounts(f: File): Map<String, Int> {
        if (!f.exists()) return emptyMap()
        val map = mutableMapOf<String, Int>()
        f.forEachLine { line ->
            val name = line.substringBefore(',')
            if (name.isNotEmpty()) map[name] = (map[name] ?: 0) + 1
        }
        return map
    }
}