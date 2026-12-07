package com.rodvarled.admin.ui.quotes

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarOutline
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import kotlinx.coroutines.launch

data class QuoteDetailActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onCall: (String) -> Unit = {},
    val onShare: () -> Unit = {},
    val onBook: (Int) -> Unit = {},
    val onWait: () -> Unit = {},
    val onCancel: () -> Unit = {}
)

@Composable
fun QuoteDetailScreen(
    quoteId: Int,
    navController: NavHostController,
    viewModel: QuoteDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmCancel by remember { mutableStateOf(false) }

    LifecycleResumeEffect(quoteId) {
        viewModel.load()
        onPauseOrDispose { }
    }
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { scope.launch { snackbarHostState.showSnackbar(it) }; viewModel.consumeSnackbar() }
    }
    LaunchedEffect(uiState.whatsAppUrlToOpen) {
        uiState.whatsAppUrlToOpen?.let { url ->
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            viewModel.consumeWhatsAppUrl()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        QuoteDetailContent(
            uiState = uiState,
            actions = QuoteDetailActions(
                onBack = { navController.popBackStack() },
                onRetry = viewModel::load,
                onCall = { phone -> runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) } },
                onShare = viewModel::shareForApproval,
                onBook = { navController.navigate(Screen.AppointmentForm.fromQuote(it)) },
                onWait = { viewModel.updateStatus("Pendiente") },
                onCancel = { confirmCancel = true }
            )
        )
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }

    if (confirmCancel) {
        ConfirmDialog(
            title = "¿Cancelar la cotización?",
            message = "El cliente ya no la podrá aceptar.",
            confirmLabel = "Sí, cancelarla",
            dismissLabel = "No, regresar",
            isDanger = true,
            onConfirm = { confirmCancel = false; viewModel.updateStatus("Cancelado") },
            onDismiss = { confirmCancel = false }
        )
    }
}

@Composable
fun QuoteDetailContent(uiState: QuoteDetailUiState, actions: QuoteDetailActions) {
    val quote = uiState.quote
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = quote?.customerName ?: "Cotización",
            subtitle = quote?.let { listOfNotNull(it.folio, it.vehicleInfo?.takeIf(String::isNotBlank)).joinToString(" · ") },
            onBack = actions.onBack
        )
        when {
            quote == null && uiState.error != null ->
                ErrorState(uiState.error, onRetry = actions.onRetry, modifier = Modifier.weight(1f).fillMaxWidth())
            quote == null -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            else -> {
                val status = quoteStatus(quote.status)
                val shareLabel = if (status == QuoteStatus.Draft) "Mandarle el enlace" else "Mandarle el enlace otra vez"
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    ListCard(
                        title = status.headline,
                        subtitle = when (status) {
                            QuoteStatus.Accepted, QuoteStatus.Rejected -> quote.customerRespondedAt?.let { "Contestó el ${formatLongDate(it)}" }
                            QuoteStatus.Draft, QuoteStatus.Waiting -> quote.validUntil?.let { "Vale hasta el ${formatLongDate(it)}" }
                            else -> null
                        },
                        color = status.tone.container,
                        contentColor = status.tone.content,
                        leading = { IconTile(status.icon, tone = Tone.White, size = 48.dp) }
                    )

                    SoftCard {
                        uiState.items.forEach { item ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.quantity} × ${item.productName}", style = MaterialTheme.typography.titleMedium)
                                    item.priceRuleName?.takeIf(String::isNotBlank)?.let {
                                        Text("Con oferta: $it", style = MaterialTheme.typography.bodySmall, color = Tone.Green.content)
                                    }
                                }
                                Text(formatMoney(item.subtotal), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        if (uiState.items.isNotEmpty()) HorizontalDivider(color = RodvarOutline, modifier = Modifier.padding(bottom = 10.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Total", style = MaterialTheme.typography.titleMedium, color = RodvarTextSecondary)
                            Text(formatMoney(quote.total), style = MaterialTheme.typography.displaySmall)
                        }
                    }

                    quote.notes?.takeIf(String::isNotBlank)?.let { NoticeCard(it, tone = Tone.Gray) }

                    ListCard(
                        title = quote.customerPhone,
                        subtitle = "Su teléfono",
                        onClick = { actions.onCall(quote.customerPhone) },
                        leading = { IconTile(Icons.Filled.Call, tone = Tone.Green, size = 44.dp) },
                        trailing = { Pill("Llamar", tone = Tone.Green) }
                    )

                    // Cuando se puede agendar, mandar el enlace deja de ser lo principal.
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (status != QuoteStatus.Waiting) {
                            BigButton(
                                "Dejar esperando", actions.onWait, Modifier.weight(1f),
                                style = BigButtonStyle.White, enabled = !uiState.actionInProgress, height = 56.dp
                            )
                        }
                        if (status != QuoteStatus.Cancelled) {
                            BigButton(
                                "Cancelarla", actions.onCancel, Modifier.weight(1f), icon = Icons.Filled.Close,
                                style = BigButtonStyle.Danger, enabled = !uiState.actionInProgress, height = 56.dp
                            )
                        }
                    }
                }

                if (status == QuoteStatus.Accepted) {
                    BottomDock { BigButton("Agendar su cita", { actions.onBook(quote.id) }, icon = Icons.Filled.Event) }
                } else if (canShareQuote(quote.status)) {
                    BottomDock {
                        BigButton(shareLabel, actions.onShare, icon = Icons.Filled.Send, loading = uiState.actionInProgress)
                    }
                }
            }
        }
    }
}
