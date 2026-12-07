package com.rodvarled.admin.ui.reviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.rodvarled.admin.data.remote.dto.ReviewDto
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

private val StarColor = Color(0xFFD98A00)

data class ReviewsActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onTab: (Boolean) -> Unit = {},
    val onPublish: (Int) -> Unit = {},
    val onUnpublish: (Int) -> Unit = {},
    val onDelete: (ReviewDto) -> Unit = {}
)

@Composable
fun ReviewsScreen(navController: NavHostController, viewModel: ReviewsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var showPublished by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<ReviewDto?>(null) }

    ReviewsContent(
        uiState = uiState,
        showPublished = showPublished,
        actions = ReviewsActions(
            onBack = { navController.popBackStack() },
            onRefresh = viewModel::refresh,
            onTab = { showPublished = it },
            onPublish = { viewModel.approve(it, true) },
            onUnpublish = { viewModel.approve(it, false) },
            onDelete = { confirmDelete = it }
        )
    )

    confirmDelete?.let { review ->
        ConfirmDialog(
            title = "¿Borrar la reseña?",
            message = "La de ${review.customerName}. No se puede recuperar.",
            confirmLabel = "Sí, borrar",
            dismissLabel = "No, regresar",
            isDanger = true,
            onConfirm = {
                viewModel.delete(review.id)
                confirmDelete = null
            },
            onDismiss = { confirmDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewsContent(uiState: ReviewsUiState, showPublished: Boolean, actions: ReviewsActions) {
    val visible = if (showPublished) uiState.published else uiState.pending
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Reseñas", subtitle = "Lo que opinan tus clientes", onBack = actions.onBack)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
        ) {
            val pendingLabel = if (uiState.pending.isEmpty()) "Por revisar" else "Por revisar (${uiState.pending.size})"
            ChoicePill(!showPublished, pendingLabel, { actions.onTab(false) }, Modifier.weight(1f))
            ChoicePill(showPublished, "En tu página", { actions.onTab(true) }, Modifier.weight(1f))
        }
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = actions.onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()
        ) {
            if (uiState.error != null && uiState.reviews.isEmpty()) {
                ErrorState(uiState.error, onRetry = actions.onRefresh, modifier = Modifier.fillMaxSize())
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    uiState.error?.let { item { NoticeCard(it, tone = Tone.Red) } }
                    if (!uiState.isLoading && visible.isEmpty()) {
                        item {
                            EmptyState(
                                title = if (showPublished) "Todavía no hay publicadas" else "¡Todo revisado!",
                                subtitle = if (showPublished) "Las que publiques aparecen aquí." else "No hay reseñas esperando.",
                                icon = if (showPublished) Icons.Filled.StarBorder else Icons.Filled.Check,
                                modifier = Modifier.fillParentMaxSize()
                            )
                        }
                    }
                    items(visible, key = { it.id }) { review -> ReviewCard(review, actions, Modifier.animateItem()) }
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(review: ReviewDto, actions: ReviewsActions, modifier: Modifier = Modifier) {
    SoftCard(modifier = modifier, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(review.customerName, style = MaterialTheme.typography.titleMedium)
                val detail = listOfNotNull(
                    review.vehicleName?.takeIf(String::isNotBlank),
                    review.createdAt?.let { formatLongDate(it) }
                ).joinToString(" · ")
                if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
            }
            Row(modifier = Modifier.semantics { contentDescription = "${review.rating} de 5 estrellas" }) {
                repeat(5) { index ->
                    val filled = index < review.rating
                    Icon(
                        if (filled) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = null,
                        tint = if (filled) StarColor else RodvarTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Text(review.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
        review.imageUrl?.takeIf(String::isNotBlank)?.let {
            AsyncImage(
                model = it,
                contentDescription = "Foto de la reseña",
                contentScale = ContentScale.Crop,
                modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(160.dp).clip(RoundedCornerShape(20.dp))
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
            if (review.isApproved) {
                BigButton("Quitar de la página", { actions.onUnpublish(review.id) }, Modifier.weight(1.6f), icon = Icons.Filled.VisibilityOff, style = BigButtonStyle.Soft, height = 50.dp)
            } else {
                BigButton("Publicar", { actions.onPublish(review.id) }, Modifier.weight(1.6f), icon = Icons.Filled.Check, style = BigButtonStyle.Money, height = 50.dp)
            }
            BigButton("Borrar", { actions.onDelete(review) }, Modifier.weight(1f), icon = Icons.Filled.DeleteOutline, style = BigButtonStyle.Danger, height = 50.dp)
        }
    }
}
