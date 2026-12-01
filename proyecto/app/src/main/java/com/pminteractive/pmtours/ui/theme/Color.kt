package com.pminteractive.pmtours.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Estado global del tema. `isDark = true` = paleta actual (oscura).
 * Los colores de abajo leen este estado, por lo que cualquier composable que
 * use `LinceXxx` se recompondra automaticamente al alternar el tema.
 */
object ThemeState {
    var isDark by mutableStateOf(true)

    fun toggle() {
        isDark = !isDark
    }
}

private data class LincePalette(
    val background: Color,
    val surface: Color,
    val surfaceBorder: Color,
    val cyan: Color,
    val cyanHover: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val error: Color,
    val errorContainer: Color,
    val pending: Color,
    val pendingSoft: Color,
    val success: Color,
    val successSoft: Color,
    val service: Color,
    val serviceSoft: Color,
    val finished: Color,
    val finishedSoft: Color,
    val finishedSurface: Color,
    val danger: Color,
    val dangerSoft: Color,
    val cancelled: Color,
    val cancelledSoft: Color,
    val warning: Color,
    val successAccent: Color,
    val successContainer: Color,
    val blocked: Color,
    val blockedSoft: Color,
    val blockedStrong: Color,
    val blockedBorder: Color,
    val roleCoordinator: Color,
    val roleCoordinatorSoft: Color,
    val routeStart: Color,
    val routeEnd: Color,
    val routeSurface: Color
)

private val DarkPalette = LincePalette(
    background = Color(0xFF0A1929),
    surface = Color(0xFF132F4C),
    surfaceBorder = Color(0xFF1E4976),
    cyan = Color(0xFF00A3E0),
    cyanHover = Color(0xFF008CC2),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF94A3B8),
    error = Color(0xFFFF5252),
    errorContainer = Color(0x26FF5252),
    pending = Color(0xFFFBBF24),
    pendingSoft = Color(0x24FBBF24),
    success = Color(0xFF34D399),
    successSoft = Color(0x2434D399),
    service = Color(0xFF38BDF8),
    serviceSoft = Color(0x2438BDF8),
    finished = Color(0xFF94A3B8),
    finishedSoft = Color(0x2994A3B8),
    finishedSurface = Color(0xFF1E293B),
    danger = Color(0xFFFB7185),
    dangerSoft = Color(0x24FB7185),
    cancelled = Color(0xFFCBD5E1),
    cancelledSoft = Color(0xFF1E293B),
    warning = Color(0xFFF59E0B),
    successAccent = Color(0xFF10B981),
    successContainer = Color(0x2610B981),
    blocked = Color(0xFF64748B),
    blockedSoft = Color(0x2464748B),
    blockedStrong = Color(0xFF334155),
    blockedBorder = Color(0xFF94A3B8),
    roleCoordinator = Color(0xFFA78BFA),
    roleCoordinatorSoft = Color(0x24A78BFA),
    routeStart = Color(0xFF1E3A8A),
    routeEnd = Color(0xFFEA580C),
    routeSurface = Color(0xFFE2E8F0)
)

private val LightPalette = LincePalette(
    background = Color(0xFFF4F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceBorder = Color(0xFFE2E8F0),
    cyan = Color(0xFF0091C2),
    cyanHover = Color(0xFF0077A0),
    textPrimary = Color(0xFF0F1B2D),
    textSecondary = Color(0xFF5A6B80),
    error = Color(0xFFD92D20),
    errorContainer = Color(0x1FD92D20),
    pending = Color(0xFFB45309),
    pendingSoft = Color(0x1FB45309),
    success = Color(0xFF15803D),
    successSoft = Color(0x1F15803D),
    service = Color(0xFF0369A1),
    serviceSoft = Color(0x1F0369A1),
    finished = Color(0xFF64748B),
    finishedSoft = Color(0x1F64748B),
    finishedSurface = Color(0xFFE9EDF3),
    danger = Color(0xFFE11D48),
    dangerSoft = Color(0x1FE11D48),
    cancelled = Color(0xFF334155),
    cancelledSoft = Color(0xFFE9EDF3),
    warning = Color(0xFFB45309),
    successAccent = Color(0xFF059669),
    successContainer = Color(0x1F059669),
    blocked = Color(0xFF64748B),
    blockedSoft = Color(0x1F64748B),
    blockedStrong = Color(0xFFCBD5E1),
    blockedBorder = Color(0xFF94A3B8),
    roleCoordinator = Color(0xFF6D28D9),
    roleCoordinatorSoft = Color(0x1F6D28D9),
    routeStart = Color(0xFF1E3A8A),
    routeEnd = Color(0xFFEA580C),
    routeSurface = Color(0xFFEDF2F7)
)

private val paleta: LincePalette
    get() = if (ThemeState.isDark) DarkPalette else LightPalette

val LinceBackground: Color get() = paleta.background
val LinceSurface: Color get() = paleta.surface
val LinceSurfaceBorder: Color get() = paleta.surfaceBorder
val LinceCyan: Color get() = paleta.cyan
val LinceCyanHover: Color get() = paleta.cyanHover
val LinceTextPrimary: Color get() = paleta.textPrimary
val LinceTextSecondary: Color get() = paleta.textSecondary
val LinceError: Color get() = paleta.error
val LinceErrorContainer: Color get() = paleta.errorContainer

val LincePrimary: Color get() = paleta.cyan
val LincePrimaryPressed: Color get() = paleta.cyanHover
val LinceSelectedBorder: Color get() = paleta.cyan

val LincePending: Color get() = paleta.pending
val LincePendingSoft: Color get() = paleta.pendingSoft
val LinceSuccess: Color get() = paleta.success
val LinceSuccessSoft: Color get() = paleta.successSoft
val LinceService: Color get() = paleta.service
val LinceServiceSoft: Color get() = paleta.serviceSoft
val LinceFinished: Color get() = paleta.finished
val LinceFinishedSoft: Color get() = paleta.finishedSoft
val LinceFinishedSurface: Color get() = paleta.finishedSurface
val LinceDanger: Color get() = paleta.danger
val LinceDangerSoft: Color get() = paleta.dangerSoft
val LinceCancelled: Color get() = paleta.cancelled
val LinceCancelledSoft: Color get() = paleta.cancelledSoft

val LinceWarning: Color get() = paleta.warning
val LinceSuccessAccent: Color get() = paleta.successAccent
val LinceSuccessContainer: Color get() = paleta.successContainer

val LinceBlocked: Color get() = paleta.blocked
val LinceBlockedSoft: Color get() = paleta.blockedSoft
val LinceBlockedStrong: Color get() = paleta.blockedStrong
val LinceBlockedBorder: Color get() = paleta.blockedBorder

val LinceRoleAdmin: Color get() = paleta.service
val LinceRoleAdminSoft: Color get() = paleta.serviceSoft
val LinceRoleCoordinator: Color get() = paleta.roleCoordinator
val LinceRoleCoordinatorSoft: Color get() = paleta.roleCoordinatorSoft
val LinceRoleDriver: Color get() = paleta.pending
val LinceRoleDriverSoft: Color get() = paleta.pendingSoft
val LinceRoleGuide: Color get() = paleta.success
val LinceRoleGuideSoft: Color get() = paleta.successSoft

val LinceRouteStart: Color get() = paleta.routeStart
val LinceRouteEnd: Color get() = paleta.routeEnd
val LinceRouteSurface: Color get() = paleta.routeSurface
