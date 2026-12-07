package com.rodvarled.admin.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta de marca Rodvar LED: pantallas claras, azul noche para lo destacado y azul LED del logo.
// Los colores significan siempre lo mismo: azul avanza, verde es dinero o listo,
// ámbar falta algo y rojo borra o cancela.
val RodvarPrimary = Color(0xFF2149E8)         // Azul de "siguiente paso"
val RodvarPrimaryDark = Color(0xFF1A37B8)
val RodvarPrimaryContainer = Color(0xFFE2E8FF)
val RodvarOnPrimaryContainer = Color(0xFF1A37B8)

val RodvarSecondary = Color(0xFF0A7A4A)       // Verde (dinero / listo)
val RodvarSecondaryContainer = Color(0xFFD8F3E5)
val RodvarOnSecondaryContainer = Color(0xFF07603A)

val RodvarAmber = Color(0xFF9A5B00)           // Ámbar (falta algo)
val RodvarAmberContainer = Color(0xFFFFE9B3)
val RodvarOnAmberContainer = Color(0xFF7A4800)

val RodvarRed = Color(0xFFB91F1F)             // Rojo (borrar / alerta)
val RodvarRedContainer = Color(0xFFFFE1DE)
val RodvarOnRedContainer = Color(0xFF951616)

val RodvarBackground = Color(0xFFEEF2FA)
val RodvarSurface = Color(0xFFFFFFFF)
val RodvarSurfaceVariant = Color(0xFFE5E9F3)
val RodvarOutline = Color(0xFFD9E0EF)
val RodvarOutlineVariant = Color(0xFFC3CCE0)

val RodvarTextPrimary = Color(0xFF0D1530)
val RodvarTextSecondary = Color(0xFF4B5672)
val RodvarTextMuted = Color(0xFF7E89A6)

// Superficies "de noche" y luz LED
val RodvarNight = Color(0xFF080E1F)
val RodvarNightDeep = Color(0xFF04070F)
val RodvarNightRaised = Color(0xFF141F3D)
val RodvarNightField = Color(0xFF101A33)
val RodvarNightBorder = Color(0xFF35446F)
val RodvarLed = Color(0xFF6FE3FF)
val RodvarOnNightMuted = Color(0xFFB9C6EA)

// Compatibilidad con referencias previas
val RodvarBlue = RodvarPrimary
val RodvarBlueDark = RodvarPrimaryDark
val RodvarBlueContainer = RodvarPrimaryContainer
val RodvarEmerald = RodvarSecondary
val RodvarEmeraldContainer = RodvarSecondaryContainer
val RodvarBackgroundLight = RodvarBackground
val RodvarSurfaceLight = RodvarSurface
val RodvarSurfaceVariantLight = RodvarSurfaceVariant
val RodvarOnSurfaceMuted = RodvarTextSecondary
