package com.aurora.camera

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var cameraExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var currentMode = "PHOTO"

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera()
            else Toast.makeText(this, "Camera permission is required.", Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        cameraExecutor = Executors.newSingleThreadExecutor()

        buildCameraInterface()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun buildCameraInterface() {
        val root = FrameLayout(this).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        root.addView(
            previewView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Top control row
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setBackgroundColor(0x55000000)
        }
        topBar.addView(controlText("⚡", 28) { showMessage("Flash control will be added in Phase 2.") },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        topBar.addView(controlText("AURORA", 16) {}, 
            LinearLayout.LayoutParams(0, dp(48), 2f).apply { gravity = Gravity.CENTER })
        topBar.addView(controlText("⚙", 25) { showMessage("Settings will be added in Phase 2.") },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(topBar, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, dp(64), Gravity.TOP
        ))

        // Zoom selector
        val zoomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setBackgroundColor(0x66000000)
        }
        listOf("0.5x", "1x", "2x").forEach { label ->
            zoomRow.addView(controlText(label, 14) { setZoom(label) },
                LinearLayout.LayoutParams(dp(62), dp(42)).apply {
                    setMargins(dp(4), 0, dp(4), 0)
                })
        }
        root.addView(zoomRow, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, dp(54), Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
        ).apply { bottomMargin = dp(174) })

        // Bottom camera controls
        val bottomPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(18))
            setBackgroundColor(0xEE000000.toInt())
        }

        val modes = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("VIDEO", "PHOTO", "PORTRAIT").forEach { mode ->
            modes.addView(controlText(mode, if (mode == "PHOTO") 15 else 13) {
                currentMode = mode
                showMessage(if (mode == "PHOTO") "Photo mode selected" else "$mode is planned for a later phase.")
            }, LinearLayout.LayoutParams(0, dp(42), 1f))
        }
        bottomPanel.addView(modes)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        actions.addView(controlText("▧", 28) {
            showMessage("Open your phone Gallery to view captured photos.")
        }, LinearLayout.LayoutParams(0, dp(76), 1f))

        val shutter = TextView(this).apply {
            text = ""
            gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(android.graphics.Color.WHITE)
                setStroke(dp(5), 0xFFBDBDBD.toInt())
            }
            setOnClickListener { takePhoto() }
        }
        actions.addView(shutter, LinearLayout.LayoutParams(dp(72), dp(72)).apply {
            gravity = Gravity.CENTER
        })

        actions.addView(controlText("⟳", 30) { switchCamera() },
            LinearLayout.LayoutParams(0, dp(76), 1f))
        bottomPanel.addView(actions)

        root.addView(bottomPanel, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, dp(164), Gravity.BOTTOM
        ))

        setContentView(root)
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                provider.unbindAll()
                camera = provider.bindToLifecycle(
                    this, selector, preview, imageCapture
                )
            } catch (error: Exception) {
                showMessage("Camera could not start: ${error.localizedMessage}")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        val capture = imageCapture ?: run {
            showMessage("Camera is still starting.")
            return
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
            .format(System.currentTimeMillis())
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "AURORA_$timestamp")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AuroraCamera")
        }

        val output = ImageCapture.OutputFileOptions.Builder(
            contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ).build()

        capture.takePicture(
            output,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    showMessage("Photo saved to Pictures/AuroraCamera")
                }

                override fun onError(exception: ImageCaptureException) {
                    showMessage("Photo failed: ${exception.message}")
                }
            }
        )
    }

    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        startCamera()
    }

    private fun setZoom(label: String) {
        val zoomState = camera?.cameraInfo?.zoomState?.value ?: return
        val requested = when (label) {
            "0.5x" -> 0.5f
            "2x" -> 2.0f
            else -> 1.0f
        }
        val supported = requested.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        camera?.cameraControl?.setZoomRatio(supported)
        if (supported != requested) {
            showMessage("$label is not available on this camera lens; using ${"%.1f".format(supported)}x.")
        }
    }

    private fun controlText(label: String, size: Int, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = size.toFloat()
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
            isAllCaps = false
            setOnClickListener { action() }
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        super.onDestroy()
        if (::cameraExecutor.isInitialized) cameraExecutor.shutdown()
    }
}
