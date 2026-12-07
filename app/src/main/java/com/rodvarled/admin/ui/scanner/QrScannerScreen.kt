package com.rodvarled.admin.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.NavHostController
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.rodvarled.admin.ui.charge.OPEN_PRODUCT_LIST_KEY
import com.rodvarled.admin.ui.charge.SCANNED_UNIT_KEY
import com.rodvarled.admin.ui.components.BackButton
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.LightSystemBarIcons
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.theme.RodvarLed
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private val ScannerNight = Color(0xFF04070F)

@Composable
fun QrScannerScreen(navController: NavHostController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (!granted) cameraError = "Permite la cámara para leer la etiqueta."
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    QrScannerContent(
        torchEnabled = torchEnabled,
        error = cameraError,
        onTorchToggle = { torchEnabled = !torchEnabled },
        onBack = { navController.popBackStack() },
        onPickFromList = {
            navController.previousBackStackEntry?.savedStateHandle?.set(OPEN_PRODUCT_LIST_KEY, true)
            navController.popBackStack()
        }
    ) {
        if (hasPermission) {
            CameraPreview(
                lifecycleOwner = lifecycleOwner,
                torchEnabled = torchEnabled,
                onError = { cameraError = it },
                onCode = { code ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(SCANNED_UNIT_KEY, code)
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
fun QrScannerContent(
    torchEnabled: Boolean,
    error: String?,
    onTorchToggle: () -> Unit,
    onBack: () -> Unit,
    onPickFromList: () -> Unit,
    camera: @Composable () -> Unit
) {
    LightSystemBarIcons(navigationBar = true)
    Box(Modifier.fillMaxSize().background(ScannerNight)) {
        camera()

        Column(Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                BackButton(onBack, dark = true)
                Text("Leer etiqueta", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 25.sp), color = Color.White)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                ScannerFrame()
                Surface(color = Color.Black.copy(alpha = 0.55f), contentColor = Color.White, shape = RoundedCornerShape(24.dp)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text("Pon la etiqueta en el cuadro", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Text("El foco se agrega solo.", style = MaterialTheme.typography.bodyLarge, color = Color(0xFFB9C6EA))
                    }
                }
                error?.let { NoticeCard(it, tone = Tone.Red) }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                BigButton(
                    if (torchEnabled) "Apagar luz" else "Prender luz",
                    onTorchToggle,
                    icon = Icons.Filled.FlashOn,
                    style = if (torchEnabled) BigButtonStyle.Led else BigButtonStyle.Dusk
                )
                BigButton("Mejor elijo de la lista", onPickFromList, icon = Icons.Filled.Search, style = BigButtonStyle.DarkOutline, height = 56.dp)
            }
        }
    }
}

@Composable
private fun ScannerFrame() {
    val transition = rememberInfiniteTransition(label = "scanner")
    val linePosition by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "scanner-line"
    )
    Canvas(Modifier.size(280.dp)) {
        val stroke = 6.dp.toPx()
        val arm = 54.dp.toPx()
        val radius = 24.dp.toPx()
        val width = size.width
        val height = size.height

        // Cuatro esquinas redondeadas color LED.
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            val path = Path().apply {
                moveTo(x, y + dy * arm)
                lineTo(x, y + dy * radius)
                quadraticTo(x, y, x + dx * radius, y)
                lineTo(x + dx * arm, y)
            }
            drawPath(path, RodvarLed, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
        corner(0f, 0f, 1f, 1f)
        corner(width, 0f, -1f, 1f)
        corner(0f, height, 1f, -1f)
        corner(width, height, -1f, -1f)

        val y = height * linePosition
        drawLine(RodvarLed.copy(alpha = 0.3f), Offset(20.dp.toPx(), y), Offset(width - 20.dp.toPx(), y), strokeWidth = 12.dp.toPx(), cap = StrokeCap.Round)
        drawLine(RodvarLed, Offset(20.dp.toPx(), y), Offset(width - 20.dp.toPx(), y), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun CameraPreview(
    lifecycleOwner: LifecycleOwner,
    torchEnabled: Boolean,
    onError: (String) -> Unit,
    onCode: (String) -> Unit
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val delivered = remember { AtomicBoolean(false) }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        )
    }
    var camera by remember { mutableStateOf<Camera?>(null) }

    // La cámara se arma una sola vez. La linterna va aparte: antes, al prenderla, se cerraba el lector.
    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false
        cameraProviderFuture.addListener({
            if (disposed) return@addListener
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                provider = cameraProvider
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage == null || delivered.get()) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    scanner.process(InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees))
                        .addOnSuccessListener { barcodes ->
                            val value = barcodes.firstOrNull()?.rawValue?.trim()
                            if (!value.isNullOrBlank() && delivered.compareAndSet(false, true)) {
                                Handler(Looper.getMainLooper()).post { onCode(value) }
                            }
                        }
                        .addOnFailureListener { onError("No se pudo analizar la imagen. Inténtalo nuevamente.") }
                        .addOnCompleteListener { imageProxy.close() }
                }
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            }.onFailure { onError("No se pudo iniciar la cámara. Revisa el permiso e inténtalo nuevamente.") }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            provider?.unbindAll()
            scanner.close()
            executor.shutdown()
        }
    }

    LaunchedEffect(camera, torchEnabled) {
        camera?.cameraControl?.enableTorch(torchEnabled)
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}
