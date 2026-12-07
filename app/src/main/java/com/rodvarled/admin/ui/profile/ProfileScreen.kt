package com.rodvarled.admin.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.BuildConfig
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.InitialsTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

data class ProfileActions(
    val onBack: () -> Unit = {},
    val onBiometric: (Boolean) -> Unit = {},
    val onTestNotice: () -> Unit = {},
    val onForgetPrinter: () -> Unit = {},
    val onLogout: () -> Unit = {}
)

@Composable
fun ProfileScreen(
    navController: NavHostController,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val isSending by viewModel.isSendingNotification.collectAsState()
    val testNotice by viewModel.testNotice.collectAsState()
    val printerName by viewModel.printerName.collectAsState()
    var confirmLogout by remember { mutableStateOf(false) }

    ProfileContent(
        name = viewModel.userName,
        role = viewModel.userRole,
        biometric = isBiometricEnabled,
        printerName = printerName,
        isSending = isSending,
        testNotice = testNotice,
        actions = ProfileActions(
            onBack = { navController.popBackStack() },
            onBiometric = viewModel::toggleBiometric,
            onTestNotice = viewModel::sendTestPushNotification,
            onForgetPrinter = viewModel::forgetPrinter,
            onLogout = { confirmLogout = true }
        )
    )

    if (confirmLogout) {
        ConfirmDialog(
            title = "¿Cerrar sesión?",
            message = "Para volver a entrar vas a necesitar tu correo y contraseña.",
            confirmLabel = "Sí, salir",
            dismissLabel = "No, regresar",
            isDanger = true,
            onConfirm = {
                confirmLogout = false
                viewModel.logout()
            },
            onDismiss = { confirmLogout = false }
        )
    }
}

@Composable
fun ProfileContent(
    name: String,
    role: String,
    biometric: Boolean,
    printerName: String?,
    isSending: Boolean,
    testNotice: TestNotice?,
    actions: ProfileActions
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Mis ajustes", onBack = actions.onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            SoftCard(color = RodvarNight, contentColor = Color.White) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    InitialsTile(name.ifBlank { "Administrador" }, size = 60.dp)
                    Column {
                        Text(name.ifBlank { "Administrador" }, style = MaterialTheme.typography.titleLarge)
                        if (role.isNotBlank()) Text(role, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB9C6EA))
                    }
                }
            }
            SwitchRow(
                title = "Entrar con huella",
                subtitle = "Sin escribir contraseña",
                checked = biometric,
                onCheckedChange = actions.onBiometric,
                icon = Icons.Filled.Fingerprint
            )
            ListCard(
                title = "Impresora",
                subtitle = printerName ?: "Se busca sola al imprimir",
                onClick = if (printerName != null) actions.onForgetPrinter else null,
                leading = { IconTile(Icons.Filled.Print, tone = Tone.Gray, size = 46.dp) },
                trailing = if (printerName != null) {
                    { Pill("Olvidar", tone = Tone.Gray) }
                } else null
            )
            BigButton(
                "Mandarme un aviso de prueba",
                actions.onTestNotice,
                icon = Icons.Filled.NotificationsActive,
                style = BigButtonStyle.Soft,
                loading = isSending,
                height = 56.dp
            )
            testNotice?.let {
                NoticeCard(it.message, tone = if (it.sent) Tone.Green else Tone.Red, icon = if (it.sent) Icons.Filled.Check else null)
            }
            Text(
                "Rodvar · versión ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
        BottomDock {
            BigButton("Cerrar sesión", actions.onLogout, icon = Icons.AutoMirrored.Filled.Logout, style = BigButtonStyle.Danger, height = 60.dp)
        }
    }
}
