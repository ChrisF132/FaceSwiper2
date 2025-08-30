package com.example.cameraxpractice


import android.annotation.SuppressLint
import android.content.res.Resources
import android.graphics.PointF
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import com.google.mlkit.vision.facemesh.FaceMeshDetection
import com.google.mlkit.vision.facemesh.FaceMeshDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.Boolean
import kotlin.math.abs
import kotlin.math.hypot


class FrameAnalyzer(private val drawOverlay: OverlayView?, private val listener: ((AnalysisResult) -> Unit?)?) : ImageAnalysis.Analyzer {

    data class AnalysisResult (
        val browsRaised : Boolean = false,
        val headUp : Boolean = false,
        val headLeft : Boolean = false,
        val headDown : Boolean = false,
        val headRight : Boolean = false
    )

    val displayMetrics = Resources.getSystem().displayMetrics
    val screenWidth = displayMetrics.widthPixels / 2f
    val screenHeight = displayMetrics.heightPixels / 2f

    var isSwiping : Boolean = false

    var toggle = MainActivity.toggleMode





    var faceMeshDetector: FaceMeshDetector = FaceMeshDetection.getClient()



    private val faceDetectorSettings = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
        .build()
    val detector = FaceDetection.getClient(faceDetectorSettings)
    val positionHistory: MutableList<Pair<PointF, Long>> = mutableListOf()
    val positionhistoryBrowsLeft: MutableList<Pair<PointF, Long>> = mutableListOf()
    val positionhistoryBrowsRight: MutableList<Pair<PointF, Long>> = mutableListOf()

    private fun getAverageContourPosition(contour: FaceContour?): PointF? {
        val points = contour?.points ?: return null
        if (points.isEmpty()) return null
        var sumX = 0f
        var sumY = 0f
        for (p in points) {
            sumX += p.x
            sumY += p.y
        }
        return PointF(sumX / points.size, sumY / points.size)
    }


    @SuppressLint("SuspiciousIndentation")
    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            val imageWidth = 480
            val imageHeight = 640
            drawOverlay?.setImageSourceInfo(imageWidth, imageHeight, cameraFacingFront = true)


            if(toggle == "Toggle1") {


                val result = detector.process(image)
                    .addOnSuccessListener { faces ->
                        Log.d("Analyzer", "FaceMeshes detected: ${faces.size}")
                        drawOverlay?.setFaces(faces)
                        for (face in faces) {
                            //Contour Values
                            val leftBrow =
                                getAverageContourPosition(face.getContour(FaceContour.LEFT_EYEBROW_BOTTOM))
                            val rightBrow =
                                getAverageContourPosition(face.getContour(FaceContour.RIGHT_EYEBROW_BOTTOM))
                            val leftEye =
                                getAverageContourPosition(face.getContour(FaceContour.LEFT_EYE))
                            val rightEye =
                                getAverageContourPosition(face.getContour(FaceContour.RIGHT_EYE))



                                if (leftBrow != null && leftEye != null && rightBrow != null && rightEye != null) {

                                    val eyeDistance = hypot(
                                        (rightEye.x - leftEye.x).toDouble(),
                                        (rightEye.y - leftEye.y).toDouble()
                                    )

                                    val browEyeDistanceL = (leftBrow.y - leftEye.y) / eyeDistance
                                    val browEyeDistanceR = (rightBrow.y - rightEye.y) / eyeDistance
                                    val browAverage = (browEyeDistanceR + browEyeDistanceL) / 2
                                    Log.d("BROWEYEDISTANCE", "Brow Eye Distance: $browAverage")



                                    if (browAverage <= -0.31F) {
                                        if (!isSwiping) {

                                            CoroutineScope(Dispatchers.Main).launch {
                                                Log.d("MOVEMENTTESTING", "Movement detected UP!")

                                                val result = AnalysisResult (
                                                    browsRaised = true,
                                                    headUp = false,
                                                    headLeft = false,
                                                    headRight = false,
                                                    headDown = false
                                                )

                                                listener?.invoke(result)
                                                Log.d("Brows", "browsRaised=${result.browsRaised}")
                                                isSwiping = true
                                                AccessibilitySwiper.instance?.swipe(
                                                    screenWidth,
                                                    screenHeight,
                                                    screenHeight,
                                                    20f
                                                )
                                                Log.d("SWIPE", "Swiped!")
                                                delay(2500)
                                                isSwiping = false

                                            }
                                        }
                                    }
                                    else {
                                        val result = AnalysisResult (
                                            browsRaised = false,
                                            headUp = false,
                                            headLeft = false,
                                            headRight = false,
                                            headDown = false
                                        )
                                        listener?.invoke(result)
                                    }
                            }


                            imageProxy.close()
                        }
                    }
            }


