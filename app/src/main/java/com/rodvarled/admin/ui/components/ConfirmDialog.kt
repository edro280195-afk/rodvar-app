package com.rodvarled.admin.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** "¿Seguro?" con dos botones grandes: el que hace la cosa arriba y el de arrepentirse abajo. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirmar",
    dismissLabel: String = "Cancelar",
    isDanger: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        ConfirmCard(title, message, confirmLabel, dismissLabel, isDanger, onConfirm, onDismiss)
    }
}

@Composable
fun ConfirmCard(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    isDanger: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(shape = RoundedCornerShape(32.dp), color = RodvarBackground, contentColor = RodvarTextPrimary) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)
        ) {
            IconTile(
                if (isDanger) Icons.Filled.WarningAmber else Icons.Filled.QuestionMark,
                tone = if (isDanger) Tone.Red else Tone.Blue,
                size = 76.dp
            )
            Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(message, style = MaterialTheme.typography.bodyLarge, color = RodvarTextSecondary, textAlign = TextAlign.Center)
            BigButton(
                confirmLabel,
                onConfirm,
                style = if (isDanger) BigButtonStyle.DangerSolid else BigButtonStyle.Primary,
                modifier = Modifier.padding(top = 8.dp),
                height = 60.dp
            )
            BigButton(dismissLabel, onDismiss, style = BigButtonStyle.White, height = 56.dp)
        }
    }
}
