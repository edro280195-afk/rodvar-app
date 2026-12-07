package com.rodvarled.admin.ui.warranties

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.BulbTypeVariant
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.WarrantyClaim
import com.rodvarled.admin.data.remote.dto.WarrantyDetail
import com.rodvarled.admin.ui.appointments.openWhatsApp
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BigOption
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.CountStepper
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.ExpandRow
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ProductPickerSheet
import com.rodvarled.admin.ui.components.QrCodeImage
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SignatureBox
import com.rodvarled.admin.ui.components.SignaturePadState
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.components.rememberSignaturePadState
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarNightBorder
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import kotlinx.coroutines.launch

/** Lo que se está viendo dentro de una garantía. */
enum class WarrantyPanel { Certificate, Sign, Claim }

data class WarrantyActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onWhatsApp: () -> Unit = {},
    val onSign: () -> Unit = {},
    val onClaim: () -> Unit = {},
    val onPhotos: () -> Unit = {},
    val onCopyLink: () -> Unit = {},
    val onSignAgain: () -> Unit = {},
    val onRevoke: () -> Unit = {},
    val onDelete: () -> Unit = {}
)

private enum class WarrantyConfirm { Revoke, SignAgain, Delete }

private fun WarrantyDetail.publicUrl(): String? = publicToken?.let { WARRANTY_PORTAL_BASE_URL + it }

private fun WarrantyDetail.state(): WarrantyState = warrantyState(isActive, isSigned, warrantyEnd)

@Composable
fun WarrantyDetailScreen(
    warrantyId: Int,
    navController: NavHostController,
    viewModel: WarrantyDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val signatureState = rememberSignaturePadState()
    var panel by rememberSaveable(warrantyId) { mutableStateOf(WarrantyPanel.Certificate) }
    var accepted by rememberSaveable(warrantyId) { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<WarrantyConfirm?>(null) }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { scope.launch { snackbarHostState.showSnackbar(it) }; viewModel.consumeSnackbar() }
    }
    LaunchedEffect(uiState.deleted) { if (uiState.deleted) navController.popBackStack() }

    fun openSigning() {
        signatureState.clear()
        accepted = false
        panel = WarrantyPanel.Sign
    }
    val backToCertificate = { panel = WarrantyPanel.Certificate }
    BackHandler(enabled = panel != WarrantyPanel.Certificate, onBack = backToCertificate)

    val warranty = uiState.warranty
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            when {
                warranty != null && panel == WarrantyPanel.Sign -> WarrantySignContent(
                    warranty = warranty,
                    signatureState = signatureState,
                    accepted = accepted,
                    onAcceptedChange = { accepted = it },
                    saving = uiState.actionInProgress,
                    onBack = backToCertificate,
                    onSave = { signatureState.exportPngBase64()?.let { viewModel.signWarranty(it, backToCertificate) } }
                )

                warranty != null && panel == WarrantyPanel.Claim -> WarrantyClaimContent(
                    warranty = warranty,
                    products = uiState.products,
                    saving = uiState.actionInProgress,
                    onBack = backToCertificate,
                    onSave = { claim ->
                        viewModel.createClaim(claim.reason, claim.product, claim.variant, claim.quantity, claim.laborCost, backToCertificate)
                    }
                )

                else -> WarrantyCertificateContent(
                    uiState = uiState,
                    actions = WarrantyActions(
                        onBack = { navController.popBackStack() },
                        onRetry = viewModel::load,
                        onWhatsApp = {
                            val url = warranty?.publicUrl()
                            if (warranty != null && url != null) {
                                context.openWhatsApp(warranty.customerPhone, "Hola ${warranty.customerName}! Aquí está tu garantía digital oficial de Rodvar LED: $url")
                            }
                        },
                        onSign = { openSigning() },
                        onClaim = { panel = WarrantyPanel.Claim },
                        onPhotos = { warranty?.let { navController.navigate(Screen.InstallationMedia.of(it.installationId)) } },
                        onCopyLink = {
                            warranty?.publicUrl()?.let {
                                clipboard.setText(AnnotatedString(it))
                                scope.launch { snackbarHostState.showSnackbar("Enlace copiado.") }
                            }
                        },
                        onSignAgain = { confirm = WarrantyConfirm.SignAgain },
                        onRevoke = { confirm = WarrantyConfirm.Revoke },
                        onDelete = { confirm = WarrantyConfirm.Delete }
                    )
                )
            }
        }
        SnackbarHost(snackbarHostState)
    }

    when (confirm) {
        WarrantyConfirm.Revoke -> ConfirmDialog(
            title = "¿Anular la garantía?",
            message = "La garantía dejará de valer.",
            confirmLabel = "Anular",
            isDanger = true,
            onConfirm = { confirm = null; viewModel.revoke() },
            onDismiss = { confirm = null }
        )
        WarrantyConfirm.SignAgain -> ConfirmDialog(
            title = "¿Firmar otra vez?",
            message = "Se borra la firma de ahora y tu cliente firma de nuevo.",
            confirmLabel = "Borrar firma",
            onConfirm = { confirm = null; viewModel.resetSignature { openSigning() } },
            onDismiss = { confirm = null }
        )
        WarrantyConfirm.Delete -> ConfirmDialog(
            title = "¿Borrar la garantía?",
            message = "Se borra para siempre y no se puede deshacer.",
            confirmLabel = "Borrar",
            isDanger = true,
            onConfirm = { confirm = null; viewModel.delete() },
            onDismiss = { confirm = null }
        )
        null -> Unit
    }
}

