package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.ThemeMode

private val NothingDarkScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = AlabasterWhite,
    primaryContainer = NothingRedSoft,
    onPrimaryContainer = AlabasterWhite,
    secondary = AlabasterWhite,
    onSecondary = OledBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = AlabasterWhite,
    tertiary = SignalCyan,
    onTertiary = OledBlack,
    background = OledBlack,
    onBackground = AlabasterWhite,
    surface = SurfaceObsidian,
    onSurface = AlabasterWhite,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TitaniumSecondary,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = SurfaceObsidian,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceHighest,
    outline = HairlineStrong,
    outlineVariant = HairlineBorder,
    error = NothingRedGlow,
    onError = OledBlack
)

private val NothingLightScheme = lightColorScheme(
    primary = NothingRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD7),
    onPrimaryContainer = Color(0xFF410004),
    secondary = Color(0xFF27272A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4E4E7),
    onSecondaryContainer = Color(0xFF18181B),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = Color(0xFFF6F6F8),
    onBackground = Color(0xFF111114),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111114),
    surfaceVariant = Color(0xFFEDEDF2),
    onSurfaceVariant = Color(0xFF52525B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFC),
    surfaceContainer = Color(0xFFF1F1F5),
    surfaceContainerHigh = Color(0xFFE8E8EE),
    surfaceContainerHighest = Color(0xFFDFDFE7),
    outline = Color(0xFFA1A1AA),
    outlineVariant = Color(0xFFD4D4DC),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val EssentialFreedomShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    useDynamicColor: Boolean = true,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    pureOledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val context = LocalContext.current
    val baseScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> NothingDarkScheme
        else -> NothingLightScheme
    }

    val colorScheme = if (darkTheme && pureOledBlack) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color(0xFF060608),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0B0B0E),
            surfaceContainer = Color(0xFF111115),
            surfaceContainerHigh = Color(0xFF18181E)
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = EssentialFreedomShapes,
        content = content
    )
}
