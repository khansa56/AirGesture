package com.example.airgesture.gesture

import com.example.airgesture.service.AirAccessibilityService
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.abs
import kotlin.math.hypot

class GestureEngine(private val screenW: Float, private val screenH: Float) {

    private enum class Pose { POINT, PALM, FIST, TWO_FINGERS, OTHER }

    private val fx = OneEuroFilter()
    private val fy = OneEuroFilter()

    // Pointer history before pinch
    private val history = ArrayDeque<Triple<Long, Float, Float>>()

    // Pinch and drag
    private var pinched = false
    private var dragging = false
    private var pinchStartT = 0L
    private var startX = 0f
    private var startY = 0f
    private var anchorX = 0f
    private var anchorY = 0f
    private var notPinchFrames = 0

    // Dwell click
    private var dwellActive = false
    private var dwellLocked = false
    private var dwellX = 0f
    private var dwellY = 0f
    private var dwellStartT = 0L

    // Gesture pose
    private var pose = Pose.OTHER
    private var pending = Pose.OTHER
    private var pendingSince = 0L
    private var poseStartT = 0L
    private var poseFired = false
    private var lastActionT = 0L
    private var lastActionName = ""

    // Game mode
    private val trail = ArrayDeque<Triple<Long, Float, Float>>()
    private var lastSwipeT = 0L
    private var wasGameMode = false

    // Normal phone-control: two-finger upward scroll only
    private val scrollTrail = ArrayDeque<Triple<Long, Float, Float>>()
    private var lastScrollT = 0L

    // Presentation mode
    private var wasPresentationMode = false
    private var lastSlideT = 0L

    // Camera area mapped to screen
    private val x0 = 0.15f
    private val x1 = 0.85f
    private val y0 = 0.15f
    private val y1 = 0.75f

    private val pinchOn = 0.30f
    private val pinchOff = 0.45f

    private val modelTrust = 0.80f
    private val confirmMs = 250L
    private val cooldownMs = 1500L
    private val dwellShowMs = 300L
    private val videoSwipeMs = 320L
    private val maxTapMs = 2000L

    /** Apply pointer smoothing settings. */
    private fun applySettings() {
        val tremor = AppSettings.tremor.value

        val minCutoff: Double
        val beta: Double

        if (tremor) {
            minCutoff = 0.4
            beta = 1.5
        } else {
            when (AppSettings.smoothing.value) {
                0 -> {
                    minCutoff = 2.5
                    beta = 12.0
                }
                2 -> {
                    minCutoff = 0.8
                    beta = 4.0
                }
                else -> {
                    minCutoff = 1.5
                    beta = 8.0
                }
            }
        }

        fx.minCutoff = minCutoff
        fx.beta = beta
        fy.minCutoff = minCutoff
        fy.beta = beta
    }

    private fun resetDwell(svc: AirAccessibilityService?) {
        if (dwellActive) {
            dwellActive = false
            svc?.setDwellProgress(0f)
        }
        dwellLocked = false
    }

