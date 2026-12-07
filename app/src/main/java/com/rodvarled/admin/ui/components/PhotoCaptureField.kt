package com.rodvarled.admin.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.rodvarled.admin.core.util.base64ToBitmap
import com.rodvarled.admin.core.util.createTempCameraFile
import com.rodvarled.admin.core.util.toCompressedBase64
import com.rodvarled.admin.ui.theme.RodvarPrimaryDark
import com.rodvarled.admin.ui.theme.RodvarSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Selector de foto por cámara o galería. Comprime y sube como base64 JPEG. */
@Composable
fun PhotoCaptureField(
    label: String,
    base64Value: String?,
    onValueChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
    /** Foto que ya está guardada en el servidor. */
    imageUrl: String? = null,
    height: Dp = 132.dp,
    removable: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var captureError by remember { mutableStateOf<String?>(null) }

    fun processImage(uri: Uri) {
        if (isProcessing) return
        isProcessing = true
        scope.launch(Dispatchers.IO) {
            val encoded = uri.toCompressedBase64(context)
            withContext(Dispatchers.Main.immediate) {
                isProcessing = false
                if (encoded != null) onValueChange(encoded)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            pendingCameraUri?.let(::processImage)
        } else {
            captureError = "No se pudo tomar la foto. Inténtalo nuevamente."
        }
        pendingCameraUri = null
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val uri = pendingCameraUri
        if (isGranted && uri != null) {
            captureError = null
            try {
                cameraLauncher.launch(uri)
            } catch (_: ActivityNotFoundException) {
                pendingCameraUri = null
                captureError = "No hay una aplicación de cámara disponible en este dispositivo."
            } catch (_: SecurityException) {
                pendingCameraUri = null
                captureError = "No fue posible abrir la cámara. Revisa el permiso e inténtalo nuevamente."
            }
        } else {
            pendingCameraUri = null
            captureError = "Permite el acceso a la cámara para tomar la evidencia."
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(::processImage)
    }

    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = base64Value) {
        value = withContext(Dispatchers.Default) { base64Value?.base64ToBitmap() }
    }

    val shape = RoundedCornerShape(28.dp)
    val loadedBitmap = bitmap
    val hasPicture = loadedBitmap != null || !imageUrl.isNullOrBlank()

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(RodvarSurface)
                .drawBehind {
                    if (!hasPicture) {
                        val stroke = 3.dp.toPx()
                        drawRoundRect(
                            color = Color(0xFF8FA0CF),
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.width - stroke, size.height - stroke),
                            cornerRadius = CornerRadius(28.dp.toPx()),
                            style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f)))
                        )
                    }
                }
                .clickable(onClickLabel = label) { if (!isProcessing) showMenu = true }
        ) {
            if (loadedBitmap != null) {
                Image(
                    bitmap = loadedBitmap.asImageBitmap(),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!imageUrl.isNullOrBlank()) {
                AsyncImage(model = imageUrl, contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }

            if (isProcessing) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (!hasPicture) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.Center).padding(8.dp)
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = RodvarPrimaryDark, modifier = Modifier.size(34.dp))
                    Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = RodvarPrimaryDark, textAlign = TextAlign.Center)
                }
            } else if (removable && base64Value != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    IconButton(onClick = { onValueChange(null) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Quitar $label", tint = Color.White)
                    }
                }
            } else {
                Pill("Cambiar foto", tone = Tone.White, modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp))
            }

            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Tomar foto") },
                    leadingIcon = { Icon(Icons.Filled.PhotoCamera, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        captureError = null
                        try {
                            val file = createTempCameraFile(context)
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            pendingCameraUri = uri

                            if (ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        } catch (_: ActivityNotFoundException) {
                            pendingCameraUri = null
                            captureError = "No hay una aplicación de cámara disponible en este dispositivo."
                        } catch (_: IllegalArgumentException) {
                            pendingCameraUri = null
                            captureError = "No se pudo preparar el archivo de la foto. Inténtalo nuevamente."
                        } catch (_: SecurityException) {
                            pendingCameraUri = null
                            captureError = "No fue posible abrir la cámara. Revisa el permiso e inténtalo nuevamente."
                        }
                    }
                )
                DropdownMenuItem(
                    text = { Text("Elegir de galería") },
                    leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        galleryLauncher.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            }
        }

        captureError?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
