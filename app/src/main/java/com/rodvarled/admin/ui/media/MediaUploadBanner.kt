package com.rodvarled.admin.ui.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.rodvarled.admin.core.media.MediaUploadScheduler
import com.rodvarled.admin.core.media.MediaUploadStatus
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.Tone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class MediaUploadViewModel @Inject constructor(
    private val scheduler: MediaUploadScheduler
) : ViewModel() {
    val status: Flow<MediaUploadStatus> = scheduler.status

    fun retryFailed(status: MediaUploadStatus) = scheduler.retry(status.failed)
    fun discardFailed(status: MediaUploadStatus) = scheduler.discard(status.failed)
}

/** Aviso fijo abajo de la app: las fotos y videos que se están subiendo o que fallaron. */
@Composable
fun MediaUploadBanner(modifier: Modifier = Modifier, viewModel: MediaUploadViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsState(initial = MediaUploadStatus())
    var confirmDiscard by remember { mutableStateOf(false) }
    if (status.isIdle) return

    MediaUploadBannerContent(
        status = status,
        onRetry = { viewModel.retryFailed(status) },
        onDiscard = { confirmDiscard = true },
        modifier = modifier
    )

    if (confirmDiscard) {
        ConfirmDialog(
            title = "¿Descartar lo que falló?",
            message = "Esas fotos o videos ya no se van a subir.",
            confirmLabel = "Sí, descartar",
            dismissLabel = "No, regresar",
            isDanger = true,
            onConfirm = {
                confirmDiscard = false
                viewModel.discardFailed(status)
            },
            onDismiss = { confirmDiscard = false }
        )
    }
}

private fun files(count: Int) = if (count == 1) "1 archivo" else "$count archivos"

@Composable
fun MediaUploadBannerContent(
    status: MediaUploadStatus,
    onRetry: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (status.pending > 0) {
            val uploading = status.uploading > 0
            ListCard(
                title = if (uploading) "Subiendo ${files(status.pending)}" else "Esperando internet",
                subtitle = if (uploading) "Puedes seguir trabajando" else "${files(status.pending)}: se suben solos al volver",
                leading = {
                    IconTile(
                        if (uploading) Icons.Filled.CloudUpload else Icons.Filled.CloudOff,
                        tone = if (uploading) Tone.Blue else Tone.Amber,
                        size = 40.dp
                    )
                }
            )
        }
        if (status.failed.isNotEmpty()) {
            ListCard(
                title = if (status.failed.size == 1) "Falló 1 archivo" else "Fallaron ${status.failed.size} archivos",
                subtitle = if (status.failed.size == 1) "No se pudo subir" else "No se pudieron subir",
                leading = { IconTile(Icons.Filled.ErrorOutline, tone = Tone.Red, size = 40.dp) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton("Reintentar", onRetry, Modifier.weight(1f), icon = Icons.Filled.Refresh, style = BigButtonStyle.Night, height = 48.dp)
                BigButton("Descartar", onDiscard, Modifier.weight(1f), style = BigButtonStyle.Danger, height = 48.dp)
            }
        }
    }
}