    fun onHand(lm: List<NormalizedLandmark>?, t: Long) {
        HandState.update(lm)
        applySettings()

        val holdMs = AppSettings.holdMs.value.toLong()
        val tremor = AppSettings.tremor.value
        val dragThreshold = if (tremor) 0.20f else 0.12f

        val svc = AirAccessibilityService.instance
        val gameMode = GameSettings.handGame.value
        val presentationMode = GameSettings.presentation.value

        // Reset state when either special mode changes
        if (gameMode != wasGameMode ||
            presentationMode != wasPresentationMode
        ) {
            wasGameMode = gameMode
            wasPresentationMode = presentationMode

            trail.clear()
            scrollTrail.clear()
            history.clear()
            fx.reset()
            fy.reset()
            resetDwell(svc)

            if (pinched) {
                pinched = false
                dragging = false
                svc?.setPinched(false)
            }

            if (gameMode || presentationMode) {
                svc?.hidePointer()
            }

            lastSlideT = 0L
        }

        // No hand detected
        if (lm == null || lm.size < 21) {
            HandState.setGesture("No hand")
            HandState.setLabels("-", "-", 0f)

            trail.clear()
            pose = Pose.OTHER
            pending = Pose.OTHER

            if (svc != null) {
                handLost(svc)
            }
            return
        }

        // Game mode has priority
        if (gameMode) {
            handleGame(lm, t, svc)
            return
        }

        // Presentation mode
        if (presentationMode) {
            handlePresentation(lm, t, svc)
            return
        }

        // ---------- AI model and rule detection ----------

        val tip = lm[8]
        val d = hypot(
            lm[4].x() - tip.x(),
            lm[4].y() - tip.y()
        )

        val scale = hypot(
            lm[0].x() - lm[9].x(),
            lm[0].y() - lm[9].y()
        )

        val ratio = if (scale > 0f) d / scale else 1f

        val rulePose = detectPose(lm)
        val rulePinch = ratio < pinchOn

        val pred = if (AppSettings.useModel.value) {
            GestureClassifier.classify(HandState.points.value)
        } else {
            null
        }

        val modelLabel = pred?.label
        val modelSure = pred != null &&
                pred.confidence >= modelTrust

        HandState.setLabels(
            rule = when {
                rulePose == Pose.PALM -> "palm"
                rulePose == Pose.FIST -> "fist"
                rulePose == Pose.TWO_FINGERS -> "two fingers"
                rulePinch -> "pinch"
                rulePose == Pose.POINT -> "point"
                else -> "other"
            },
            model = modelLabel ?: "-",
            confidence = pred?.confidence ?: 0f
        )

        // Pinch can be detected by rules or AI model
        val modelPinch = modelSure && modelLabel == "pinch"
        val pinchSignal = rulePinch || modelPinch
        val stillPinching = ratio <= pinchOff || modelPinch
        val pinching = pinched || pinchSignal

        // Avoid AI confusing a pointing hand with palm/fist
        val modelSaysPalmOrFist =
            modelLabel == "palm" || modelLabel == "fist"

        val ignoreModel =
            rulePose == Pose.POINT && modelSaysPalmOrFist

        val seen = when {
            // Rule-based hand signs take priority over pinch/model detection.
            rulePose == Pose.TWO_FINGERS -> Pose.TWO_FINGERS
            rulePose == Pose.PALM -> Pose.PALM
            rulePose == Pose.FIST -> Pose.FIST

            pinching -> Pose.POINT

            modelSure && !ignoreModel -> when (modelLabel) {
                "palm" -> Pose.PALM
                "fist" -> Pose.FIST
                "point", "pinch" -> Pose.POINT
                else -> Pose.OTHER
            }

            else -> rulePose
        }

        // ---------- Confirm hand pose ----------

        if (seen == pose) {
            pending = pose
        } else {
            if (seen != pending) {
                pending = seen
                pendingSince = t
            }

            if (pinching || t - pendingSince >= confirmMs) {
                pose = seen
                poseStartT = t
                poseFired = false
            }
        }

        // ---------- Two fingers: scroll UP only (normal phone control) ----------

        if (pose == Pose.TWO_FINGERS) {
            resetDwell(svc)

            val palm = lm[9]
            scrollTrail.addLast(Triple(t, palm.x(), palm.y()))

            while (scrollTrail.isNotEmpty() &&
                t - scrollTrail.first().first > 500
            ) {
                scrollTrail.removeFirst()
            }

            if (scrollTrail.size >= 2 && t - lastScrollT >= 800) {
                val first = scrollTrail.first()
                val dy = palm.y() - first.third
                val dx = palm.x() - first.second

                // Camera y increases downward: negative dy means hand moved up.
                if (dy <= -0.12f && abs(dy) > abs(dx) * 1.3f) {
                    lastScrollT = t
                    scrollTrail.clear()
                    HandState.setGesture("Scroll up")

                    if (svc != null) {
                        val centerX = screenW * 0.5f
                        svc.swipe(
                            centerX, screenH * 0.72f,
                            centerX, screenH * 0.28f,
                            250
                        )
                        svc.toast("Scroll up")
                    }
                    return
                }
            }

            HandState.setGesture("Two fingers: move UP to scroll")
            return
        } else {
            scrollTrail.clear()
        }

        // ---------- Open palm and fist: next / previous ----------

        if (pose == Pose.PALM || pose == Pose.FIST) {
            resetDwell(svc)

            val next = pose == Pose.PALM

            if (!poseFired &&
                t - poseStartT >= holdMs &&
                t - lastActionT >= cooldownMs
            ) {
                poseFired = true
                lastActionT = t

                lastActionName = if (next) {
                    "Next video"
                } else {
                    "Previous video"
                }

                if (svc != null) {
                    val w = screenW
                    val h = screenH

                    if (next) {
                        svc.swipe(
                            w * 0.5f, h * 0.82f,
                            w * 0.5f, h * 0.18f,
                            videoSwipeMs
                        )
                    } else {
                        svc.swipe(
                            w * 0.5f, h * 0.18f,
                            w * 0.5f, h * 0.82f,
                            videoSwipeMs
                        )
                    }

                    svc.toast(lastActionName)
                }
            }

            HandState.setGesture(
                if (t - lastActionT < 2500 &&
                    lastActionName.isNotEmpty()
                ) {
                    lastActionName
                } else if (next) {
                    "Open palm (hold)"
                } else {
                    "Fist (hold)"
                }
            )

            return
        }

        // ---------- Pointer and pinch status ----------

        HandState.setGesture(
            when {
                t - lastActionT < 2500 &&
                        lastActionName.isNotEmpty() -> lastActionName

                pinched && dragging -> "Dragging"
                pinching -> "Pinch"

                dwellActive && !dwellLocked &&
                        t - dwellStartT >= dwellShowMs ->
                    "Hold still to tap"

                pose == Pose.OTHER -> "Other"
                else -> "Pointing"
            }
        )

        if (svc == null) return

        val nx = ((tip.x() - x0) / (x1 - x0))
            .coerceIn(0f, 1f)

        val ny = ((tip.y() - y0) / (y1 - y0))
            .coerceIn(0f, 1f)

        val px = (fx.filter(nx.toDouble(), t) * screenW).toFloat()
        val py = (fy.filter(ny.toDouble(), t) * screenH).toFloat()

        // Move pointer only when not pinching
        if (!pinching) {
            svc.movePointer(px, py)

            history.addLast(Triple(t, px, py))

            while (history.isNotEmpty() &&
                t - history.first().first > 600
            ) {
                history.removeFirst()
            }
        }

        // ---------- Dwell click ----------

        if (AppSettings.dwellOn.value && !pinching) {
            val radius =
                (if (tremor) 0.11f else 0.07f) * screenW

            val dwellMs = AppSettings.dwellMs.value.toLong()

            if (!dwellActive ||
                hypot(px - dwellX, py - dwellY) > radius
            ) {
                dwellActive = true
                dwellLocked = false
                dwellX = px
                dwellY = py
                dwellStartT = t

                svc.setDwellProgress(0f)
            } else if (!dwellLocked) {
                val elapsed = t - dwellStartT

                if (elapsed >= dwellMs) {
                    dwellLocked = true

                    svc.setDwellProgress(0f)
                    svc.tap(dwellX, dwellY)
                    svc.toast("Tap")

                    lastActionT = t
                    lastActionName = "Dwell tap"
                } else if (elapsed >= dwellShowMs) {
                    svc.setDwellProgress(
                        elapsed.toFloat() / dwellMs
                    )
                }
            }
        } else {
            resetDwell(svc)
        }

        // ---------- Pinch: tap or drag ----------

        if (!pinched && pinchSignal) {
            pinched = true
            dragging = false
            notPinchFrames = 0
            pinchStartT = t

            val last = history.lastOrNull()

            startX = last?.second ?: px
            startY = last?.third ?: py

            anchorX = lm[9].x()
            anchorY = lm[9].y()

            svc.movePointer(startX, startY)
            svc.setPinched(true)

        } else if (pinched) {

            val dx =
                (lm[9].x() - anchorX) /
                        (x1 - x0) * screenW

            val dy =
                (lm[9].y() - anchorY) /
                        (y1 - y0) * screenH

            if (!dragging &&
                hypot(dx, dy) > dragThreshold * screenW
            ) {
                dragging = true
            }

            val endX = (startX + dx)
                .coerceIn(0f, screenW)

            val endY = (startY + dy)
                .coerceIn(0f, screenH)

            if (stillPinching) {
                notPinchFrames = 0
            } else {
                notPinchFrames++
            }

            if (notPinchFrames >= 2) {
                pinched = false
                svc.setPinched(false)

                val travel = hypot(
                    endX - startX,
                    endY - startY
                )

                if (dragging &&
                    travel > 0.10f * screenW
                ) {
                    svc.swipe(
                        startX, startY,
                        endX, endY,
                        300
                    )
                    svc.toast("Scroll")

                } else if (t - pinchStartT < maxTapMs) {
                    svc.tap(startX, startY)
                    svc.toast("Tap")

                    lastActionT = t
                    lastActionName = "Tap"
                }

                dragging = false
                notPinchFrames = 0
                history.clear()
            }
        }
    }

