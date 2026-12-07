package com.rodvarled.admin.ui.appointments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.pricing.listPriceFor
import com.rodvarled.admin.core.util.PhoneUtils
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.BulbTypeVariant
import com.rodvarled.admin.data.remote.dto.CreateAppointmentRequest
import com.rodvarled.admin.data.remote.dto.CreateQuoteItemRequest
import com.rodvarled.admin.data.remote.dto.CustomerLookup
import com.rodvarled.admin.data.remote.dto.DEFAULT_HOME_VISIT_FEE
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.SERVICE_TYPE_INSTALLATION
import com.rodvarled.admin.data.remote.dto.SERVICE_TYPE_REVISION
import com.rodvarled.admin.data.remote.dto.UpdateAppointmentRequest
import com.rodvarled.admin.data.repository.AddressSuggestion
import com.rodvarled.admin.data.repository.AppointmentsRepository
import com.rodvarled.admin.data.repository.CatalogRepository
import com.rodvarled.admin.data.repository.CustomersRepository
import com.rodvarled.admin.data.repository.GooglePlacesRepository
import com.rodvarled.admin.data.repository.SettingsRepository
import com.rodvarled.admin.data.repository.VehiclesRepository
import com.rodvarled.admin.data.repository.QuotesRepository
import com.rodvarled.admin.ui.components.VehicleSearcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

val APPOINTMENT_SOURCES = listOf("Web", "WhatsApp", "Facebook", "Llamada", "Recomendación", "Local")
val APPOINTMENT_STATUSES = listOf("Pendiente", "Confirmada", "Instalada", "Cancelada")

/** Horas más comunes para agendar con un toque. */
val QUICK_APPOINTMENT_HOURS = listOf(9, 10, 11, 12, 13, 15, 16, 17, 18)

/** Producto elegido para la cita. `bulbTypeId` es el id de la variante (el que usa la API como `productBulbTypeId`). */
data class SelectedProduct(
    val product: ProductDetail,
    val quantity: Int,
    val bulbTypeId: Int? = null,
    val inventoryUnitCodes: List<String> = emptyList()
) {
    val variant: BulbTypeVariant? get() = bulbTypeId?.let { id -> product.variants.firstOrNull { it.id == id } }
    val unitPrice: Double get() = product.listPriceFor(variant)
}

data class AppointmentFormUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,

    val customerName: String = "",
    val customerPhone: String = "",
    /** Lo que se escribe para encontrar a un cliente que ya existe. */
    val customerQuery: String = "",
    /** Si el servicio es en casa del cliente (si no, es en el taller y no se manda dirección). */
    val atHome: Boolean = false,
    /** Enlace de WhatsApp que hay que abrir tras "Guardar y avisar al cliente". */
    val whatsAppUrlToOpen: String? = null,
    val deleted: Boolean = false,
    val customerSuggestions: List<CustomerLookup> = emptyList(),
    val source: String = "Local",
    val status: String = "Pendiente",
    val originalStatus: String = "Pendiente",
    val completeInstallationAppointmentId: Int? = null,
    val quoteId: Int? = null,
    /** "Instalacion" o "Revision" (visita a domicilio sin instalar productos, con costo). */
    val serviceType: String = SERVICE_TYPE_INSTALLATION,
    /** Tarifa general vigente de la revisión y la que se acordó para esta cita. */
    val homeVisitFee: Double = DEFAULT_HOME_VISIT_FEE,
    val visitFee: Double = DEFAULT_HOME_VISIT_FEE,
    val requestedDate: String = "",
    val requestedTime: String = "",
    val durationMinutes: Int = 120,
    val technicianName: String = "",
    val serviceBayName: String = "",
    val cancellationReason: String = "",
    val notes: String = "",
    val serviceAddress: String = "",
    val serviceLatitude: Double? = null,
    val serviceLongitude: Double? = null,
    val googlePlaceId: String? = null,
    val addressSuggestions: List<AddressSuggestion> = emptyList(),
    val isAddressSearching: Boolean = false,
    val addressError: String? = null,

    val availableProducts: List<ProductDetail> = emptyList(),
    val selectedProducts: List<SelectedProduct> = emptyList()
) {
    val total: Double get() = selectedProducts.sumOf { it.unitPrice * it.quantity }
    val isRevision: Boolean get() = serviceType == SERVICE_TYPE_REVISION
}

