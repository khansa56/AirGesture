package com.example.airgesture.gesture

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Point(val x: Float, val y: Float)

/**
 * The latest hand data, shared between the background controller service,
 * the Live preview screen and the data recorder.
 */
object HandState {

    private val _points = MutableStateFlow<List<Point>>(emptyList())
    val points: StateFlow<List<Point>> = _points

    private val _fps = MutableStateFlow(0)
    val fps: StateFlow<Int> = _fps

    private val _gesture = MutableStateFlow("No hand")
    val gesture: StateFlow<String> = _gesture

    // What the simple rules and the AI model each think the hand is doing
    private val _ruleLabel = MutableStateFlow("-")
    val ruleLabel: StateFlow<String> = _ruleLabel

    private val _modelLabel = MutableStateFlow("-")
    val modelLabel: StateFlow<String> = _modelLabel

    private val _modelConfidence = MutableStateFlow(0f)
    val modelConfidence: StateFlow<Float> = _modelConfidence

    private var frames = 0
    private var windowStart = System.currentTimeMillis()

    /** Called once for every camera frame. */
    fun update(landmarks: List<NormalizedLandmark>?) {
        val list = landmarks?.map { Point(it.x(), it.y()) } ?: emptyList()
        _points.value = list

        // Gives the frame to the data recorder, if it is recording
        GestureRecorder.onFrame(list)

        frames++
        val now = System.currentTimeMillis()
        if (now - windowStart >= 1000) {
            _fps.value = frames
            frames = 0
            windowStart = now
        }
    }

    fun setGesture(name: String) {
        _gesture.value = name
    }

    fun setLabels(rule: String, model: String, confidence: Float) {
        _ruleLabel.value = rule
        _modelLabel.value = model
        _modelConfidence.value = confidence
    }

    fun reset() {
        _points.value = emptyList()
        _fps.value = 0
        _gesture.value = "No hand"
        _ruleLabel.value = "-"
        _modelLabel.value = "-"
        _modelConfidence.value = 0f
        frames = 0
    }
}