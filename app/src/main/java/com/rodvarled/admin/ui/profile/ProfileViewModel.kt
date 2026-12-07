package com.rodvarled.admin.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.printing.LabelPrinter
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.auth.BiometricPreferences
import com.rodvarled.admin.data.repository.AuthRepository
import com.rodvarled.admin.data.repository.NotificationsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Cómo salió el aviso de prueba. */
data class TestNotice(val sent: Boolean, val message: String)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val biometricPreferences: BiometricPreferences,
    private val notificationsRepository: NotificationsRepository,
    private val labelPrinter: LabelPrinter
) : ViewModel() {

    val userName: String get() = authRepository.userName
    val userRole: String get() = authRepository.userRole

    val isBiometricEnabled: StateFlow<Boolean> = biometricPreferences.isBiometricEnabledFlow

    private val _testNotice = MutableStateFlow<TestNotice?>(null)
    val testNotice: StateFlow<TestNotice?> = _testNotice.asStateFlow()

    private val _isSendingNotification = MutableStateFlow(false)
    val isSendingNotification: StateFlow<Boolean> = _isSendingNotification.asStateFlow()

    private val _printerName = MutableStateFlow(labelPrinter.lastPrinterName)
    val printerName: StateFlow<String?> = _printerName.asStateFlow()

    fun toggleBiometric(enabled: Boolean) {
        biometricPreferences.setBiometricEnabled(enabled)
    }

    fun sendTestPushNotification() {
        if (_isSendingNotification.value) return
        _isSendingNotification.value = true
        _testNotice.value = null
        viewModelScope.launch {
            notificationsRepository.sendTestNotification()
                .onSuccess { _testNotice.value = TestNotice(true, "Aviso enviado. Revisa arriba en tu teléfono.") }
                .onFailure { _testNotice.value = TestNotice(false, it.toUserMessage()) }
            _isSendingNotification.value = false
        }
    }

    fun forgetPrinter() {
        labelPrinter.forget()
        _printerName.value = null
    }

    fun logout() {
        authRepository.logout()
    }
}
