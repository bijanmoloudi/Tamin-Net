package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat

/**
 * Curated enterprise color themes with both Light and Dark mode support.
 */
enum class AppThemePalette(
    val key: String,
    val label: String,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val headerStart: Color,
    val headerMid: Color,
    val headerEnd: Color
) {
    TAMIN_BLUE(
        key = "tamin_blue",
        label = "آبی تأمین",
        previewPrimary = Color(0xFF053D70),
        previewSecondary = Color(0xFF008B9E),
        headerStart = Color(0xFF053D70),
        headerMid = Color(0xFF0B4F8A),
        headerEnd = Color(0xFF022647)
    ),
    EMERALD_GREEN(
        key = "emerald_green",
        label = "سبز زمردی",
        previewPrimary = Color(0xFF065F46),
        previewSecondary = Color(0xFF0D9488),
        headerStart = Color(0xFF065F46),
        headerMid = Color(0xFF047857),
        headerEnd = Color(0xFF022C22)
    ),
    ROYAL_INDIGO(
        key = "royal_indigo",
        label = "نیلی مدرن",
        previewPrimary = Color(0xFF312E81),
        previewSecondary = Color(0xFF6366F1),
        headerStart = Color(0xFF312E81),
        headerMid = Color(0xFF4338CA),
        headerEnd = Color(0xFF1E1B4B)
    ),
    WARM_AMBER(
        key = "warm_amber",
        label = "کهربایی گرم",
        previewPrimary = Color(0xFF92400E),
        previewSecondary = Color(0xFFD97706),
        headerStart = Color(0xFF78350F),
        headerMid = Color(0xFFB45309),
        headerEnd = Color(0xFF451A03)
    ),
    GRAPHITE_SLATE(
        key = "graphite_slate",
        label = "گرافیتی رسمی",
        previewPrimary = Color(0xFF1E293B),
        previewSecondary = Color(0xFF0284C7),
        headerStart = Color(0xFF1E293B),
        headerMid = Color(0xFF334155),
        headerEnd = Color(0xFF0F172A)
    );

    companion object {
        fun fromKey(key: String?): AppThemePalette =
            entries.firstOrNull { it.key == key } ?: TAMIN_BLUE
    }
}

enum class AppDarkMode(val key: String, val label: String) {
    LIGHT("light", "روز"),
    DARK("dark", "شب"),
    SYSTEM("system", "سیستم");

    companion object {
        fun fromKey(key: String?): AppDarkMode =
            entries.firstOrNull { it.key == key } ?: LIGHT
    }
}

data class ThemeBrandExtras(
    val palette: AppThemePalette = AppThemePalette.TAMIN_BLUE,
    val isDark: Boolean = false,
    val headerGradient: List<Color> = listOf(BrandNavyPrimary, BrandNavyContainer, BrandNavyDark),
    val cardBorder: Color = CardBorderStroke
)

val LocalThemeExtras = staticCompositionLocalOf { ThemeBrandExtras() }

