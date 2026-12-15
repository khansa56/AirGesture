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
    }
}