// ---------- Certificado ----------

@Composable
fun WarrantyCertificateContent(uiState: WarrantyDetailUiState, actions: WarrantyActions) {
    val warranty = uiState.warranty
    var showMore by rememberSaveable { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Su garantía", onBack = actions.onBack)
        when {
            warranty == null && uiState.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            warranty == null -> ErrorState(
                uiState.error ?: "No pude abrir esta garantía.",
                onRetry = actions.onRetry,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            else -> {
                val state = warranty.state()
                val url = warranty.publicUrl()
                val canSign = state == WarrantyState.Unsigned
                val canSend = url != null && warranty.customerPhone.isNotBlank() && warranty.customerPhone != "N/A"

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Certificate(warranty, state, qrContent = url ?: "RODVAR_WARRANTY_${warranty.folio}", onShowQr = { showQr = true })

                    warranty.items.forEach { item ->
                        ListCard(
                            title = "${item.quantity} × ${item.productName}",
                            subtitle = "${item.warrantyMonths} meses con Rodvar · ${item.manufacturerWarrantyMonths} de fábrica",
                            leading = { IconTile(Icons.Outlined.Lightbulb, tone = Tone.Amber, size = 44.dp) }
                        )
                    }
                    if (!warranty.notes.isNullOrBlank()) {
                        ListCard(
                            title = warranty.notes,
                            subtitle = "Notas",
                            leading = { IconTile(Icons.Outlined.StickyNote2, tone = Tone.Gray, size = 44.dp) }
                        )
                    }
                    ListCard(
                        title = "Ver fotos del trabajo",
                        onClick = actions.onPhotos,
                        leading = { IconTile(Icons.Outlined.PhotoLibrary, size = 44.dp) },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = RodvarTextSecondary) }
                    )
                    BigButton("El foco falló: usar garantía", actions.onClaim, icon = Icons.Filled.Build, style = BigButtonStyle.Soft, height = 56.dp)

                    if (warranty.claims.isNotEmpty()) {
                        SectionTitle("Veces que se usó (${warranty.claims.size})")
                        warranty.claims.forEach { ClaimRow(it) }
                    }

                    ExpandRow(
                        text = "Más opciones",
                        expanded = showMore,
                        onClick = { showMore = !showMore },
                        icon = if (showMore) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore
                    )
                    if (showMore) {
                        MoreOptions(
                            canCopy = url != null,
                            canSignAgain = state == WarrantyState.Signed,
                            canRevoke = warranty.isActive,
                            busy = uiState.actionInProgress,
                            actions = actions
                        )
                    }
                }

                BottomDock {
                    if (canSign) BigButton("Que firme tu cliente", actions.onSign, icon = Icons.Outlined.Draw)
                    if (canSend) {
                        BigButton("Mandar por WhatsApp", actions.onWhatsApp, icon = Icons.Outlined.Chat, style = BigButtonStyle.Money, height = if (canSign) 56.dp else 64.dp)
                    }
                }
            }
        }
    }

    if (showQr && warranty != null) {
        Dialog(onDismissRequest = { showQr = false }) {
            SoftCard(onClick = { showQr = false }, color = Color.White, padding = 20.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    QrCodeImage(content = warranty.publicUrl() ?: "RODVAR_WARRANTY_${warranty.folio}", sizeDp = 220.dp)
                    Text(warranty.folio, style = MaterialTheme.typography.titleLarge)
                    Text("Toca para cerrar", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun Certificate(warranty: WarrantyDetail, state: WarrantyState, qrContent: String, onShowQr: () -> Unit) {
    SoftCard(color = RodvarNight, contentColor = Color.White) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Pill(
                    if (state == WarrantyState.Signed) "Activa y firmada" else state.label,
                    tone = state.tone,
                    icon = if (state == WarrantyState.Signed) Icons.Filled.Check else null
                )
                Text(
                    warranty.customerName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 25.sp, lineHeight = 29.sp),
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(warranty.vehicleInfo, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB9C6EA))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = "Ver el código en grande", onClick = onShowQr)
            ) {
                QrCodeImage(content = qrContent, sizeDp = 68.dp)
            }
        }
        Canvas(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).height(2.dp)) {
            drawLine(
                color = RodvarNightBorder,
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = size.height,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
            )
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            CertificateFact(
                if (state == WarrantyState.Expired) "Venció el" else "Vale hasta",
                formatLongDate(warranty.warrantyEnd),
                Alignment.Start
            )
            CertificateFact("Folio", warranty.folio, Alignment.End)
        }
    }
}