private fun buildLightColorScheme(palette: AppThemePalette): ColorScheme {
    return when (palette) {
        AppThemePalette.TAMIN_BLUE -> lightColorScheme(
            primary = BrandNavyPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD8EAFA),
            onPrimaryContainer = Color(0xFF022647),
            secondary = BrandTealSecondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFCFFAFE),
            onSecondaryContainer = BrandTealOnContainer,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            surfaceContainerLowest = LightSurfaceContainerLowest,
            surfaceContainerLow = LightSurfaceContainerLow,
            surfaceContainer = LightSurfaceContainer,
            surfaceContainerHigh = LightSurfaceContainerHigh,
            surfaceContainerHighest = LightSurfaceContainerHighest,
            outline = LightOutline,
            outlineVariant = LightOutlineVariant,
            error = StatusError,
            onError = Color.White,
            errorContainer = StatusErrorContainer,
            onErrorContainer = StatusError
        )

        AppThemePalette.EMERALD_GREEN -> lightColorScheme(
            primary = Color(0xFF065F46),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD1FAE5),
            onPrimaryContainer = Color(0xFF022C22),
            secondary = Color(0xFF0D9488),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF115E59),
            background = Color(0xFFF2FBF7),
            onBackground = Color(0xFF07231A),
            surface = Color.White,
            onSurface = Color(0xFF07231A),
            surfaceVariant = Color(0xFFDDF3EA),
            onSurfaceVariant = Color(0xFF3E5E52),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF6FCF9),
            surfaceContainer = Color(0xFFEAF7F1),
            surfaceContainerHigh = Color(0xFFD8EDE4),
            surfaceContainerHighest = Color(0xFFC1E0D3),
            outline = Color(0xFF6E9385),
            outlineVariant = Color(0xFFD0E6DC),
            error = StatusError,
            onError = Color.White,
            errorContainer = StatusErrorContainer,
            onErrorContainer = StatusError
        )

        AppThemePalette.ROYAL_INDIGO -> lightColorScheme(
            primary = Color(0xFF312E81),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE0E7FF),
            onPrimaryContainer = Color(0xFF1E1B4B),
            secondary = Color(0xFF4F46E5),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = Color(0xFF3730A3),
            background = Color(0xFFF5F6FC),
            onBackground = Color(0xFF13132E),
            surface = Color.White,
            onSurface = Color(0xFF13132E),
            surfaceVariant = Color(0xFFE2E5F5),
            onSurfaceVariant = Color(0xFF4B4E70),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8F9FD),
            surfaceContainer = Color(0xFFEDEFF9),
            surfaceContainerHigh = Color(0xFFE0E4F4),
            surfaceContainerHighest = Color(0xFFCED4EC),
            outline = Color(0xFF7D82A8),
            outlineVariant = Color(0xFFD8DDF0),
            error = StatusError,
            onError = Color.White,
            errorContainer = StatusErrorContainer,
            onErrorContainer = StatusError
        )

        AppThemePalette.WARM_AMBER -> lightColorScheme(
            primary = Color(0xFF92400E),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFEF3C7),
            onPrimaryContainer = Color(0xFF451A03),
            secondary = Color(0xFFD97706),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFEDD5),
            onSecondaryContainer = Color(0xFF7C2D12),
            background = Color(0xFFFDF9F3),
            onBackground = Color(0xFF23160A),
            surface = Color.White,
            onSurface = Color(0xFF23160A),
            surfaceVariant = Color(0xFFF2E8DC),
            onSurfaceVariant = Color(0xFF66513E),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFDFBF7),
            surfaceContainer = Color(0xFFF7F0E6),
            surfaceContainerHigh = Color(0xFFEDE2D3),
            surfaceContainerHighest = Color(0xFFE0D0BC),
            outline = Color(0xFF9C846E),
            outlineVariant = Color(0xFFE8DAC8),
            error = StatusError,
            onError = Color.White,
            errorContainer = StatusErrorContainer,
            onErrorContainer = StatusError
        )

        AppThemePalette.GRAPHITE_SLATE -> lightColorScheme(
            primary = Color(0xFF1E293B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE2E8F0),
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = Color(0xFF0284C7),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE0F2FE),
            onSecondaryContainer = Color(0xFF075985),
            background = Color(0xFFF4F6F8),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE2E8F0),
            onSurfaceVariant = Color(0xFF475569),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8FAFC),
            surfaceContainer = Color(0xFFF1F5F9),
            surfaceContainerHigh = Color(0xFFE2E8F0),
            surfaceContainerHighest = Color(0xFFCBD5E1),
            outline = Color(0xFF64748B),
            outlineVariant = Color(0xFFCBD5E1),
            error = StatusError,
            onError = Color.White,
            errorContainer = StatusErrorContainer,
            onErrorContainer = StatusError
        )
    }
}