            if(toggle == "Toggle2") {
                //TODO: Toggle 2 - Modify to track whole face using face mesh
                val result = detector.process(image)
                    .addOnSuccessListener { faces ->
                        drawOverlay?.setFaces(faces)

                        for (face in faces) {
                            val bounds = face.boundingBox

                            val nose = face.getLandmark(FaceLandmark.NOSE_BASE)
                            if (nose != null) {
                                Log.d("LANDMARK", "Nose at: ${nose.position}")
                            } else {
                                Log.d("LANDMARK", "No nose detected")
                            }
                            nose?.let {
                                val currentTime = System.currentTimeMillis()
                                val nosePos = nose.position
                                positionHistory.add(Pair(nosePos, currentTime))
                                positionHistory.removeIf { currentTime - it.second > 500 }

                                if (positionHistory.size >= 2) {
                                    val (startPos, startTime) = positionHistory.first()
                                    //change in x coordinate
                                    val dx = nosePos.x - startPos.x
                                    //change in y coordinate
                                    val dy = nosePos.y - startPos.y
                                    val dt = currentTime - startTime
                                    //average x velocity
                                    val vx = dx / dt.toFloat()
                                    //average y velocity
                                    val vy = dy / dt.toFloat()
                                    Log.d("MOVEMENTVALUES", "dx: $dx, dy: $dy, vx:$vx, vy: $vy")
                                    Log.d("NOSEPOSITIONS", "nosePos: $nosePos")

                                    Log.d("SCREENDIMENSION", "$screenHeight, $screenWidth")

                                    //nosePosX Average: 250
                                    //nosePosY Average: 350

                                    //nosePosX Left:290
                                    //nosePosX Right:175

                                    //nosePosY Up:280
                                    //nosePosY Down:390


                                    CoroutineScope(Dispatchers.Main).launch {
                                        //width 1080, height 2340

                                        //LEFT
                                        if (abs(vx) > 0.25f && dx > 100 && nosePos.x >= 290) {
                                            if(!isSwiping) {
                                                isSwiping = true
                                                isHeadLeft = true

                                                val result = AnalysisResult (
                                                    browsRaised = false,
                                                    headUp = false,
                                                    headLeft = true,
                                                    headRight = false,
                                                    headDown = false
                                                )
                                                listener?.invoke(result)

                                                Log.d("MOVEMENTTESTING", "Movement detected Left!")
                                                AccessibilitySwiper.instance?.swipe(
                                                    screenWidth,
                                                    screenHeight,
                                                    100f,
                                                    screenHeight
                                                )
                                                delay(1500)
                                                isSwiping = false
                                            }
                                        } else {
                                            val result = AnalysisResult (
                                                browsRaised = false,
                                                headUp = false,
                                                headLeft = false,
                                                headRight = false,
                                                headDown = false
                                            )
                                            listener?.invoke(result)
                                        }

                                        //UP
                                        if (abs(vy) > 0.25f && dy < -100 && !isSwiping && nosePos.y <= 300) {
                                            val result = AnalysisResult (
                                                browsRaised = false,
                                                headUp = true,
                                                headLeft = false,
                                                headRight = false,
                                                headDown = false
                                            )
                                            listener?.invoke(result)
                                            Log.d("MOVEMENTTESTING", "Movement detected UP!")
                                            isSwiping = true
                                            AccessibilitySwiper.instance?.swipe(
                                                screenWidth,
                                                screenHeight,
                                                screenHeight,
                                                100f
                                            )
                                            delay(1500)
                                            isSwiping = false
                                        }
                                        else {
                                            val result = AnalysisResult (
                                                browsRaised = false,
                                                headUp = false,
                                                headLeft = false,
                                                headRight = false,
                                                headDown = false
                                            )
                                            listener?.invoke(result)
                                        }

                                        //RIGHT
                                        if (abs(vx) > 0.25f && dx < -100 && !isSwiping && nosePos.x <= 175) {
                                            val result = AnalysisResult (
                                                browsRaised = false,
                                                headUp = false,
                                                headLeft = false,
                                                headRight = true,
                                                headDown = false
                                            )
                                            listener?.invoke(result)
                                            isSwiping = true
                                            Log.d("MOVEMENTTESTING", "Movement detected RIGHT!")
                                            AccessibilitySwiper.instance?.swipe(
                                                screenWidth,
                                                screenHeight,
                                                screenWidth + 500f,
                                                screenHeight
                                            )
                                            delay(1500)
                                            isSwiping = false
                                        }
                                        else {
                                            val result = AnalysisResult (
                                                browsRaised = false,
                                                headUp = false,
                                                headLeft = false,
                                                headRight = false,
                                                headDown = false
                                            )
                                            listener?.invoke(result)
                                        }

                                        //DOWN
                                        if (abs(vy) > 0.25f && dy > 100 && !isSwiping && nosePos.y >= 390) {
                                            val result = AnalysisResult (
                                                browsRaised = false,
                                                headUp = false,
                                                headLeft = false,
                                                headRight = false,
                                                headDown = true
                                            )
                                            listener?.invoke(result)
                                            Log.d("MOVEMENTTESTING", "Movement detected Down!")
                                            isSwiping = true
                                            AccessibilitySwiper.instance?.swipe(
                                                screenWidth,
                                                screenHeight,
                                                screenWidth,
                                                screenHeight + 600f
                                            )
                                            delay(1500)
                                            isSwiping = false
                                        }
                                        else {
                                            val result = AnalysisResult (
                                                browsRaised = false,
                                                headUp = false,
                                                headLeft = false,
                                                headRight = false,
                                                headDown = false
                                            )
                                            listener?.invoke(result)
                                        }
                                    }
                                }
                            }


                            // If face tracking was enabled:
                            if (face.trackingId != null) {
                                val id = face.trackingId
                            }

                        }
                        imageProxy.close()

                    }


                    .addOnFailureListener { e ->
                        e.printStackTrace()
                        imageProxy.close()
                    }
            }

        }
    }

    companion object {
        var isBrowsRaised : Boolean = false
        var isHeadUp : Boolean = false
        var isHeadDown : Boolean = false
        var isHeadRight : Boolean = false
        var isHeadLeft : Boolean = false
    }
}
