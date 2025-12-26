package com.shafiei.hasti.kotlinapk

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark

class HandOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val pointPaint = Paint().apply {
        style = Paint.Style.FILL
        strokeWidth = 10f
    }

    private val linePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }

    private var landmarks: List<NormalizedLandmark>? = null
    private var isFist = false
    private var rotation = 0

    fun setHandData(
        landmarks: List<NormalizedLandmark>?,
        fist: Boolean,
        rotationDegrees: Int
    ) {
        this.landmarks = landmarks
        this.isFist = fist
        this.rotation = rotationDegrees
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val lm = landmarks ?: return

        if (isFist) {
            pointPaint.color = Color.RED
            linePaint.color = Color.RED
        } else {
            pointPaint.color = Color.GREEN
            linePaint.color = Color.WHITE
        }

        fun mapX(x: Float, y: Float): Float =
            when (rotation) {
                90 -> (1f - y) * width
                180 -> (1f - x) * width
                270 -> y * width
                else -> x * width
            }

        fun mapY(x: Float, y: Float): Float =
            when (rotation) {
                90 -> x * height
                180 -> (1f - y) * height
                270 -> (1f - x) * height
                else -> y * height
            }

        // 🦴 خطوط اسکلت
        HAND_CONNECTIONS.forEach { (s, e) ->
            val p1 = lm[s]
            val p2 = lm[e]

            canvas.drawLine(
                mapX(p1.x(), p1.y()),
                mapY(p1.x(), p1.y()),
                mapX(p2.x(), p2.y()),
                mapY(p2.x(), p2.y()),
                linePaint
            )
        }

        // 🔵 نقاط مفاصل
        lm.forEach {
            canvas.drawCircle(
                mapX(it.x(), it.y()),
                mapY(it.x(), it.y()),
                8f,
                pointPaint
            )
        }
    }
}
