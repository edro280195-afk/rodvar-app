package com.rodvarled.admin.ui.customers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.PhoneInputField
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.navigation.Screen

@Composable
fun CustomerFormScreen(navController: NavHostController, viewModel: CustomerFormViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.createdId) {
        uiState.createdId?.let { id ->
            navController.navigate(Screen.CustomerDetail.of(id)) { popUpTo(Screen.CustomerForm.route) { inclusive = true } }
        }
    }
    LaunchedEffect(uiState.updated) { if (uiState.updated) navController.popBackStack() }

    CustomerFormContent(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onPhoneChange = viewModel::onPhoneChange,
        onBack = { navController.popBackStack() },
        onSave = viewModel::save
    )
}

@Composable
fun CustomerFormContent(
    uiState: CustomerFormUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            if (uiState.isEditing) "Cambiar sus datos" else "Cliente nuevo",
            subtitle = if (uiState.isEditing) null else "Solo dos datos",
            onBack = onBack
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            IconTile(Icons.Outlined.Person, size = 112.dp)
            BigField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = "¿Cómo se llama?",
                placeholder = "Nombre y apellido",
                icon = Icons.Outlined.Person,
                big = true,
                enabled = !uiState.isLoading,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            PhoneInputField(
                phone = uiState.phone,
                onPhoneChange = onPhoneChange,
                label = "¿Cuál es su teléfono?",
                placeholder = "10 números",
                big = true,
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            )
        }
        BottomDock {
            uiState.error?.let { NoticeCard(it, tone = Tone.Red) }
            val missing = when {
                uiState.name.isBlank() -> "Falta su nombre"
                uiState.phone.isBlank() -> "Falta su teléfono"
                else -> null
            }
            BigButton(
                missing ?: if (uiState.isEditing) "Guardar cambios" else "Guardar cliente",
                onSave,
                icon = Icons.Filled.Check,
                enabled = missing == null && !uiState.isLoading,
                loading = uiState.isSaving
            )
        }
    }
}
