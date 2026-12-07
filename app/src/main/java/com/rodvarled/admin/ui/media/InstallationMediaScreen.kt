package com.rodvarled.admin.ui.media

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.rodvarled.admin.core.media.MediaKind
import com.rodvarled.admin.core.media.MediaStage
import com.rodvarled.admin.data.remote.dto.InstallationMedia
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarTextPrimary

data class InstallationMediaActions(
    val onBack: () -> Unit = {},
    val onFilter: (MediaStage?) -> Unit = {},
    val onOpen: (InstallationMedia) -> Unit = {},
    val onDelete: (InstallationMedia) -> Unit = {},
    val onPhoto: () -> Unit = {},
    val onVideo: () -> Unit = {},
    val onGallery: () -> Unit = {}
)

/** Todas las fotos y videos de un trabajo: ver, agregar más y borrar. */
@Composable
fun InstallationMediaScreen(
    navController: NavHostController,
    viewModel: InstallationMediaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var filter by rememberSaveable { mutableStateOf<MediaStage?>(null) }
    var viewingPhoto by remember { mutableStateOf<InstallationMedia?>(null) }
    var confirmDelete by remember { mutableStateOf<InstallationMedia?>(null) }
    val capture = rememberMediaCapture(state.knownStages, viewModel::addAndUpload)

    LaunchedEffect(state.message) {
        state.message?.let {
            viewModel.consumeMessage()
            snackbarHostState.showSnackbar(it)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        InstallationMediaContent(
            state = state,
            filter = filter,
            importing = capture.importing,
            captureError = capture.error,
            actions = InstallationMediaActions(
                onBack = { navController.popBackStack() },
                onFilter = { filter = it },
                onOpen = { media ->
                    if (MediaKind.fromApi(media.kind) == MediaKind.VIDEO) {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(media.url), "video/*"))
                        } catch (_: ActivityNotFoundException) {
                            // Sin reproductor instalado no hay nada más que hacer.
                        }
                    } else {
                        viewingPhoto = media
                    }
                },
                onDelete = { confirmDelete = it },
                onPhoto = capture.takePhoto,
                onVideo = capture.recordVideo,
                onGallery = capture.pickFromGallery
            )
        )
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding())
    }

    viewingPhoto?.let { photo ->
        Dialog(onDismissRequest = { viewingPhoto = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AsyncImage(model = photo.url, contentDescription = "Foto", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                Surface(
                    onClick = { viewingPhoto = null },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    contentColor = RodvarTextPrimary,
                    modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp).size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Close, contentDescription = "Cerrar") }
                }
            }
        }
    }

    confirmDelete?.let { media ->
        ConfirmDialog(
            title = if (MediaKind.fromApi(media.kind) == MediaKind.VIDEO) "¿Borrar este video?" else "¿Borrar esta foto?",
            message = "Después no se puede recuperar.",
            confirmLabel = "Sí, borrar",
            dismissLabel = "No, regresar",
            isDanger = true,
            onConfirm = {
                viewModel.delete(media)
                confirmDelete = null
            },
            onDismiss = { confirmDelete = null }
        )
    }
}

@Composable
fun InstallationMediaContent(
    state: InstallationMediaUiState,
    filter: MediaStage?,
    importing: Boolean,
    captureError: String?,
    actions: InstallationMediaActions
) {
    val stages = MediaStage.entries.filter { it in state.knownStages }
    // Si se borró lo último de una etapa, se vuelve a ver todo.
    val active = filter?.takeIf { it in stages }
    val visible = state.media.filter { active == null || MediaStage.fromApi(it.stage) == active }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            "Fotos del trabajo",
            subtitle = listOfNotNull(state.customerName, state.folio).joinToString(" · ").takeIf(String::isNotBlank),
            onBack = actions.onBack
        )
        if (stages.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 10.dp)
            ) {
                item { ChoicePill(active == null, "Todas", { actions.onFilter(null) }, minHeight = 44.dp) }
                items(stages) { stage ->
                    ChoicePill(active == stage, stage.label, { actions.onFilter(stage) }, minHeight = 44.dp)
                }
            }
        }

        if (state.isLoading) {
            FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                state.error?.let { item(span = { GridItemSpan(maxLineSpan) }) { NoticeCard(it, tone = Tone.Red) } }
                captureError?.let { item(span = { GridItemSpan(maxLineSpan) }) { NoticeCard(it, tone = Tone.Red) } }
                if (state.media.isEmpty() && state.error == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            title = "Todavía no hay fotos",
                            subtitle = "Las que tomes se suben solas.",
                            icon = Icons.Filled.PhotoCamera,
                            modifier = Modifier.aspectRatio(0.9f)
                        )
                    }
                }
                items(visible, key = { it.id }) { media ->
                    RemoteMediaTile(media, onOpen = { actions.onOpen(media) }, onDelete = { actions.onDelete(media) })
                }
            }
        }

        BottomDock {
            BigButton(
                if (state.media.isEmpty()) "Tomar foto" else "Tomar otra foto",
                actions.onPhoto,
                icon = Icons.Filled.PhotoCamera,
                loading = importing
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("Video", actions.onVideo, Modifier.weight(1f), icon = Icons.Filled.Videocam, style = BigButtonStyle.White, enabled = !importing, height = 52.dp)
                BigButton("Galería", actions.onGallery, Modifier.weight(1f), icon = Icons.Filled.PhotoLibrary, style = BigButtonStyle.White, enabled = !importing, height = 52.dp)
            }
        }
    }
}

@Composable
private fun RemoteMediaTile(media: InstallationMedia, onOpen: () -> Unit, onDelete: () -> Unit) {
    val isVideo = MediaKind.fromApi(media.kind) == MediaKind.VIDEO

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.15f)
            .clip(RoundedCornerShape(22.dp))
            .background(RodvarNight)
            .clickable(onClick = onOpen)
    ) {
        AsyncImage(
            model = media.thumbnailUrl ?: media.url,
            contentDescription = if (isVideo) "Video" else "Foto",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        if (isVideo) {
            Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(44.dp))
        }
        Surface(
            onClick = onDelete,
            shape = RoundedCornerShape(14.dp),
            color = Color(0xB3000000),
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Delete, contentDescription = "Borrar", modifier = Modifier.size(20.dp))
            }
        }
        Text(
            listOfNotNull(MediaStage.fromApi(media.stage).label, media.durationSeconds?.takeIf { isVideo }?.let { formatDuration(it) }).joinToString(" · "),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = RodvarTextPrimary,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .background(Color.White, RoundedCornerShape(99.dp))
                .padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}
