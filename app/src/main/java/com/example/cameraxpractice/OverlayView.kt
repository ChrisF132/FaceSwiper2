package com.example.cameraxpractice

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.google.mlkit.vision.face.Face
import android.util.AttributeSet
import android.util.Log
import android.view.View
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceLandmark
import com.google.mlkit.vision.facemesh.FaceMesh


class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private var imageWidth = 0
    private var imageHeight = 0
    private var isImageFlipped = false
    private var faces = listOf<Face>()
    var toggle = MainActivity.toggleMode


    private val paintBox = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    private val paintNose = Paint().apply {
        color = Color.RED
        style = Paint.Style.FILL
    }

    private val paintBrows = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.FILL
    }

    fun setFaces(faces: List<Face>) {
        this.faces = faces
        invalidate() // Trigger redraw
    }



    fun setImageSourceInfo(width: Int, height: Int, cameraFacingFront: Boolean) {
        imageWidth = width
        imageHeight = height
        isImageFlipped = cameraFacingFront
    }



    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)


        val scaleX = width.toFloat() / imageWidth
        val scaleY = height.toFloat() / imageHeight

        for (face in faces) {
            val nose = face.getLandmark(FaceLandmark.NOSE_BASE)
            nose?.let {
                val nosePos = it.position

                // Scale the landmark position
                var cx = width - (nosePos.x * scaleX)
                val cy = nosePos.y * scaleY


                canvas.drawCircle(cx, cy, 50f, paintNose)
            }
        }

        ////////////////////////////////////////////////////////////////////

        for (face in faces) {
            val leftBrow = face.getContour(FaceContour.LEFT_EYEBROW_BOTTOM)?.points
            val rightBrow = face.getContour(FaceContour.RIGHT_EYEBROW_BOTTOM)?.points
            leftBrow?.let {
               for(p in it) {
                   var cx = width - (p.x * scaleX)
                   val cy = p.y * scaleY
                   canvas.drawCircle(cx, cy, 10F, paintBrows)
               }
            }

            rightBrow?.let {
                for(r in it) {
                    var cx = width - (r.x * scaleX)
                    val cy = r.y * scaleY
                    canvas.drawCircle(cx,cy,10F,paintBrows)
                }
            }

        }
    }
}