    // ---------- Presentation mode ----------

    /**
     * Index finger up: laser pointer.
     * Open palm wave left/right: change slide.
     */
    private fun handlePresentation(
        lm: List<NormalizedLandmark>,
        t: Long,
        svc: AirAccessibilityService?
    ) {
        val p = detectPose(lm)

        // Index finger = laser pointer
        if (p == Pose.POINT) {
            trail.clear()

            val tip = lm[8]

            val nx = ((tip.x() - x0) / (x1 - x0))
                .coerceIn(0f, 1f)

            val ny = ((tip.y() - y0) / (y1 - y0))
                .coerceIn(0f, 1f)

            val px =
                (fx.filter(nx.toDouble(), t) * screenW).toFloat()

            val py =
                (fy.filter(ny.toDouble(), t) * screenH).toFloat()

            svc?.movePointer(px, py)

            HandState.setGesture("Laser pointer")
            return
        }

        // Only open palm can change slides
        if (p != Pose.PALM) {
            trail.clear()
            HandState.setGesture("Presentation mode")
            return
        }

        // Track palm movement
        val palm = lm[9]

        trail.addLast(
            Triple(t, palm.x(), palm.y())
        )

        while (trail.isNotEmpty() &&
            t - trail.first().first > 450
        ) {
            trail.removeFirst()
        }

        if (t - lastSlideT < 1000 || trail.size < 2) {
            HandState.setGesture("Wave to change slide")
            return
        }

        val first = trail.first()

        val dx = palm.x() - first.second
        val dy = palm.y() - first.third

        if (abs(dx) < 0.18f ||
            abs(dx) < abs(dy) * 1.5f
        ) {
            HandState.setGesture("Wave to change slide")
            return
        }

        val next =
            (dx < 0) != GameSettings.reversePresentation.value

        lastSlideT = t
        trail.clear()

        HandState.setGesture(
            if (next) "Next slide" else "Previous slide"
        )

        if (svc != null) {
            val w = screenW
            val h = screenH

            if (next) {
                svc.swipe(
                    w * 0.8f, h * 0.5f,
                    w * 0.2f, h * 0.5f,
                    150
                )
            } else {
                svc.swipe(
                    w * 0.2f, h * 0.5f,
                    w * 0.8f, h * 0.5f,
                    150
                )
            }

            svc.toast(
                if (next) "Next slide" else "Previous slide"
            )
        }
    }

