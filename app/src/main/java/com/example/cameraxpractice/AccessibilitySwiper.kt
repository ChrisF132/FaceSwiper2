package com.example.cameraxpractice

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.view.accessibility.AccessibilityEvent
import android.graphics.Path


class AccessibilitySwiper : AccessibilityService() {

    companion object {
        var instance: AccessibilitySwiper? = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }


    override fun onInterrupt() {

    }

    fun swipe(fromX: Float, fromY: Float, toX: Float, toY: Float, duration: Long = 100) {
        val path = Path().apply {
            moveTo(fromX, fromY)
            lineTo(toX, toY)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration))
            .build()
        dispatchGesture(gesture, null, null)
    }
}