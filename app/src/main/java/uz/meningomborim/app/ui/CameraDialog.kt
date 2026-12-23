package uz.meningomborim.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun CameraDialog(
    title: String,
    scannerMode: Boolean,
    frontCamera: Boolean = false,
    onDismiss: () -> Unit,
    onPhotoSaved: ((String) -> Unit)? = null,
    onBarcodeFound: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var captureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeHandled = remember { AtomicBoolean(false) }
    val alive = remember { AtomicBoolean(true) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val barcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                .build()
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraGranted = granted
        permissionDenied = !granted
    }

    LaunchedEffect(Unit) {
        if (!cameraGranted) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    DisposableEffect(analyzerExecutor) {
        onDispose {
            alive.set(false)
            cameraProvider?.unbindAll()
            barcodeScanner.close()
            analyzerExecutor.shutdown()
        }
    }

    LaunchedEffect(cameraGranted, previewView, frontCamera, scannerMode) {
        val view = previewView ?: return@LaunchedEffect
        if (!cameraGranted) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                if (!alive.get()) return@addListener
                cameraProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = view.surfaceProvider
                }
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                captureUseCase = imageCapture
                val selector = CameraSelector.Builder()
                    .requireLensFacing(
                        if (frontCamera) CameraSelector.LENS_FACING_FRONT
                        else CameraSelector.LENS_FACING_BACK
                    )
                    .build()
                val useCases = mutableListOf<UseCase>(preview, imageCapture)
                if (scannerMode) {
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(analyzerExecutor) { proxy ->
                        val image = proxy.image
                        if (image == null || barcodeHandled.get()) {
                            proxy.close()
                        } else {
                            val inputImage = InputImage.fromMediaImage(image, proxy.imageInfo.rotationDegrees)
                            barcodeScanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->
                                    val value = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                    if (alive.get() && value != null && barcodeHandled.compareAndSet(false, true)) {
                                        onBarcodeFound?.invoke(value)
                                    }
                                }
                                .addOnFailureListener { failure ->
                                    error = failure.localizedMessage ?: "Kod o‘qilmadi"
                                }
                                .addOnCompleteListener { proxy.close() }
                        }
                    }
                    useCases += analysis
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, *useCases.toTypedArray())
                error = null
            } catch (failure: Exception) {
                error = failure.localizedMessage ?: "Kamerani ishga tushirib bo‘lmadi"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (cameraGranted) {
                    AndroidView(
                        factory = { viewContext ->
                            PreviewView(viewContext).also {
                                it.layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                previewView = it
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    )
                    Text(if (scannerMode) "Kodni kamera ichida tuting" else "Suratga olishdan oldin kadrni tekshiring")
                } else {
                    Text(if (permissionDenied) "Kamera ruxsatisiz bu funksiya ishlamaydi." else "Kamera ruxsati so‘ralmoqda.")
                }
                error?.let { Text(it) }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!scannerMode && cameraGranted && onPhotoSaved != null) {
                    Button(onClick = {
                        val imageCapture = captureUseCase ?: run {
                            error = "Kamera hali tayyor emas"
                            return@Button
                        }
                        val folder = File(context.filesDir, "evidence").apply { mkdirs() }
                        val imageFile = File(folder, "photo-${System.currentTimeMillis()}.jpg")
                        val options = ImageCapture.OutputFileOptions.Builder(imageFile).build()
                        imageCapture.takePicture(
                            options,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    onPhotoSaved(imageFile.absolutePath)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    error = exception.localizedMessage ?: "Surat saqlanmadi"
                                }
                            }
                        )
                    }) { Text("Suratga olish") }
                }
                OutlinedButton(onClick = onDismiss) { Text("Yopish") }
            }
        },
        dismissButton = {}
    )
}
