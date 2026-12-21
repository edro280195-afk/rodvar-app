package com.rodvarled.admin.ui.ads

import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.AdChannel
import com.rodvarled.admin.data.remote.dto.AdContent
import com.rodvarled.admin.data.remote.dto.AdDraftRequest
import com.rodvarled.admin.data.remote.dto.AdKind
import com.rodvarled.admin.data.remote.dto.AdMarker
import com.rodvarled.admin.data.remote.dto.AdMedia
import com.rodvarled.admin.data.remote.dto.AdMediaOption
import com.rodvarled.admin.data.remote.dto.AdPreview
import com.rodvarled.admin.data.remote.dto.AdStatus
import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.PriceRule
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.ReviewDto
import com.rodvarled.admin.data.remote.dto.SaveAdContentRequest
import com.rodvarled.admin.data.remote.dto.SaveAdMediaRequest
import com.rodvarled.admin.data.remote.dto.SaveAdStatusRequest
import com.rodvarled.admin.data.repository.AdsRepository
import com.rodvarled.admin.data.repository.CatalogRepository
import com.rodvarled.admin.data.repository.PricingRepository
import com.rodvarled.admin.data.repository.ReviewsRepository
import com.rodvarled.admin.data.repository.StrategyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que se manda al menú de compartir: el texto, las fotos ya bajadas y cuántas fallaron. */
data class ShareData(val text: String, val uris: List<Uri>, val extensions: List<String>, val failed: Int)

data class AdEditorUiState(
    val isLoading: Boolean = true,
    val pieceId: Int? = null,
    val title: String = "",
    val kind: String = AdKind.PRODUCT,
    val channel: String = AdChannel.WHATSAPP,
    val status: String = AdStatus.DRAFT,
    val body: TextFieldValue = TextFieldValue(""),
    val callToAction: String = "",
    val productId: Int? = null,
    val productName: String? = null,
    val comboId: Int? = null,
    val comboName: String? = null,
    val priceRuleId: Int? = null,
    val priceRuleName: String? = null,
    val reviewId: Int? = null,
    val reviewLabel: String? = null,
    val publishedOn: String? = null,
    val notes: String = "",
    val media: List<AdMedia> = emptyList(),
    /** Lo que el borrador dejó fuera y por qué. */
    val hints: List<String> = emptyList(),
    val preview: AdPreview? = null,
    val isDrafting: Boolean = false,
    val isSaving: Boolean = false,
    val isSharing: Boolean = false,
    val products: List<ProductDetail> = emptyList(),
    val combos: List<Combo> = emptyList(),
    val rules: List<PriceRule> = emptyList(),
    val reviews: List<ReviewDto> = emptyList(),
    val markers: List<AdMarker> = emptyList(),
    val mediaOptions: List<AdMediaOption> = emptyList(),
    val isLoadingMedia: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val deleted: Boolean = false,
    val shareData: ShareData? = null,
    /** Hay cambios sin guardar. */
    val dirty: Boolean = false
) {
    val isEditing: Boolean get() = pieceId != null
    val canDraft: Boolean get() = canDraft(kind, productId, comboId, priceRuleId, reviewId)

    /** Lo que el dueño va a copiar: el texto ya con los datos de hoy (lo arma el servidor). */
    val finalText: String get() = preview?.text.orEmpty()
}