@HiltViewModel
class AppointmentFormViewModel @Inject constructor(
    private val appointmentsRepository: AppointmentsRepository,
    private val customersRepository: CustomersRepository,
    vehiclesRepository: VehiclesRepository,
    private val catalogRepository: CatalogRepository,
    private val googlePlacesRepository: GooglePlacesRepository,
    private val settingsRepository: SettingsRepository,
    private val quotesRepository: QuotesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppointmentFormUiState())
    val uiState = _uiState.asStateFlow()

    /** Búsqueda de vehículo por texto ("civic 2018"). */
    val vehicleSearcher = VehicleSearcher(viewModelScope, vehiclesRepository)

    private var editingId: Int? = null
    private var addressSearchJob: Job? = null
    private var customerLookupJob: Job? = null

    init {
        loadProducts()
        loadHomeVisitFee()
    }

    private fun loadHomeVisitFee() {
        viewModelScope.launch {
            val fee = settingsRepository.getHomeVisitFee()
            val state = _uiState.value
            // Si todavía no se tocó el monto de la revisión, se actualiza a la tarifa vigente.
            _uiState.value = state.copy(
                homeVisitFee = fee,
                visitFee = if (state.visitFee == state.homeVisitFee) fee else state.visitFee
            )
        }
    }

    private var loadedCustomerId: Int? = null

    /** Cita para un cliente que ya existe: llega con su nombre, teléfono y dirección. */
    fun loadForCustomer(id: Int) {
        if (loadedCustomerId == id) return
        loadedCustomerId = id
        viewModelScope.launch {
            customersRepository.getCustomer(id).onSuccess { customer ->
                // Su último vehículo y domicilio de servicio salen del autocompletado.
                val known = customersRepository.lookup(customer.phone).getOrNull()?.firstOrNull { it.id == id }
                pickCustomerSuggestion(known ?: CustomerLookup(id = id, name = customer.name, phone = customer.phone))
            }.onFailure {
                _uiState.value = _uiState.value.copy(error = it.toUserMessage())
            }
        }
    }

    fun loadForEdit(id: Int) {
        editingId = id
        _uiState.value = _uiState.value.copy(isEditMode = true, isLoading = true)
        viewModelScope.launch {
            appointmentsRepository.getAppointment(id)
                .onSuccess { appt ->
                    val quoteItems = appt.quoteId?.let { quoteId ->
                        quotesRepository.getItems(quoteId).getOrNull().orEmpty()
                    }.orEmpty()
                    val selectedProducts = quoteItems.mapNotNull { item ->
                        catalogRepository.getProduct(item.productId).getOrNull()?.let { product ->
                            SelectedProduct(product, item.quantity, item.productBulbTypeId)
                        }
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        customerName = appt.customerName,
                        customerPhone = appt.customerPhone,
                        source = appt.source,
                        status = appt.status,
                        originalStatus = appt.status,
                        serviceType = appt.serviceType,
                        visitFee = appt.visitFeeAmount ?: _uiState.value.homeVisitFee,
                        requestedDate = appt.requestedDate ?: "",
                        requestedTime = appt.requestedTime ?: "",
                        durationMinutes = appt.durationMinutes ?: 120,
                        technicianName = appt.technicianName ?: "",
                        serviceBayName = appt.serviceBayName ?: "",
                        cancellationReason = appt.cancellationReason ?: "",
                        notes = appt.notes ?: "",
                        atHome = appt.isRevision || appt.isAtHome,
                        serviceAddress = appt.serviceAddress ?: "",
                        serviceLatitude = appt.serviceLatitude,
                        serviceLongitude = appt.serviceLongitude,
                        googlePlaceId = appt.googlePlaceId,
                        selectedProducts = selectedProducts,
                        error = if (selectedProducts.size != quoteItems.size) "No se pudieron cargar todos los productos de la cita." else null
                    )
                    // Editar una cita conserva su vehículo: se muestra el que ya tenía.
                    appt.vehicleTrimId?.let { vehicleSearcher.selectKnown(it, appt.vehicleInfo) }
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun loadFromQuote(id: Int) {
        if (_uiState.value.quoteId == id || _uiState.value.isLoading) return
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            val quote = quotesRepository.getQuote(id).getOrElse {
                _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage())
                return@launch
            }
            val items = quotesRepository.getItems(id).getOrElse {
                _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage())
                return@launch
            }
            val selectedProducts = items.mapNotNull { item ->
                catalogRepository.getProduct(item.productId).getOrNull()?.let { product ->
                    SelectedProduct(product, item.quantity, item.productBulbTypeId)
                }
            }

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                quoteId = id,
                customerName = quote.customerName,
                customerPhone = quote.customerPhone,
                requestedDate = LocalDate.now().plusDays(1).toString(),
                notes = "Agendado desde cotización ${quote.folio}",
                selectedProducts = selectedProducts,
                error = if (selectedProducts.size != items.size) "No se pudieron cargar todos los productos de la cotización." else null
            )
            quote.vehicleTrimId?.let { trimId ->
                if (!quote.vehicleInfo.isNullOrBlank()) vehicleSearcher.selectKnown(trimId, quote.vehicleInfo)
            }
        }
    }

    private fun loadProducts() {
        viewModelScope.launch {
            catalogRepository.observeProducts().collect { products ->
                _uiState.value = _uiState.value.copy(availableProducts = products)
            }
        }
        viewModelScope.launch { catalogRepository.refresh() }
    }

    // ----- Cliente -----

    fun onCustomerQueryChange(value: String) {
        _uiState.value = _uiState.value.copy(customerQuery = value)
        lookupCustomers(value, minLength = 2)
    }

    fun onCustomerNameChange(value: String) {
        _uiState.value = _uiState.value.copy(customerName = value)
        lookupCustomers(value, minLength = 2)
    }

    fun onCustomerPhoneChange(value: String) {
        _uiState.value = _uiState.value.copy(customerPhone = value)
        lookupCustomers(value, minLength = 3)
    }

    private fun lookupCustomers(term: String, minLength: Int) {
        customerLookupJob?.cancel()
        if (term.trim().length < minLength) {
            _uiState.value = _uiState.value.copy(customerSuggestions = emptyList())
            return
        }
        customerLookupJob = viewModelScope.launch {
            delay(250)
            customersRepository.lookup(term.trim()).onSuccess {
                _uiState.value = _uiState.value.copy(customerSuggestions = it)
            }
        }
    }

    /** Al elegir un cliente conocido se rellenan solos su nombre, teléfono, último vehículo y domicilio. */
    fun pickCustomerSuggestion(customer: CustomerLookup) {
        customerLookupJob?.cancel()
        val state = _uiState.value
        val fillAddress = state.serviceAddress.isBlank() && !customer.lastServiceAddress.isNullOrBlank()

        _uiState.value = state.copy(
            customerName = customer.name,
            customerPhone = customer.phone,
            customerSuggestions = emptyList(),
            customerQuery = "",
            atHome = state.atHome || fillAddress,
            serviceAddress = if (fillAddress) customer.lastServiceAddress!! else state.serviceAddress,
            serviceLatitude = if (fillAddress) customer.lastServiceLatitude else state.serviceLatitude,
            serviceLongitude = if (fillAddress) customer.lastServiceLongitude else state.serviceLongitude,
            googlePlaceId = if (fillAddress) customer.lastGooglePlaceId else state.googlePlaceId
        )

        if (vehicleSearcher.state.value.selected == null && customer.lastVehicleTrimId != null && !customer.lastVehicleLabel.isNullOrBlank()) {
            vehicleSearcher.selectKnown(customer.lastVehicleTrimId, customer.lastVehicleLabel)
        }
    }

    // ----- Datos de la cita -----

    fun onSourceChange(value: String) { _uiState.value = _uiState.value.copy(source = value.take(50)) }
    fun onStatusChange(value: String) { _uiState.value = _uiState.value.copy(status = value) }
    fun consumeCompletionRequest() { _uiState.value = _uiState.value.copy(completeInstallationAppointmentId = null) }

    fun onServiceTypeChange(value: String) {
        val state = _uiState.value
        if (state.serviceType == value) return
        // Una revisión no lleva productos: se limpian para que no viajen en la cotización.
        _uiState.value = state.copy(
            serviceType = value,
            // La revisión es a domicilio.
            atHome = state.atHome || value == SERVICE_TYPE_REVISION,
            visitFee = if (value == SERVICE_TYPE_REVISION) state.homeVisitFee else state.visitFee,
            selectedProducts = if (value == SERVICE_TYPE_REVISION) emptyList() else state.selectedProducts
        )
    }

    fun onVisitFeeChange(value: Double) { _uiState.value = _uiState.value.copy(visitFee = value) }
    fun onDateChange(value: String) { _uiState.value = _uiState.value.copy(requestedDate = value) }
    fun onTimeChange(value: String) { _uiState.value = _uiState.value.copy(requestedTime = value) }
    fun onDurationChange(value: Int) { _uiState.value = _uiState.value.copy(durationMinutes = value) }
    fun onTechnicianChange(value: String) { _uiState.value = _uiState.value.copy(technicianName = value.take(120)) }
    fun onServiceBayChange(value: String) { _uiState.value = _uiState.value.copy(serviceBayName = value.take(120)) }
    fun onCancellationReasonChange(value: String) { _uiState.value = _uiState.value.copy(cancellationReason = value.take(300)) }
    fun onNotesChange(value: String) { _uiState.value = _uiState.value.copy(notes = value) }

    /** Hoy (0), mañana (1), pasado mañana (2)… */
    fun setDateInDays(days: Long) {
        _uiState.value = _uiState.value.copy(requestedDate = LocalDate.now().plusDays(days).toString())
    }

    fun setHour(hour: Int) {
        _uiState.value = _uiState.value.copy(requestedTime = "%02d:00:00".format(hour))
    }

    // ----- Domicilio -----

    fun onPlaceChange(atHome: Boolean) {
        _uiState.value = _uiState.value.copy(atHome = atHome)
    }

    fun onServiceAddressChange(value: String) {
        _uiState.value = _uiState.value.copy(
            serviceAddress = value,
            serviceLatitude = null,
            serviceLongitude = null,
            googlePlaceId = null,
            addressSuggestions = emptyList(),
            addressError = null
        )
        addressSearchJob?.cancel()
        if (value.trim().length < 3) return

        addressSearchJob = viewModelScope.launch {
            delay(300)
            _uiState.value = _uiState.value.copy(isAddressSearching = true)
            runCatching { googlePlacesRepository.search(value) }
                .onSuccess { suggestions ->
                    _uiState.value = _uiState.value.copy(
                        addressSuggestions = suggestions,
                        isAddressSearching = false
                    )
                }
                .onFailure { exception ->
                    _uiState.value = _uiState.value.copy(
                        addressSuggestions = emptyList(),
                        isAddressSearching = false,
                        addressError = exception.toUserMessage()
                    )
                }
        }
    }

    fun selectAddress(suggestion: AddressSuggestion) {
        addressSearchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            isAddressSearching = true,
            addressSuggestions = emptyList(),
            addressError = null
        )
        viewModelScope.launch {
            runCatching { googlePlacesRepository.getAddress(suggestion.placeId) }
                .onSuccess { address ->
                    _uiState.value = _uiState.value.copy(
                        serviceAddress = address.address.ifBlank { suggestion.fullText },
                        serviceLatitude = address.latitude,
                        serviceLongitude = address.longitude,
                        googlePlaceId = address.placeId,
                        isAddressSearching = false
                    )
                }
                .onFailure { exception ->
                    _uiState.value = _uiState.value.copy(
                        isAddressSearching = false,
                        addressError = exception.toUserMessage()
                    )
                }
        }
    }

    // ----- Productos -----

    /** Agrega una pieza del producto/variante; si ya estaba en la lista, solo suma. */
    fun addProduct(product: ProductDetail, variant: BulbTypeVariant?) {
        val state = _uiState.value
        val existing = state.selectedProducts.firstOrNull { it.product.id == product.id && it.bulbTypeId == variant?.id }
        _uiState.value = state.copy(
            selectedProducts = if (existing != null) {
                state.selectedProducts.map { if (it === existing) it.copy(quantity = it.quantity + 1) else it }
            } else {
                state.selectedProducts + SelectedProduct(product, 1, variant?.id)
            }
        )
    }

    fun changeQuantity(selected: SelectedProduct, quantity: Int) {
        if (quantity < 1) return
        _uiState.value = _uiState.value.let { state ->
            state.copy(selectedProducts = state.selectedProducts.map { if (it === selected) it.copy(quantity = quantity) else it })
        }
    }

    fun removeProduct(selected: SelectedProduct) {
        _uiState.value = _uiState.value.let { state ->
            state.copy(selectedProducts = state.selectedProducts.filterNot { it === selected })
        }
    }

    // ----- Guardar -----

    fun consumeWhatsAppUrl() {
        _uiState.value = _uiState.value.copy(whatsAppUrlToOpen = null, saved = true)
    }

    fun delete() {
        val id = editingId ?: return
        _uiState.value = _uiState.value.copy(isSaving = true, error = null)
        viewModelScope.launch {
            appointmentsRepository.deleteAppointment(id)
                .onSuccess { _uiState.value = _uiState.value.copy(isSaving = false, deleted = true) }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }

    /** Con `notifyCustomer`, después de guardar se genera el itinerario y se abre WhatsApp con el mensaje listo. */
    fun save(notifyCustomer: Boolean = false) {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.customerName.isBlank() || state.customerPhone.isBlank()) {
            _uiState.value = state.copy(error = "El nombre y el teléfono del cliente son obligatorios.")
            return
        }
        if (state.source.isBlank()) {
            _uiState.value = state.copy(error = "Indica el origen de la cita.")
            return
        }
        if (state.quoteId != null && state.requestedTime.isBlank()) {
            _uiState.value = state.copy(error = "Indica la hora para agendar la instalación.")
            return
        }

        _uiState.value = state.copy(isSaving = true, error = null)
        viewModelScope.launch {
            val trimId = vehicleSearcher.selectedTrimId
            val items = state.selectedProducts
                .map { CreateQuoteItemRequest(it.product.id, it.quantity, it.bulbTypeId) }
                .takeIf { it.isNotEmpty() && !state.isRevision }
            val visitFeeAmount = if (state.isRevision) state.visitFee else null
            val address = state.serviceAddress.takeIf { state.atHome && it.isNotBlank() }
            val latitude = state.serviceLatitude.takeIf { state.atHome }
            val longitude = state.serviceLongitude.takeIf { state.atHome }
            val placeId = state.googlePlaceId.takeIf { state.atHome }
            var createdId: Int? = null
            val needsInstallationCompletion = editingId != null &&
                state.status == "Instalada" && state.originalStatus != "Instalada"
            val statusToSave = if (needsInstallationCompletion) state.originalStatus else state.status

            val result = if (editingId != null) {
                appointmentsRepository.updateAppointment(
                    editingId!!,
                    UpdateAppointmentRequest(
                        customerName = state.customerName,
                        customerPhone = state.customerPhone,
                        source = state.source,
                        requestedDate = state.requestedDate.ifBlank { null },
                        requestedTime = state.requestedTime.ifBlank { null },
                        durationMinutes = state.durationMinutes,
                        technicianName = state.technicianName.ifBlank { null },
                        serviceBayName = state.serviceBayName.ifBlank { null },
                        notes = state.notes.ifBlank { null },
                        serviceAddress = address,
                        serviceLatitude = latitude,
                        serviceLongitude = longitude,
                        googlePlaceId = placeId,
                        vehicleTrimId = trimId,
                        serviceType = state.serviceType,
                        visitFeeAmount = visitFeeAmount,
                        cancellationReason = state.cancellationReason.ifBlank { null },
                        items = items.orEmpty(),
                        status = statusToSave
                    )
                )
            } else {
                appointmentsRepository.createAppointment(
                    CreateAppointmentRequest(
                        customerName = state.customerName,
                        customerPhone = state.customerPhone,
                        source = state.source,
                        requestedDate = state.requestedDate.ifBlank { null },
                        requestedTime = state.requestedTime.ifBlank { null },
                        durationMinutes = state.durationMinutes,
                        technicianName = state.technicianName.ifBlank { null },
                        serviceBayName = state.serviceBayName.ifBlank { null },
                        notes = state.notes.ifBlank { null },
                        serviceAddress = address,
                        serviceLatitude = latitude,
                        serviceLongitude = longitude,
                        googlePlaceId = placeId,
                        vehicleTrimId = trimId,
                        serviceType = state.serviceType,
                        visitFeeAmount = visitFeeAmount,
                        items = items,
                        quoteId = state.quoteId
                    )
                ).onSuccess { createdId = it.id }
            }

            val newId = createdId
            if (result.isSuccess && notifyCustomer && newId != null) {
                appointmentsRepository.sendItinerary(newId)
                    .onSuccess {
                        val message = buildConfirmationMessage(
                            state.customerName, state.requestedDate, state.requestedTime, it.portalUrl
                        )
                        _uiState.value = _uiState.value.copy(
                            isSaving = false,
                            whatsAppUrlToOpen = PhoneUtils.buildWhatsAppUrl(state.customerPhone, message)
                        )
                    }
                    // La cita ya quedó guardada: se cierra y el aviso se puede mandar desde su detalle.
                    .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, saved = true) }
                return@launch
            }

            result
                .onSuccess {
                    _uiState.value = if (needsInstallationCompletion) {
                        _uiState.value.copy(
                            isSaving = false,
                            completeInstallationAppointmentId = editingId
                        )
                    } else {
                        _uiState.value.copy(isSaving = false, saved = true)
                    }
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
        }
    }
}
