package com.example.airgesture.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

class PointerView(context: Context) : View(context) {

    var pinched = false
        set(value) {
            field = value
            invalidate()
        }

    /** 0 to 1: how much of the dwell click ring is filled. */
    var progress = 0f
        set(value) {
            if (value != field) {
                field = value
                invalidate()
            }
        }

    private val density = context.resources.displayMetrics.density

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF19D3C5.toInt()
        style = Paint.Style.FILL
    }

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF19D3C5.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
    }

    private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 5f * density
        strokeCap = Paint.Cap.ROUND
    }

    private val box = RectF()

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = width / 2f - arc.strokeWidth
        canvas.drawCircle(cx, cy, if (pinched) r * 0.35f else r * 0.2f, fill)
        canvas.drawCircle(cx, cy, if (pinched) r * 0.6f else r, ring)

        // Dwell click ring, filling clockwise from the top
        if (progress > 0f) {
            box.set(cx - r, cy - r, cx + r, cy + r)
            canvas.drawArc(box, -90f, 360f * progress, false, arc)
        }
    }
}