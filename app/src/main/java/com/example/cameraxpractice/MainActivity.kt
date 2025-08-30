package com.example.cameraxpractice

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.credentials.*
import com.example.cameraxpractice.databinding.ActivityMainBinding
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import androidx.credentials.exceptions.ClearCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


class MainActivity : AppCompatActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var requestPermissionLauncher: ActivityResultLauncher<String>
    private lateinit var overlayView: OverlayView
    val credentialManager = CredentialManager.create(this)
    var isStarted : Boolean = true
    var isStopped : Boolean = false
    var hideJob: Job? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        overlayView = findViewById(R.id.overlay)

        val buttonStop : Button = findViewById(R.id.stop_id)
        val buttonStart : Button = findViewById(R.id.start_id)
        val buttonSwitchToggle1 : Button = findViewById(R.id.toggle1_id)
        val buttonSwitchToggle2 : Button = findViewById(R.id.toggle2_id)
        val buttonLogOut : Button = findViewById(R.id.signout)
        val buttonInformation : Button = findViewById(R.id.info)







        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.navigationBars() or WindowInsets.Type.statusBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                (View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        }


        buttonStop.setOnClickListener {
            isStopped = true
            isStarted = false
            stopCamera()
            val intent = Intent(this, ForegroundService::class.java)
            stopService(intent)
        }

        buttonStart.setOnClickListener {
            isStopped = false
            isStarted = true
            startCamera()
        }
        //TODO: Change button background color to drawable instead of setting background color by default
        buttonSwitchToggle1.setOnClickListener {
            toggleMode = "Toggle1"
            buttonSwitchToggle1.background = ContextCompat.getDrawable(this, R.drawable.rounded_button_colored)
            buttonSwitchToggle2.background = ContextCompat.getDrawable(this, R.drawable.rounded_button_background)
            startCamera()
        }

        buttonSwitchToggle2.setOnClickListener {
            toggleMode = "Toggle2"
            buttonSwitchToggle1.background = ContextCompat.getDrawable(this, R.drawable.rounded_button_background)
            buttonSwitchToggle2.background = ContextCompat.getDrawable(this, R.drawable.rounded_button_colored)
            startCamera()
        }

        buttonLogOut.setOnClickListener {
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    Log.d("credential", "Successfully cleared credentials.")
                } catch (e: ClearCredentialException) {
                    Log.e("credential", "Failed to clear credential state", e)
                }
            }
            val intent = Intent(this, LoginScreenActivity::class.java)
            startActivity(intent)
            isStopped = true
            isStarted = false
            stopCamera()
            val intentForeground = Intent(this, ForegroundService::class.java)
            stopService(intentForeground)
            finish()
        }

        buttonInformation.setOnClickListener {
            MaterialAlertDialogBuilder(this, R.style.AppTheme)
                .setTitle("Information")
                .setMessage("Welcome to FaceSwipe! This is an interactive accessibility app designed to give you a hands-free way to navigate your phone using only your facial movements. \n \n" +
                        "There are two main modes available: \n\n Swipe Mode: Move your head in the direction you’d like to swipe (up, down, left, or right). Perfect for navigating between pages, photos, or apps. \n\n" +
                        "Scroll Mode: Raise your eyebrows to smoothly scroll through content, making it easier to read articles, browse social media, or explore long documents. \n" +
                        "Note: Please ensure your face is static and in clear view of the screen for optimal movement tracking.")
                .setPositiveButton("Close") { dialog, _ -> dialog.dismiss() }
                .show()
        }



        previewView = binding.previewView

        if(!checkAccessibilityService(this, AccessibilitySwiper::class.java)) {
            val builder = AlertDialog.Builder(this)
            builder.setTitle("Notice")
            builder.setMessage("This app requires accessibility permissions to function. \n To enable, go to Settings > Accessibility > Installed Apps.")
            builder.setCancelable(true)
            builder.setPositiveButton("Confirm") {dialog, which ->
                dialog.dismiss()
            }
            val accessibilityAlert : AlertDialog = builder.create()
            accessibilityAlert.show()

        }


        requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {

                startCamera()
//                val intent = Intent(this, ForegroundService::class.java)
//                ContextCompat.startForegroundService(this, intent)

            } else {
                // Permission denied. Handle this case (e.g., show a message to the user).
                val builder = AlertDialog.Builder(this)
                builder.setTitle("Notice")
                builder.setMessage("This app requires camera permissions to function. Please enable camera permissions in Settings.")
                builder.setCancelable(true)
                builder.setPositiveButton("Confirm") {dialog, which ->
                    dialog.dismiss()
                }
                val accessibilityAlert : AlertDialog = builder.create()
                accessibilityAlert.show()
            }
        }
        checkPermissions()
    }


    private fun checkPermissions() {
        if(ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(this, ForegroundService::class.java)
            ContextCompat.startForegroundService(this, intent)
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }



    private fun startCamera() {

        val movementInfo : FrameLayout = findViewById<FrameLayout>(R.id.iconContainer)
        val movementText : TextView = findViewById<TextView>(R.id.myText)

        if(ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    var lastActionTime = 0L

                    val analyzer = FrameAnalyzer(overlayView) { analysisResult ->
                        Log.d("Brows", "browsRaised=${analysisResult.browsRaised}")
                        val movementTextValue = when {
                            analysisResult.browsRaised && toggleMode == "Toggle1" -> "Brows Raised"
                            analysisResult.headUp && toggleMode == "Toggle2" -> "Swipe Up"
                            analysisResult.headLeft && toggleMode == "Toggle2" -> "Swipe Left"
                            analysisResult.headDown && toggleMode == "Toggle2" -> "Swipe Down"
                            analysisResult.headRight && toggleMode == "Toggle2" -> "Swipe Right"
                            else -> null
                        }
                        Log.d("FacePositions", "${analysisResult.browsRaised}, ${analysisResult.headLeft}, ${analysisResult.headUp}, ${analysisResult.headRight}, ${analysisResult.headDown}, $toggleMode")

//                        else if (movementTextValue != null && toggleMode == "Toggle1") {
//                            movementInfo.visibility = View.VISIBLE
//                            movementText.text = movementTextValue
//                        } else if(movementTextValue == null && toggleMode == "Toggle1") {
//                            movementText.text = movementTextValue
//                        }

                        if (movementTextValue != null && toggleMode == "Toggle1") {
                            hideJob?.cancel()
                            movementInfo.visibility = View.VISIBLE
                            movementText.text = movementTextValue
                        } else if(movementTextValue == null && toggleMode == "Toggle1") {
                            movementInfo.visibility = View.GONE
                            movementText.text = movementTextValue
                        }

                        if (movementTextValue != null && toggleMode == "Toggle2") {

                            movementInfo.visibility = View.VISIBLE
                            movementText.text = movementTextValue


                            hideJob?.cancel()
                            hideJob = null

                        } else if (toggleMode == "Toggle2") {

                            if (hideJob == null) {
                                hideJob = lifecycleScope.launch {
                                    delay(2000)
                                    movementInfo.visibility = View.GONE
                                    movementText.text = ""
                                    hideJob = null
                                }
                            }
                        }
                    }
                        it.setAnalyzer(ContextCompat.getMainExecutor(this), analyzer)
                }

            try {

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageAnalysis
                )
            } catch(e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(this))
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun stopCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.get().unbindAll()
    }

    //Should stop camera, and start foreground service
    override fun onStop() {
        super.onStop()
        stopCamera()
        if(!isStopped) {
            checkPermissions()
        }
    }

    //should start camera, and stop foreground service
//    override fun onStart() {
//        super.onStart()
//        startCamera()
//
//        Handler(Looper.getMainLooper()).postDelayed({
//            val intent = Intent(this, ForegroundService::class.java)
//            stopService(intent)
//        }, 500) // half a second is usually enough
//    }

    override fun onResume() {
        super.onResume()
        startCamera()

//        Handler(Looper.getMainLooper()).postDelayed({
//            val intent = Intent(this, ForegroundService::class.java)
//            stopService(intent)
//        }, 500) // half a second is usually enough
    }





    private fun checkAccessibilityService(context: Context, serviceClass: Class<out AccessibilityService>) : Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expectedComponent = ComponentName(context, serviceClass).flattenToString()
        val enabledServicesSplit = enabledServices.split(":")
        return enabledServicesSplit.any {
            it.equals(expectedComponent, ignoreCase = false)
        }
    }

    companion object {
        var toggleMode: String = "Toggle0"
    }
}