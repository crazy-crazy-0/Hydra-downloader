package app.hydra.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.hydra.core.model.ThemeMode

private val LightScheme =
    lightColorScheme(
        primary = HydraTeal,
        onPrimary = Color.White,
        primaryContainer = HydraTealContainer,
        onPrimaryContainer = Color(0xFF002021),
        secondary = HydraAmber,
        onSecondary = Color.White,
        secondaryContainer = HydraAmberContainer,
        onSecondaryContainer = Color(0xFF271900),
        error = HydraError,
        onError = Color.White,
        errorContainer = HydraErrorContainer,
        onErrorContainer = Color(0xFF410002),
        background = HydraSurface,
        onBackground = HydraOnSurface,
        surface = HydraSurface,
        onSurface = HydraOnSurface,
        surfaceVariant = HydraSurfaceVariant,
        onSurfaceVariant = HydraOnSurfaceVariant,
        outline = HydraOutline,
    )

private val DarkScheme =
    darkColorScheme(
        primary = HydraTealDark,
        onPrimary = Color(0xFF00363A),
        primaryContainer = HydraTealContainerDark,
        onPrimaryContainer = HydraTealContainer,
        secondary = HydraAmberDark,
        onSecondary = Color(0xFF412D00),
        secondaryContainer = HydraAmberContainerDark,
        onSecondaryContainer = HydraAmberContainer,
        error = HydraErrorDark,
        onError = Color(0xFF690005),
        errorContainer = HydraErrorContainerDark,
        onErrorContainer = HydraErrorContainer,
        background = HydraSurfaceDark,
        onBackground = HydraOnSurfaceDark,
        surface = HydraSurfaceDark,
        onSurface = HydraOnSurfaceDark,
        surfaceVariant = HydraSurfaceVariantDark,
        onSurfaceVariant = HydraOnSurfaceVariantDark,
        outline = HydraOutlineDark,
    )

private val AmoledScheme =
    DarkScheme.copy(
        background = HydraBlack,
        surface = HydraBlack,
        surfaceVariant = Color(0xFF111414),
    )

/** True when motion should be suppressed (§30, accessibility). */
public val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * App theme (§29).
 *
 * All colour roles come from Material 3; screens never reference the raw palette.
 */
@Composable
public fun HydraTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED -> true
        }
    val context = LocalContext.current
    val scheme =
        when {
            themeMode == ThemeMode.AMOLED -> {
                AmoledScheme
            }

            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> {
                dynamicDarkColorScheme(context)
            }

            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                dynamicLightColorScheme(context)
            }

            dark -> {
                DarkScheme
            }

            else -> {
                LightScheme
            }
        }
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        MaterialTheme(
            colorScheme = scheme,
            typography = HydraTypography,
            content = content,
        )
    }
}