@Composable
private fun CertificateFact(label: String, value: String, alignment: Alignment.Horizontal) {
    Column(horizontalAlignment = alignment) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = RodvarLed)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
    }
}

@Composable
private fun ClaimRow(claim: WarrantyClaim) {
    val pieces = claim.productName?.let { "${claim.quantity} × $it" } ?: "Solo mano de obra"
    val date = claim.createdAt?.let { " · ${formatLongDate(it)}" }.orEmpty()
    ListCard(
        title = claim.reason,
        subtitle = "${claim.folio}$date\n$pieces",
        leading = { IconTile(Icons.Filled.Build, tone = Tone.Gray, size = 42.dp) },
        trailing = {
            Text(formatMoney(claim.totalCost ?: 0.0), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = Tone.Red.content)
        }
    )
}

@Composable
private fun MoreOptions(canCopy: Boolean, canSignAgain: Boolean, canRevoke: Boolean, busy: Boolean, actions: WarrantyActions) {
    val options = buildList {
        if (canCopy) add(WarrantyOption("Copiar enlace", Icons.Filled.ContentCopy, BigButtonStyle.White, actions.onCopyLink))
        if (canSignAgain) add(WarrantyOption("Firmar otra vez", Icons.Filled.Edit, BigButtonStyle.White, actions.onSignAgain))
        if (canRevoke) add(WarrantyOption("Anular", Icons.Outlined.Close, BigButtonStyle.Danger, actions.onRevoke))
        add(WarrantyOption("Borrar", Icons.Filled.Delete, BigButtonStyle.Danger, actions.onDelete))
    }
    options.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { option ->
                BigButton(option.label, option.onClick, Modifier.weight(1f), icon = option.icon, style = option.style, enabled = !busy, height = 52.dp)
            }
        }
    }
}

private data class WarrantyOption(val label: String, val icon: ImageVector, val style: BigButtonStyle, val onClick: () -> Unit)

// ---------- Firmar ----------

@Composable
fun WarrantySignContent(
    warranty: WarrantyDetail,
    signatureState: SignaturePadState,
    accepted: Boolean,
    onAcceptedChange: (Boolean) -> Unit,
    saving: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Que firme aquí", subtitle = "${warranty.customerName} · ${warranty.folio}", onBack = onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            SignatureBox(signatureState, warranty.customerName, Modifier.fillMaxWidth().weight(1f, fill = false).height(260.dp))
            SwitchRow(
                title = "Acepta la garantía",
                subtitle = "Está de acuerdo con las condiciones de Rodvar LED",
                checked = accepted,
                onCheckedChange = onAcceptedChange
            )
        }
        BottomDock {
            BigButton(
                text = when {
                    !signatureState.hasSignature -> "Falta la firma"
                    !accepted -> "Falta que acepte"
                    else -> "Guardar firma"
                },
                onClick = onSave,
                icon = Icons.Filled.Check,
                style = BigButtonStyle.Money,
                enabled = signatureState.hasSignature && accepted,
                loading = saving
            )
        }
    }
}

// ---------- Usar la garantía ----------

data class ClaimDraft(
    val reason: String,
    val product: ProductDetail?,
    val variant: BulbTypeVariant?,
    val quantity: Int,
    val laborCost: Double
)

private const val OTHER_PROBLEM = "Otra cosa"

