package com.rodvarled.admin.ui.media

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.rodvarled.admin.core.media.LocalMedia
import com.rodvarled.admin.core.media.MediaFiles
import com.rodvarled.admin.core.media.MediaStage
import com.rodvarled.admin.core.util.createTempCameraFile
import kotlinx.coroutines.launch
import java.io.File

/** Abre la cámara de video del teléfono con tope de duración y de tamaño para que el archivo sea manejable. */
private class CaptureVideoWithLimits : ActivityResultContract<Uri, Boolean>() {
    override fun createIntent(context: Context, input: Uri): Intent =
        Intent(MediaStore.ACTION_VIDEO_CAPTURE)
            .putExtra(MediaStore.EXTRA_OUTPUT, input)
            .putExtra(MediaStore.EXTRA_DURATION_LIMIT, 60)
            .putExtra(MediaStore.EXTRA_SIZE_LIMIT, 90L * 1024 * 1024)
            .putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 1)
            .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)

    override fun parseResult(resultCode: Int, intent: Intent?): Boolean = resultCode == Activity.RESULT_OK
}

/**
 * Para la primera foto sugiere "Antes", para las siguientes "Después". Se cambia tocando la etiqueta de cada archivo.
 */
private fun suggestedStage(stages: List<MediaStage>): MediaStage =
    if (stages.none { it == MediaStage.BEFORE }) MediaStage.BEFORE else MediaStage.AFTER

/** Tomar foto, grabar video o elegir de la galería, con sus permisos. */
class MediaCapture(
    val importing: Boolean,
    val error: String?,
    val takePhoto: () -> Unit,
    val recordVideo: () -> Unit,
    val pickFromGallery: () -> Unit
)

/**
 * @param existingStages etapas de lo que el trabajo ya tiene, para sugerir bien la siguiente.
 * @param onAdd archivos ya copiados al teléfono, listos para subir.
 */
@Composable
fun rememberMediaCapture(existingStages: List<MediaStage>, onAdd: (List<LocalMedia>) -> Unit): MediaCapture {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun importUris(uris: List<Uri>) {
        scope.launch {
            importing = true
            error = null
            val added = mutableListOf<LocalMedia>()
            var firstError: String? = null
            for (uri in uris) {
                val stage = suggestedStage(existingStages + added.map { it.stage })
                val isVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true
                val result = if (isVideo) MediaFiles.importVideo(context, uri, stage) else MediaFiles.importPhoto(context, uri, stage)
                result
                    .onSuccess { added += it }
                    .onFailure { if (firstError == null) firstError = it.message ?: "No se pudo agregar el archivo." }
            }
            if (added.isNotEmpty()) onAdd(added)
            error = firstError
            importing = false
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) importUris(listOf(uri)) else error = "No se pudo tomar la foto."
    }
    val videoLauncher = rememberLauncherForActivityResult(CaptureVideoWithLimits()) { success ->
        val uri = pendingVideoUri
        pendingVideoUri = null
        if (success && uri != null) importUris(listOf(uri)) else if (!success) error = "No se grabó el video."
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) importUris(uris)
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingAfterPermission
        pendingAfterPermission = null
        if (granted) action?.invoke() else error = "Permite el acceso a la cámara para tomar la evidencia."
    }

    fun withCamera(action: () -> Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            action()
        } else {
            pendingAfterPermission = action
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchSafely(block: () -> Unit) {
        try {
            block()
        } catch (_: ActivityNotFoundException) {
            error = "No hay una aplicación de cámara disponible en este teléfono."
        } catch (_: SecurityException) {
            error = "No fue posible abrir la cámara. Revisa el permiso e inténtalo de nuevo."
        }
    }

    return MediaCapture(
        importing = importing,
        error = error,
        takePhoto = {
            withCamera {
                val file = createTempCameraFile(context)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                pendingCameraUri = uri
                launchSafely { photoLauncher.launch(uri) }
            }
        },
        recordVideo = {
            withCamera {
                val file = File(File(context.cacheDir, "camera").apply { mkdirs() }, "video_${System.currentTimeMillis()}.mp4")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                pendingVideoUri = uri
                launchSafely { videoLauncher.launch(uri) }
            }
        },
        pickFromGallery = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }
    )
}