@HiltViewModel
class AdEditorViewModel @Inject constructor(
    private val repository: AdsRepository,
    private val catalogRepository: CatalogRepository,
    private val strategyRepository: StrategyRepository,
    private val pricingRepository: PricingRepository,
    private val reviewsRepository: ReviewsRepository,
    private val shareHelper: AdShareHelper,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val editingId: Int? = savedStateHandle.get<Int>("id")?.takeIf { it > 0 }
    private val startKind: String? = savedStateHandle.get<String>("kind")?.takeIf { it in AdKind.ALL }
    private val startProductId: Int? = savedStateHandle.get<Int>("productId")?.takeIf { it > 0 }
    private val startComboId: Int? = savedStateHandle.get<Int>("comboId")?.takeIf { it > 0 }
    private val startRuleId: Int? = savedStateHandle.get<Int>("ruleId")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(AdEditorUiState(pieceId = editingId))
    val uiState = _uiState.asStateFlow()
    private var previewJob: Job? = null

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val products = catalogRepository.getProducts().getOrNull().orEmpty().filter { it.isActive }.sortedBy { it.name }
            val combos = strategyRepository.getCombos().getOrNull().orEmpty().filter { it.isActive }.sortedBy { it.name }
            val markers = repository.markers().getOrNull().orEmpty()
            _uiState.value = _uiState.value.copy(products = products, combos = combos, markers = markers)

            if (editingId != null) {
                repository.get(editingId)
                    .onSuccess { applyPiece(it) }
                    .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
                return@launch
            }

            // Pieza nueva: puede venir con tipo y vínculos ya elegidos (desde "Qué conviene anunciar").
            val kind = startKind ?: AdKind.PRODUCT
            val product = products.firstOrNull { it.id == startProductId }
            val combo = combos.firstOrNull { it.id == startComboId }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                kind = kind,
                productId = product?.id,
                productName = product?.name,
                comboId = combo?.id,
                comboName = combo?.name,
                priceRuleId = startRuleId
            )
            if (startProductId != null) loadRules(startProductId)
            if (kind == AdKind.REVIEW) loadReviews()
            if (canDraft(kind, product?.id, combo?.id, startRuleId, null) && startKind != null) makeDraft()
        }
    }

    private fun applyPiece(piece: AdContent) {
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            pieceId = piece.id,
            title = piece.title,
            kind = piece.kind,
            channel = piece.channel,
            status = piece.status,
            body = TextFieldValue(piece.body, TextRange(piece.body.length)),
            callToAction = piece.callToAction.orEmpty(),
            productId = piece.productId,
            productName = piece.productName,
            comboId = piece.comboId,
            comboName = piece.comboName,
            priceRuleId = piece.priceRuleId,
            priceRuleName = piece.priceRuleName,
            reviewId = piece.reviewId,
            publishedOn = piece.publishedOn,
            notes = piece.notes.orEmpty(),
            media = piece.media,
            preview = AdPreview(piece.text, piece.missingMarkers, piece.unknownMarkers, piece.review, piece.topSeverity),
            dirty = false
        )
        piece.productId?.let { loadRules(it) }
        if (piece.kind == AdKind.REVIEW) loadReviews()
    }

    // ------------------------------------------------------------------ campos

    /** Aplica un cambio y marca la pieza como sin guardar; [refreshPreview] pide la vista previa al servidor si el cambio la afecta. */
    private fun edit(refreshPreview: Boolean = true, block: AdEditorUiState.() -> AdEditorUiState) {
        _uiState.value = _uiState.value.block().copy(dirty = true, message = null, error = null)
        if (refreshPreview) schedulePreview()
    }

    fun onTitle(value: String) { edit(refreshPreview = false) { copy(title = value.take(120)) } }

    fun onBody(value: TextFieldValue) {
        val changed = value.text != _uiState.value.body.text
        _uiState.value = _uiState.value.copy(body = value, dirty = _uiState.value.dirty || changed, message = null)
        if (changed) schedulePreview()
    }

    fun onCallToAction(value: String) { edit { copy(callToAction = value.take(300)) } }

    fun onNotes(value: String) { edit(refreshPreview = false) { copy(notes = value.take(1000)) } }

    fun onChannel(channel: String) { edit { copy(channel = channel) } }

    fun onStatus(status: String) {
        edit {
            copy(
                status = status,
                publishedOn = if (status == AdStatus.PUBLISHED && publishedOn == null) null else publishedOn
            )
        }
    }

    fun onPublishedOn(date: String?) { edit { copy(publishedOn = date) } }

    /** Cambia el tipo y suelta lo que ese tipo ya no usa. */
    fun onKind(kind: String) {
        edit {
            copy(
                kind = kind,
                productId = if (needsProduct(kind)) productId else null,
                productName = if (needsProduct(kind)) productName else null,
                priceRuleId = if (needsRule(kind)) priceRuleId else null,
                priceRuleName = if (needsRule(kind)) priceRuleName else null,
                comboId = if (needsCombo(kind)) comboId else null,
                comboName = if (needsCombo(kind)) comboName else null,
                reviewId = if (needsReview(kind)) reviewId else null,
                reviewLabel = if (needsReview(kind)) reviewLabel else null,
                rules = if (needsProduct(kind)) rules else emptyList()
            )
        }
        if (needsReview(kind)) loadReviews()
    }

    fun onProduct(product: ProductDetail) {
        edit { copy(productId = product.id, productName = product.name, priceRuleId = null, priceRuleName = null, rules = emptyList(), mediaOptions = emptyList()) }
        loadRules(product.id)
    }

    fun onRule(rule: PriceRule) {
        val product = _uiState.value.products.firstOrNull { it.id == rule.productId }
        edit { copy(priceRuleId = rule.id, priceRuleName = rule.name, productId = rule.productId, productName = product?.name ?: rule.productName) }
    }

    fun onCombo(combo: Combo) { edit { copy(comboId = combo.id, comboName = combo.name) } }

    fun onReview(review: ReviewDto) {
        edit { copy(reviewId = review.id, reviewLabel = "${review.customerName} · ${review.rating} de 5") }
    }

    private fun loadRules(productId: Int) {
        viewModelScope.launch {
            val rules = pricingRepository.getRules(productId).getOrNull().orEmpty()
                .filter { it.customerId == null && it.ruleType == "Promotion" }
            if (_uiState.value.productId == productId) _uiState.value = _uiState.value.copy(rules = rules)
        }
    }

    private fun loadReviews() {
        if (_uiState.value.reviews.isNotEmpty()) return
        viewModelScope.launch {
            val reviews = reviewsRepository.getAll().getOrNull().orEmpty().filter { it.isApproved }
            _uiState.value = _uiState.value.copy(reviews = reviews)
        }
    }

    // ------------------------------------------------------------------ marcadores

    /** Escribe el marcador donde está el cursor. */
    fun insertMarker(name: String) {
        val value = _uiState.value.body
        val edit = insertAtCursor(value.text, value.selection.start, value.selection.end, markerTag(name))
        onBody(TextFieldValue(edit.text, TextRange(edit.cursor)))
    }

    // ------------------------------------------------------------------ borrador

    /** Arma el texto, la llamada a la acción y las fotos sugeridas solo con datos que existen. */
    fun makeDraft() {
        val state = _uiState.value
        if (state.isDrafting || !state.canDraft) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDrafting = true, error = null, message = null)
            val request = AdDraftRequest(
                kind = state.kind,
                channel = state.channel,
                productId = state.productId,
                comboId = state.comboId,
                priceRuleId = state.priceRuleId,
                reviewId = state.reviewId,
                galleryItemId = null
            )
            repository.draft(request)
                .onSuccess { draft ->
                    val current = _uiState.value
                    _uiState.value = current.copy(
                        isDrafting = false,
                        title = current.title.ifBlank { draft.title },
                        body = TextFieldValue(draft.body, TextRange(draft.body.length)),
                        callToAction = draft.callToAction.orEmpty(),
                        productId = draft.productId ?: current.productId,
                        productName = current.productName ?: current.products.firstOrNull { it.id == draft.productId }?.name,
                        comboId = draft.comboId ?: current.comboId,
                        priceRuleId = draft.priceRuleId ?: current.priceRuleId,
                        reviewId = draft.reviewId ?: current.reviewId,
                        media = draft.media.map {
                            AdMedia(
                                source = it.source, sourceId = it.sourceId, kind = it.kind, url = it.url,
                                thumbnailUrl = it.thumbnailUrl, caption = it.label, clientConsent = false, isClientPhoto = it.isClientPhoto
                            )
                        },
                        hints = draft.hints,
                        dirty = true
                    )
                    if (draft.productId != null && current.rules.isEmpty()) loadRules(draft.productId)
                    schedulePreview(immediate = true)
                }
                .onFailure { _uiState.value = _uiState.value.copy(isDrafting = false, error = it.toUserMessage()) }
        }
    }

    // ------------------------------------------------------------------ fotos

    /** Carga las fotos que se pueden elegir (del producto, de la galería y de las instalaciones). */
    fun loadMediaOptions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingMedia = true)
            repository.mediaOptions(_uiState.value.productId)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoadingMedia = false, mediaOptions = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoadingMedia = false, error = it.toUserMessage()) }
        }
    }

    fun toggleMedia(option: AdMediaOption) {
        val key = mediaKey(option.source, option.sourceId, option.url)
        val selected = _uiState.value.media
        if (selected.any { it.key == key }) {
            edit { copy(media = media.filterNot { it.key == key }) }
        } else if (selected.size >= MAX_AD_MEDIA) {
            _uiState.value = _uiState.value.copy(error = "Una pieza lleva hasta $MAX_AD_MEDIA fotos o videos.")
        } else {
            edit {
                copy(
                    media = media + AdMedia(
                        source = option.source, sourceId = option.sourceId, kind = option.kind, url = option.url,
                        thumbnailUrl = option.thumbnailUrl, caption = option.label, clientConsent = false, isClientPhoto = option.isClientPhoto
                    )
                )
            }
        }
    }

    fun removeMedia(key: String) { edit { copy(media = media.filterNot { it.key == key }) } }

    fun setConsent(key: String, consent: Boolean) {
        edit { copy(media = media.map { if (it.key == key) it.copy(clientConsent = consent) else it }) }
    }

    // ------------------------------------------------------------------ vista previa

    private fun schedulePreview(immediate: Boolean = false) {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            if (!immediate) delay(600)
            repository.preview(_uiState.value.toRequest())
                .onSuccess { _uiState.value = _uiState.value.copy(preview = it) }
        }
    }

    private fun AdEditorUiState.toRequest(): SaveAdContentRequest = SaveAdContentRequest(
        title = title.trim().ifBlank { defaultTitle(kind, channel, comboName ?: productName) },
        kind = kind,
        channel = channel,
        status = status,
        body = body.text,
        callToAction = callToAction.trim().ifBlank { null },
        productId = productId,
        comboId = comboId,
        priceRuleId = priceRuleId,
        reviewId = reviewId,
        publishedOn = publishedOn,
        notes = notes.trim().ifBlank { null },
        media = media.map {
            SaveAdMediaRequest(
                source = it.source, sourceId = it.sourceId, kind = it.kind, url = it.url,
                thumbnailUrl = it.thumbnailUrl, caption = it.caption, clientConsent = it.clientConsent
            )
        }
    )

    // ------------------------------------------------------------------ guardar

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, error = null, message = null)
            val request = state.toRequest()
            val result = if (state.pieceId == null) repository.create(request) else repository.update(state.pieceId, request)
            result
                .onSuccess {
                    applyPiece(it)
                    _uiState.value = _uiState.value.copy(isSaving = false, message = "Pieza guardada")
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }

    /** Pasa la pieza a su siguiente punto (de borrador a lista, de lista a publicada) y la guarda. */
    fun advanceStatus() {
        val next = when (_uiState.value.status) {
            AdStatus.DRAFT -> AdStatus.READY
            AdStatus.READY -> AdStatus.PUBLISHED
            else -> return
        }
        val state = _uiState.value
        _uiState.value = state.copy(status = next)
        if (state.pieceId == null || state.dirty) save() else setStatusOnServer(state.pieceId, next)
    }

    fun archive() {
        val id = _uiState.value.pieceId
        _uiState.value = _uiState.value.copy(status = AdStatus.ARCHIVED)
        if (id == null || _uiState.value.dirty) save() else setStatusOnServer(id, AdStatus.ARCHIVED)
    }

    private fun setStatusOnServer(id: Int, status: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, error = null)
            repository.setStatus(id, SaveAdStatusRequest(status, _uiState.value.publishedOn))
                .onSuccess {
                    applyPiece(it)
                    _uiState.value = _uiState.value.copy(isSaving = false, message = "Pasó a ${it.status}")
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }

    fun delete() {
        val id = _uiState.value.pieceId ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, error = null)
            repository.delete(id)
                .onSuccess { _uiState.value = _uiState.value.copy(isSaving = false, deleted = true) }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }

    // ------------------------------------------------------------------ copiar y compartir

    fun onCopied() { _uiState.value = _uiState.value.copy(message = "Texto copiado") }

    /** Baja las fotos a la caché y deja todo listo para el menú de compartir. Sin fotos, solo manda el texto. */
    fun share() {
        val state = _uiState.value
        if (state.isSharing) return
        if (state.media.isEmpty()) {
            _uiState.value = state.copy(shareData = ShareData(state.finalText, emptyList(), emptyList(), 0))
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSharing = true, error = null)
            val prepared = shareHelper.prepare(state.media)
            _uiState.value = _uiState.value.copy(
                isSharing = false,
                shareData = ShareData(state.finalText, prepared.uris, prepared.extensions, prepared.failed)
            )
        }
    }

    fun shareHandled(failed: Int) {
        _uiState.value = _uiState.value.copy(
            shareData = null,
            message = if (failed > 0) "No se pudieron bajar $failed archivo(s); se compartió lo demás." else _uiState.value.message
        )
    }

    fun dismissMessage() { _uiState.value = _uiState.value.copy(message = null, error = null) }
}
