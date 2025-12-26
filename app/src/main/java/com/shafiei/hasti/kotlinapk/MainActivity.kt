package com.shafiei.hasti.kotlinapk

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var overlay: HandOverlayView
    private lateinit var handLandmarker: HandLandmarker

    private val gestureDetector = GestureDetector()
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    // 🔐 Permission Launcher
    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startCamera()
            } else {
                Log.e("Permission", "Camera permission denied")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.viewFinder)
        overlay = findViewById(R.id.overlay)

        setupHandLandmarker()
        checkCameraPermission()
    }

    // ---------------- Permission ----------------
    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // ---------------- MediaPipe ----------------
    private fun setupHandLandmarker() {
        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath("hand_landmarker.task")
                    .build()
            )
            .setNumHands(1)
            .build()

        handLandmarker = HandLandmarker.createFromOptions(this, options)
    }

    // ---------------- CameraX ----------------
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        processImage(imageProxy)
                    }
                }

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    analysis
                )
            } catch (e: Exception) {
                Log.e("CameraX", "Camera bind failed", e)
            }

        }, ContextCompat.getMainExecutor(this))
    }

    // ---------------- Frame Processing ----------------
    private fun processImage(imageProxy: ImageProxy) {

        val bitmap = imageProxy.toBitmap() ?: run {
            imageProxy.close()
            return
        }

        val mpImage: MPImage =
            BitmapImageBuilder(bitmap).build()

        val result = handLandmarker.detect(mpImage)
        val rotation = imageProxy.imageInfo.rotationDegrees

        runOnUiThread {
            if (result.landmarks().isNotEmpty()) {

                val landmarks = result.landmarks()[0]
                val isFist = gestureDetector.isFist(landmarks)

                val handedness =
                    result.handedness()[0][0].categoryName()

                // 🔴 فقط وقتی دست چپ مشت است قرمز شود
                overlay.setHandData(
                    landmarks,
                    handedness == "Left" && isFist,
                    rotation
                )
            } else {
                overlay.setHandData(null, false, 0)
            }
        }

        imageProxy.close()
    }

    override fun onDestroy() {
        super.onDestroy()
        handLandmarker.close()
        cameraExecutor.shutdown()
    }
}