    // ---------- Hand pose detection ----------

    private fun dist(
        a: NormalizedLandmark,
        b: NormalizedLandmark
    ) = hypot(
        a.x() - b.x(),
        a.y() - b.y()
    )

    private fun extended(
        lm: List<NormalizedLandmark>,
        tip: Int,
        pip: Int
    ): Boolean {
        return dist(lm[0], lm[tip]) >
                dist(lm[0], lm[pip]) * 1.15f
    }

    private fun detectPose(
        lm: List<NormalizedLandmark>
    ): Pose {
        val index = extended(lm, 8, 6)
        val middle = extended(lm, 12, 10)
        val ring = extended(lm, 16, 14)
        val pinky = extended(lm, 20, 18)

        val count = listOf(
            index, middle, ring, pinky
        ).count { it }

        // Open palm: three or four fingers extended.
        if (count >= 3) {
            return Pose.PALM
        }

        // Two fingers: index + middle extended, ring + pinky folded.
        if (index && middle && !ring && !pinky) {
            return Pose.TWO_FINGERS
        }

        // Closed fist: all four fingers folded.
        val indexTucked =
            dist(lm[0], lm[8]) <
                    dist(lm[0], lm[5]) * 1.15f

        if (count == 0 && indexTucked) {
            return Pose.FIST
        }

        return if (index) Pose.POINT else Pose.OTHER
    }

