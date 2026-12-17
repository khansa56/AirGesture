package com.example.airgesture.gesture

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Settings shared between the Controller screen and the gesture engine. */
object GameSettings {
    private val _handGame = MutableStateFlow(false)

    /** True while "Game hand mode" is on: hand swipes replace the pointer. */
    val handGame: StateFlow<Boolean> = _handGame

    fun setHandGame(on: Boolean) {
        _handGame.value = on
        if (on) _presentation.value = false   // only one special mode at a time
    }

    private val _presentation = MutableStateFlow(false)

    /** True while "Presentation mode" is on: wave to change slides, point for a laser. */
    val presentation: StateFlow<Boolean> = _presentation

    fun setPresentation(on: Boolean) {
        _presentation.value = on
        if (on) _handGame.value = false
    }

    private val _reversePresentation = MutableStateFlow(false)

    /** Swaps the wave direction for next and previous slide. */
    val reversePresentation: StateFlow<Boolean> = _reversePresentation

    fun setReversePresentation(on: Boolean) {
        _reversePresentation.value = on
    }
}