private fun buildDarkColorScheme(palette: AppThemePalette): ColorScheme {
    val baseBg = Color(0xFF0B131E)
    val baseSurface = Color(0xFF121D2B)
    val baseLow = Color(0xFF162333)
    val baseContainer = Color(0xFF1B2B3E)
    val baseHigh = Color(0xFF23364D)
    val baseHighest = Color(0xFF2C425C)
    val onDark = Color(0xFFE5EEF7)
    val onDarkVariant = Color(0xFFA7BBD0)
    val outlineDark = Color(0xFF536980)
    val outlineVarDark = Color(0xFF2A3D52)

    return when (palette) {
        AppThemePalette.TAMIN_BLUE -> darkColorScheme(
            primary = Color(0xFF7CC4FF),
            onPrimary = Color(0xFF002B4D),
            primaryContainer = Color(0xFF0B4F8A),
            onPrimaryContainer = Color(0xFFD6ECFF),
            secondary = Color(0xFF5CE1EE),
            onSecondary = Color(0xFF00363D),
            secondaryContainer = Color(0xFF005B67),
            onSecondaryContainer = Color(0xFFA7F3F7),
            background = baseBg,
            onBackground = onDark,
            surface = baseSurface,
            onSurface = onDark,
            surfaceVariant = Color(0xFF223347),
            onSurfaceVariant = onDarkVariant,
            surfaceContainerLowest = Color(0xFF080F17),
            surfaceContainerLow = baseLow,
            surfaceContainer = baseContainer,
            surfaceContainerHigh = baseHigh,
            surfaceContainerHighest = baseHighest,
            outline = outlineDark,
            outlineVariant = outlineVarDark,
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFFDAD6)
        )

        AppThemePalette.EMERALD_GREEN -> darkColorScheme(
            primary = Color(0xFF6EE7B7),
            onPrimary = Color(0xFF022C22),
            primaryContainer = Color(0xFF065F46),
            onPrimaryContainer = Color(0xFFD1FAE5),
            secondary = Color(0xFF5EEAD4),
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = Color(0xFF115E59),
            onSecondaryContainer = Color(0xFFCCFBF1),
            background = Color(0xFF091512),
            onBackground = Color(0xFFE2F5EE),
            surface = Color(0xFF0F201B),
            onSurface = Color(0xFFE2F5EE),
            surfaceVariant = Color(0xFF1E362E),
            onSurfaceVariant = Color(0xFFA3C7BA),
            surfaceContainerLowest = Color(0xFF060F0D),
            surfaceContainerLow = Color(0xFF132620),
            surfaceContainer = Color(0xFF183028),
            surfaceContainerHigh = Color(0xFF203D33),
            surfaceContainerHighest = Color(0xFF294B40),
            outline = Color(0xFF4F7467),
            outlineVariant = Color(0xFF254238),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFFDAD6)
        )

        AppThemePalette.ROYAL_INDIGO -> darkColorScheme(
            primary = Color(0xFFA5B4FC),
            onPrimary = Color(0xFF1E1B4B),
            primaryContainer = Color(0xFF3730A3),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = Color(0xFFC4B5FD),
            onSecondary = Color(0xFF2E1065),
            secondaryContainer = Color(0xFF4C1D95),
            onSecondaryContainer = Color(0xFFEDE9FE),
            background = Color(0xFF0E0E1D),
            onBackground = Color(0xFFE8E9FA),
            surface = Color(0xFF15162B),
            onSurface = Color(0xFFE8E9FA),
            surfaceVariant = Color(0xFF252745),
            onSurfaceVariant = Color(0xFFB3B6DB),
            surfaceContainerLowest = Color(0xFF0A0A15),
            surfaceContainerLow = Color(0xFF1A1B33),
            surfaceContainer = Color(0xFF20223E),
            surfaceContainerHigh = Color(0xFF292B4D),
            surfaceContainerHighest = Color(0xFF33365E),
            outline = Color(0xFF5F638E),
            outlineVariant = Color(0xFF2F3257),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFFDAD6)
        )

        AppThemePalette.WARM_AMBER -> darkColorScheme(
            primary = Color(0xFFFCD34D),
            onPrimary = Color(0xFF451A03),
            primaryContainer = Color(0xFF78350F),
            onPrimaryContainer = Color(0xFFFEF3C7),
            secondary = Color(0xFFFDBA74),
            onSecondary = Color(0xFF431407),
            secondaryContainer = Color(0xFF9A3412),
            onSecondaryContainer = Color(0xFFFFEDD5),
            background = Color(0xFF16110C),
            onBackground = Color(0xFFF5ECE3),
            surface = Color(0xFF1F1811),
            onSurface = Color(0xFFF5ECE3),
            surfaceVariant = Color(0xFF362A1F),
            onSurfaceVariant = Color(0xFFCBB8A4),
            surfaceContainerLowest = Color(0xFF100C08),
            surfaceContainerLow = Color(0xFF261D15),
            surfaceContainer = Color(0xFF2F241A),
            surfaceContainerHigh = Color(0xFF3A2D21),
            surfaceContainerHighest = Color(0xFF473729),
            outline = Color(0xFF7A6552),
            outlineVariant = Color(0xFF423426),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFFDAD6)
        )

        AppThemePalette.GRAPHITE_SLATE -> darkColorScheme(
            primary = Color(0xFFCBD5E1),
            onPrimary = Color(0xFF0F172A),
            primaryContainer = Color(0xFF334155),
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF082F49),
            secondaryContainer = Color(0xFF075985),
            onSecondaryContainer = Color(0xFFE0F2FE),
            background = Color(0xFF0B111A),
            onBackground = Color(0xFFE2E8F0),
            surface = Color(0xFF131B26),
            onSurface = Color(0xFFE2E8F0),
            surfaceVariant = Color(0xFF243040),
            onSurfaceVariant = Color(0xFF94A3B8),
            surfaceContainerLowest = Color(0xFF080D14),
            surfaceContainerLow = Color(0xFF17202E),
            surfaceContainer = Color(0xFF1E293B),
            surfaceContainerHigh = Color(0xFF273449),
            surfaceContainerHighest = Color(0xFF334155),
            outline = Color(0xFF64748B),
            outlineVariant = Color(0xFF2E3B4E),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF7F1D1D),
            onErrorContainer = Color(0xFFFFDAD6)
        )
    }
}

@Composable
fun MyApplicationTheme(
    palette: AppThemePalette = AppThemePalette.TAMIN_BLUE,
    darkMode: AppDarkMode = AppDarkMode.LIGHT,
    fontScale: AppFontScale = AppFontScale.STANDARD,
    content: @Composable () -> Unit
) {
    val isDark = when (darkMode) {
        AppDarkMode.LIGHT -> false
        AppDarkMode.DARK -> true
        AppDarkMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) buildDarkColorScheme(palette) else buildLightColorScheme(palette)
    val typography = buildAppTypography(fontScale.scale)
    val extras = ThemeBrandExtras(
        palette = palette,
        isDark = isDark,
        headerGradient = listOf(palette.headerStart, palette.headerMid, palette.headerEnd),
        cardBorder = colorScheme.outlineVariant
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = palette.headerStart.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalThemeExtras provides extras
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
