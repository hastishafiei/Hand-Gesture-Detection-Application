package com.shafiei.hasti.kotlinapk

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.sqrt

class GestureDetector {

    fun isFist(landmarks: List<NormalizedLandmark>?): Boolean {

        if (landmarks == null || landmarks.size < 21) return false

        val wrist = landmarks[0]

        val fingerTips = listOf(
            8,   // Index
            12,  // Middle
            16,  // Ring
            20   // Pinky
        )

        var curledFingers = 0

        for (tipIndex in fingerTips) {
            val tip = landmarks[tipIndex]

            val distance = euclideanDistance(
                wrist.x(), wrist.y(),
                tip.x(), tip.y()
            )

            // 🔥 آستانه تجربی – قابل تنظیم
            if (distance < 0.18f) {
                curledFingers++
            }
        }

        // اگر حداقل 3 انگشت بسته باشد = مشت
        return curledFingers >= 3
    }

    private fun euclideanDistance(
        x1: Float, y1: Float,
        x2: Float, y2: Float
    ): Float {
        return sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2))
    }
}