private val PROBLEMS = listOf(
    "No prende" to Icons.Outlined.Close,
    "Parpadea" to Icons.Outlined.FlashOn,
    "Alumbra poco" to Icons.Outlined.Lightbulb,
    OTHER_PROBLEM to Icons.Filled.Edit
)

@Composable
fun WarrantyClaimContent(
    warranty: WarrantyDetail,
    products: List<ProductDetail>,
    saving: Boolean,
    onBack: () -> Unit,
    onSave: (ClaimDraft) -> Unit
) {
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    var detail by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var laborCost by rememberSaveable { mutableDoubleStateOf(0.0) }
    var product by remember { mutableStateOf<ProductDetail?>(null) }
    var variant by remember { mutableStateOf<BulbTypeVariant?>(null) }
    var touchedProduct by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }

    // Se propone el foco de la garantía solo si no hay que adivinar la medida.
    LaunchedEffect(products) {
        if (!touchedProduct && product == null) {
            val installed = warranty.items.singleOrNull()?.productName
            product = products.firstOrNull { it.name == installed && it.variants.isEmpty() }
        }
    }

    val state = warranty.state()
    val reason = when {
        problem == null -> ""
        problem == OTHER_PROBLEM -> detail.trim()
        detail.isBlank() -> problem.orEmpty()
        else -> "$problem: ${detail.trim()}"
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader("Usar la garantía", subtitle = "${warranty.customerName} · ${warranty.folio}", onBack = onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            if (state == WarrantyState.Voided || state == WarrantyState.Expired) {
                NoticeCard(if (state == WarrantyState.Voided) "Ojo: esta garantía está anulada." else "Ojo: esta garantía ya venció.")
            }
            SectionTitle("¿Qué le pasó?")
            PROBLEMS.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (label, icon) ->
                        BigOption(problem == label, icon, label, { problem = label }, Modifier.weight(1f), minHeight = 88.dp)
                    }
                }
            }
            if (problem != null) {
                BigField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = if (problem == OTHER_PROBLEM) "Cuéntame qué pasó" else "Algo más (opcional)",
                    singleLine = false
                )
            }

            SectionTitle("¿Le cambiaste el foco?")
            ClaimProduct(
                product = product,
                variant = variant,
                quantity = quantity,
                onQuantityChange = { quantity = it },
                onPick = { picking = true },
                onRemove = { product = null; variant = null; touchedProduct = true; quantity = 1 }
            )
            MoneyField(value = laborCost, onValueChange = { laborCost = it }, label = "Mano de obra que te costó")
            Text(
                "Si cambias el foco, se descuenta de tus existencias. El costo se anota en tus ganancias.",
                style = MaterialTheme.typography.bodyMedium,
                color = RodvarTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        BottomDock {
            BigButton(
                text = when {
                    problem == null -> "Elige qué le pasó"
                    reason.isBlank() -> "Cuéntame qué pasó"
                    else -> "Registrar el cambio"
                },
                onClick = { onSave(ClaimDraft(reason, product, variant, quantity, laborCost)) },
                icon = Icons.Filled.Check,
                enabled = reason.isNotBlank(),
                loading = saving
            )
        }
    }

    if (picking) {
        ProductPickerSheet(
            products = products,
            countOf = { _, _ -> 0 },
            onPick = { picked, pickedVariant ->
                product = picked
                variant = pickedVariant
                touchedProduct = true
                picking = false
            },
            onDismiss = { picking = false },
            title = "¿Qué foco le pusiste?",
            onlyInStock = false
        )
    }
}

@Composable
private fun ClaimProduct(
    product: ProductDetail?,
    variant: BulbTypeVariant?,
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
    onPick: () -> Unit,
    onRemove: () -> Unit
) {
    if (product == null) {
        BigButton("Elegir el foco que le puse", onPick, icon = Icons.Outlined.Lightbulb, style = BigButtonStyle.White, height = 56.dp)
        return
    }
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                variant?.let { Text(it.bulbTypeName, style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary) }
            }
            CountStepper(
                value = quantity,
                onMinus = { onQuantityChange(quantity - 1) },
                onPlus = { onQuantityChange(quantity + 1) },
                what = "foco",
                canMinus = quantity > 1
            )
        }
        Row {
            BigButton("Cambiar foco", onPick, Modifier.weight(1f), style = BigButtonStyle.Ghost, height = 48.dp)
            BigButton("No le cambié", onRemove, Modifier.weight(1f), style = BigButtonStyle.GhostDanger, height = 48.dp)
        }
    }
}
