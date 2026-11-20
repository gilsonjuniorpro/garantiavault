package com.garantiavault.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class VaultStatusColors(
    val active: Color,
    val activeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val neutral: Color,
    val neutralContainer: Color
)

val LocalVaultStatusColors = staticCompositionLocalOf {
    VaultStatusColors(
        active = StatusActiveLight,
        activeContainer = StatusActiveContainerLight,
        warning = StatusWarningLight,
        warningContainer = StatusWarningContainerLight,
        danger = StatusDangerLight,
        dangerContainer = StatusDangerContainerLight,
        neutral = StatusNeutralLight,
        neutralContainer = StatusNeutralContainerLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = VaultPrimaryLight,
    onPrimary = VaultOnPrimaryLight,
    primaryContainer = VaultPrimaryContainerLight,
    onPrimaryContainer = VaultOnPrimaryContainerLight,
    secondary = VaultSecondaryLight,
    onSecondary = VaultOnSecondaryLight,
    secondaryContainer = VaultSecondaryContainerLight,
    onSecondaryContainer = VaultOnSecondaryContainerLight,
    tertiary = VaultTertiaryLight,
    onTertiary = VaultOnTertiaryLight,
    tertiaryContainer = VaultTertiaryContainerLight,
    onTertiaryContainer = VaultOnTertiaryContainerLight,
    background = VaultBackgroundLight,
    onBackground = VaultOnSurfaceLight,
    surface = VaultSurfaceLight,
    onSurface = VaultOnSurfaceLight,
    surfaceVariant = VaultSurfaceVariantLight,
    onSurfaceVariant = VaultOnSurfaceVariantLight,
    surfaceContainerLow = VaultSurfaceContainerLowLight,
    surfaceContainer = VaultSurfaceContainerLight,
    surfaceContainerHigh = VaultSurfaceContainerHighLight,
    outline = VaultOutlineLight,
    outlineVariant = VaultOutlineVariantLight,
    error = VaultErrorLight,
    onError = VaultOnErrorLight,
    errorContainer = VaultErrorContainerLight,
    onErrorContainer = VaultOnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = VaultPrimaryDark,
    onPrimary = VaultOnPrimaryDark,
    primaryContainer = VaultPrimaryContainerDark,
    onPrimaryContainer = VaultOnPrimaryContainerDark,
    secondary = VaultSecondaryDark,
    onSecondary = VaultOnSecondaryDark,
    secondaryContainer = VaultSecondaryContainerDark,
    onSecondaryContainer = VaultOnSecondaryContainerDark,
    tertiary = VaultTertiaryDark,
    onTertiary = VaultOnTertiaryDark,
    tertiaryContainer = VaultTertiaryContainerDark,
    onTertiaryContainer = VaultOnTertiaryContainerDark,
    background = VaultBackgroundDark,
    onBackground = VaultOnSurfaceDark,
    surface = VaultSurfaceDark,
    onSurface = VaultOnSurfaceDark,
    surfaceVariant = VaultSurfaceVariantDark,
    onSurfaceVariant = VaultOnSurfaceVariantDark,
    surfaceContainerLow = VaultSurfaceContainerLowDark,
    surfaceContainer = VaultSurfaceContainerDark,
    surfaceContainerHigh = VaultSurfaceContainerHighDark,
    outline = VaultOutlineDark,
    outlineVariant = VaultOutlineVariantDark,
    error = VaultErrorDark,
    onError = VaultOnErrorDark,
    errorContainer = VaultErrorContainerDark,
    onErrorContainer = VaultOnErrorContainerDark
)

@Composable
fun GarantiaVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (darkTheme) {
        VaultStatusColors(
            active = StatusActiveDark,
            activeContainer = StatusActiveContainerDark,
            warning = StatusWarningDark,
            warningContainer = StatusWarningContainerDark,
            danger = StatusDangerDark,
            dangerContainer = StatusDangerContainerDark,
            neutral = StatusNeutralDark,
            neutralContainer = StatusNeutralContainerDark
        )
    } else {
        VaultStatusColors(
            active = StatusActiveLight,
            activeContainer = StatusActiveContainerLight,
            warning = StatusWarningLight,
            warningContainer = StatusWarningContainerLight,
            danger = StatusDangerLight,
            dangerContainer = StatusDangerContainerLight,
            neutral = StatusNeutralLight,
            neutralContainer = StatusNeutralContainerLight
        )
    }

    CompositionLocalProvider(LocalVaultStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GarantiaVaultTypography,
            content = content
        )
    }
}