    // ---------- Game hand mode ----------

    /**
     * Quick hand movement becomes a screen swipe.
     */
    private fun handleGame(
        lm: List<NormalizedLandmark>,
        t: Long,
        svc: AirAccessibilityService?
    ) {
        val palm = lm[9]

        trail.addLast(
            Triple(t, palm.x(), palm.y())
        )

        while (trail.isNotEmpty() &&
            t - trail.first().first > 450
        ) {
            trail.removeFirst()
        }

        if (t - lastSwipeT < 700) {
            HandState.setGesture("Game mode")
            return
        }

        if (trail.size < 2) {
            HandState.setGesture("Game mode")
            return
        }

        val first = trail.first()

        val dx = palm.x() - first.second
        val dy = palm.y() - first.third

        val horizontal =
            abs(dx) > 0.16f &&
                    abs(dx) > abs(dy) * 1.5f

        val vertical =
            abs(dy) > 0.14f &&
                    abs(dy) > abs(dx) * 1.5f

        val name = when {
            horizontal && dx < 0 -> "Swipe left"
            horizontal && dx > 0 -> "Swipe right"
            vertical && dy < 0 -> "Swipe up"
            vertical && dy > 0 -> "Swipe down"
            else -> null
        }

        if (name == null) {
            HandState.setGesture("Game mode")
            return
        }

        HandState.setGesture(name)

        lastSwipeT = t
        trail.clear()

        if (svc == null) return

        val w = screenW
        val h = screenH

        when (name) {
            "Swipe left" -> svc.swipe(
                w * 0.8f, h * 0.5f,
                w * 0.2f, h * 0.5f,
                120
            )

            "Swipe right" -> svc.swipe(
                w * 0.2f, h * 0.5f,
                w * 0.8f, h * 0.5f,
                120
            )

            "Swipe up" -> svc.swipe(
                w * 0.5f, h * 0.70f,
                w * 0.5f, h * 0.30f,
                120
            )

            "Swipe down" -> svc.swipe(
                w * 0.5f, h * 0.30f,
                w * 0.5f, h * 0.70f,
                120
            )
        }
    }

    // ---------- Hand lost ----------

    private fun handLost(svc: AirAccessibilityService) {
        if (pinched) {
            pinched = false
            dragging = false
            svc.setPinched(false)
        }

        notPinchFrames = 0
        resetDwell(svc)

        svc.hidePointer()

        fx.reset()
        fy.reset()
        history.clear()
        trail.clear()
        scrollTrail.clear()
    }
}