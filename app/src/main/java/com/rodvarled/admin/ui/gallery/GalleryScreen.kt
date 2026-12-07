package com.rodvarled.admin.ui.gallery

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.rodvarled.admin.data.remote.dto.GalleryItemDto
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.PhotoCaptureField
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarTextPrimary

data class GalleryActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onAdd: () -> Unit = {},
    val onToggleFeatured: (GalleryItemDto) -> Unit = {},
    val onToggleActive: (GalleryItemDto) -> Unit = {},
    val onDelete: (GalleryItemDto) -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(navController: NavHostController, viewModel: GalleryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var adding by rememberSaveable { mutableStateOf(false) }
    var savedBefore by rememberSaveable { mutableIntStateOf(uiState.savedCount) }
    var confirmDelete by remember { mutableStateOf<GalleryItemDto?>(null) }

    LaunchedEffect(uiState.savedCount) {
        if (uiState.savedCount > savedBefore) adding = false
        savedBefore = uiState.savedCount
    }

    GalleryContent(
        uiState = uiState,
        actions = GalleryActions(
            onBack = { navController.popBackStack() },
            onRefresh = viewModel::refresh,
            onAdd = {
                viewModel.clearSaveError()
                adding = true
            },
            onToggleFeatured = viewModel::toggleFeatured,
            onToggleActive = viewModel::toggleActive,
            onDelete = { confirmDelete = it }
        )
    )

    if (adding) {
        ModalBottomSheet(
            onDismissRequest = { adding = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = RodvarBackground
        ) {
            AddPhotoSheetContent(isSaving = uiState.isSaving, error = uiState.saveError, onSave = viewModel::create)
        }
    }

    confirmDelete?.let { item ->
        ConfirmDialog(
            title = "¿Borrar esta foto?",
            message = "Se quita de tu página y no se puede recuperar.",
            confirmLabel = "Sí, borrar",
            dismissLabel = "No, regresar",
            isDanger = true,
            onConfirm = {
                viewModel.delete(item.id)
                confirmDelete = null
            },
            onDismiss = { confirmDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryContent(uiState: GalleryUiState, actions: GalleryActions) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Fotos de tu página", subtitle = "Lo que ven tus clientes", onBack = actions.onBack)
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = actions.onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                uiState.error?.let { item(span = { GridItemSpan(maxLineSpan) }) { NoticeCard(it, tone = Tone.Red) } }
                if (!uiState.isLoading && uiState.items.isEmpty() && uiState.error == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            title = "Tu página no tiene fotos",
                            subtitle = "Sube un antes y después de un trabajo.",
                            icon = Icons.Filled.PhotoLibrary,
                            modifier = Modifier.aspectRatio(0.9f)
                        )
                    }
                }
                items(uiState.items, key = { it.id }) { item -> GalleryCard(item, actions) }
            }
        }
        BottomDock { BigButton("Subir foto", actions.onAdd, icon = Icons.Filled.Upload) }
    }
}

@Composable
private fun GalleryCard(item: GalleryItemDto, actions: GalleryActions) {
    var showBefore by rememberSaveable(item.id) { mutableStateOf(false) }
    val hasBefore = !item.beforeImageUrl.isNullOrBlank()

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clip(RoundedCornerShape(26.dp)).background(RodvarSurface).padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.2f)
                .clip(RoundedCornerShape(20.dp))
                .background(RodvarNight)
                .then(if (hasBefore) Modifier.clickable(onClickLabel = "Ver antes o después") { showBefore = !showBefore } else Modifier)
        ) {
            AsyncImage(
                model = if (showBefore) item.beforeImageUrl else item.afterImageUrl,
                contentDescription = item.title ?: "Foto de la galería",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            if (hasBefore) {
                Text(
                    if (showBefore) "Antes · tocar" else "Después · tocar",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = RodvarTextPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(Color.White, RoundedCornerShape(99.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        (item.title ?: item.productName)?.let {
            Text(it, style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp))
        }
        MiniButton(
            text = if (item.isFeatured) "★ Destacada" else "Destacar",
            tone = if (item.isFeatured) Tone.Amber else Tone.Gray,
            onClick = { actions.onToggleFeatured(item) },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniButton(
                text = if (item.isActive) "Se ve" else "Oculta",
                tone = if (item.isActive) Tone.Green else Tone.Gray,
                onClick = { actions.onToggleActive(item) },
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = { actions.onDelete(item) },
                shape = RoundedCornerShape(14.dp),
                color = Tone.Red.container,
                contentColor = Tone.Red.content,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Borrar foto", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun MiniButton(text: String, tone: Tone, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = tone.container, contentColor = tone.content, modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 44.dp).padding(horizontal = 6.dp)) {
            Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
fun AddPhotoSheetContent(isSaving: Boolean, error: String?, onSave: (String?, String?, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var before by remember { mutableStateOf<String?>(null) }
    var after by remember { mutableStateOf<String?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
    ) {
        Text("Subir foto", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PhotoCaptureField(label = "Antes (si hay)", base64Value = before, onValueChange = { before = it }, modifier = Modifier.weight(1f), height = 150.dp)
            PhotoCaptureField(label = "Después", base64Value = after, onValueChange = { after = it }, modifier = Modifier.weight(1f), height = 150.dp)
        }
        BigField(value = title, onValueChange = { title = it }, label = "Título (si quieres)")
        error?.let { NoticeCard(it, tone = Tone.Red) }
        BigButton(
            if (after == null) "Falta la foto de después" else "Publicar",
            { after?.let { onSave(title.trim().ifBlank { null }, before, it) } },
            icon = Icons.Filled.Check,
            enabled = after != null,
            loading = isSaving
        )
    }
}
