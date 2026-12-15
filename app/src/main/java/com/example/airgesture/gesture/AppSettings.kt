package com.example.airgesture.gesture

import android.content.Context
import android.content.SharedPreferences
import com.example.airgesture.ui.ThemeState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** User settings. They are saved on the phone and shared by the screens and the controller. */
object AppSettings {

    private var prefs: SharedPreferences? = null

    private val _pointerDp = MutableStateFlow(44)
    private val _smoothing = MutableStateFlow(1)
    private val _holdMs = MutableStateFlow(500)
    private val _tremor = MutableStateFlow(false)
    private val _dwellOn = MutableStateFlow(false)
    private val _dwellMs = MutableStateFlow(1200)
    private val _useModel = MutableStateFlow(true)
    private val _darkTheme = MutableStateFlow(true)

    /** Pointer size in dp: 32 to 80. */
    val pointerDp: StateFlow<Int> = _pointerDp

    /** 0 = Responsive, 1 = Balanced, 2 = Steady. */
    val smoothing: StateFlow<Int> = _smoothing

    /** How long to hold an open palm or fist, in milliseconds. */
    val holdMs: StateFlow<Int> = _holdMs

    /** Extra steady pointer and larger tap area, for hand tremors. */
    val tremor: StateFlow<Boolean> = _tremor

    /** Dwell click: keep the pointer still to tap, with no pinch needed. */
    val dwellOn: StateFlow<Boolean> = _dwellOn

    /** How long the pointer must stay still before a dwell tap, in milliseconds. */
    val dwellMs: StateFlow<Int> = _dwellMs

    /** True: gestures are recognised by the trained AI model. False: by simple rules. */
    val useModel: StateFlow<Boolean> = _useModel

    /** True for the dark theme, false for the light theme. */
    val darkTheme: StateFlow<Boolean> = _darkTheme

    /** Call once when the app or a service starts. It is safe to call many times. */
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("airgesture_settings", Context.MODE_PRIVATE)
        prefs = p
        _pointerDp.value = p.getInt("pointer_dp", 44)
        _smoothing.value = p.getInt("smoothing", 1)
        _holdMs.value = p.getInt("hold_ms", 500)
        _tremor.value = p.getBoolean("tremor", false)
        _dwellOn.value = p.getBoolean("dwell_on", false)
        _dwellMs.value = p.getInt("dwell_ms", 1200)
        _useModel.value = p.getBoolean("use_model", true)
        _darkTheme.value = p.getBoolean("dark_theme", true)
        ThemeState.dark = _darkTheme.value
    }

    fun setPointerDp(value: Int) {
        _pointerDp.value = value.coerceIn(32, 80)
        prefs?.edit()?.putInt("pointer_dp", _pointerDp.value)?.apply()
    }

    fun setSmoothing(value: Int) {
        _smoothing.value = value.coerceIn(0, 2)
        prefs?.edit()?.putInt("smoothing", _smoothing.value)?.apply()
    }

    fun setHoldMs(value: Int) {
        _holdMs.value = value.coerceIn(300, 1000)
        prefs?.edit()?.putInt("hold_ms", _holdMs.value)?.apply()
    }

    fun setTremor(on: Boolean) {
        _tremor.value = on
        prefs?.edit()?.putBoolean("tremor", on)?.apply()
    }

    fun setDwellOn(on: Boolean) {
        _dwellOn.value = on
        prefs?.edit()?.putBoolean("dwell_on", on)?.apply()
    }

    fun setDwellMs(value: Int) {
        _dwellMs.value = value.coerceIn(800, 2500)
        prefs?.edit()?.putInt("dwell_ms", _dwellMs.value)?.apply()
    }

    fun setUseModel(on: Boolean) {
        _useModel.value = on
        prefs?.edit()?.putBoolean("use_model", on)?.apply()
    }

    fun setDarkTheme(on: Boolean) {
        _darkTheme.value = on
        ThemeState.dark = on
        prefs?.edit()?.putBoolean("dark_theme", on)?.apply()
    }

    fun resetDefaults() {
        setPointerDp(44)
        setSmoothing(1)
        setHoldMs(500)
        setTremor(false)
        setDwellOn(false)
        setDwellMs(1200)
        setUseModel(true)
    }
}