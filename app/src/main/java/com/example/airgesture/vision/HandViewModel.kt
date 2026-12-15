package com.example.airgesture.vision

import androidx.lifecycle.ViewModel
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class HandViewModel : ViewModel() {
    private val _landmarks = MutableStateFlow<List<NormalizedLandmark>>(emptyList())
    val landmarks: StateFlow<List<NormalizedLandmark>> = _landmarks

    private val _fps = MutableStateFlow(0)
    val fps: StateFlow<Int> = _fps

    private var frames = 0
    private var windowStart = System.currentTimeMillis()

    fun onResult(result: HandLandmarkerResult) {
        _landmarks.value = result.landmarks().firstOrNull() ?: emptyList()
        frames++
        val now = System.currentTimeMillis()
        if (now - windowStart >= 1000) {
            _fps.value = frames
            frames = 0
            windowStart = now
        }
    }
}