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
 * Curated modern enterprise color themes with first-class Light and Dark mode support.
 */
enum class AppThemePalette(
    val key: String,
    val label: String,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val headerStart: Color,
    val headerMid: Color,
    val headerEnd: Color,
    val darkHeroStart: Color,
    val darkHeroMid: Color,
    val darkHeroEnd: Color
) {
    TAMIN_BLUE(
        key = "tamin_blue",
        label = "آبی مدرن",
        previewPrimary = Color(0xFF1A4B84),
        previewSecondary = Color(0xFF0891B2),
        headerStart = Color(0xFF1E293B),
        headerMid = Color(0xFF23395B),
        headerEnd = Color(0xFF16324F),
        darkHeroStart = Color(0xFF151E30),
        darkHeroMid = Color(0xFF1A2942),
        darkHeroEnd = Color(0xFF112438)
    ),
    EMERALD_GREEN(
        key = "emerald_green",
        label = "سبز زمردی",
        previewPrimary = Color(0xFF047857),
        previewSecondary = Color(0xFF0D9488),
        headerStart = Color(0xFF0F2F28),
        headerMid = Color(0xFF134E4A),
        headerEnd = Color(0xFF0B3B32),
        darkHeroStart = Color(0xFF0D231D),
        darkHeroMid = Color(0xFF12352C),
        darkHeroEnd = Color(0xFF0B2B26)
    ),
    ROYAL_INDIGO(
        key = "royal_indigo",
        label = "نیلی مدرن",
        previewPrimary = Color(0xFF4338CA),
        previewSecondary = Color(0xFF6366F1),
        headerStart = Color(0xFF1E1B4B),
        headerMid = Color(0xFF312E81),
        headerEnd = Color(0xFF252262),
        darkHeroStart = Color(0xFF171836),
        darkHeroMid = Color(0xFF20224D),
        darkHeroEnd = Color(0xFF151633)
    ),
    WARM_AMBER(
        key = "warm_amber",
        label = "کهربایی گرم",
        previewPrimary = Color(0xFFB45309),
        previewSecondary = Color(0xFFD97706),
        headerStart = Color(0xFF3B1F11),
        headerMid = Color(0xFF5C2D14),
        headerEnd = Color(0xFF2F190E),
        darkHeroStart = Color(0xFF2B180E),
        darkHeroMid = Color(0xFF3D2212),
        darkHeroEnd = Color(0xFF24140C)
    ),
    GRAPHITE_SLATE(
        key = "graphite_slate",
        label = "گرافیتی رسمی",
        previewPrimary = Color(0xFF1E293B),
        previewSecondary = Color(0xFF0284C7),
        headerStart = Color(0xFF17202E),
        headerMid = Color(0xFF243145),
        headerEnd = Color(0xFF111C2B),
        darkHeroStart = Color(0xFF131B28),
        darkHeroMid = Color(0xFF1C273A),
        darkHeroEnd = Color(0xFF0F1826)
    );

    companion object {
        fun fromKey(key: String?): AppThemePalette =
            entries.firstOrNull { it.key == key } ?: TAMIN_BLUE
    }
}

enum class AppDarkMode(val key: String, val label: String) {
    LIGHT("light", "روشن"),
    DARK("dark", "تاریک"),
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
    val cardBorder: Color = CardBorderStroke,
    val success: Color = StatusSuccess,
    val successContainer: Color = StatusSuccessContainer,
    val warning: Color = StatusWarning,
    val warningContainer: Color = StatusWarningContainer,
    val error: Color = StatusError,
    val errorContainer: Color = StatusErrorContainer,
    val info: Color = StatusInfo,
    val infoContainer: Color = StatusInfoContainer,
    val purple: Color = AccentPurple,
    val purpleContainer: Color = AccentPurpleContainer
)

val LocalThemeExtras = staticCompositionLocalOf { ThemeBrandExtras() }

private fun buildLightColorScheme(palette: AppThemePalette): ColorScheme {
    return when (palette) {
        AppThemePalette.TAMIN_BLUE -> lightColorScheme(
            primary = BrandNavyPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDCECFB),
            onPrimaryContainer = Color(0xFF042A4D),
            secondary = BrandTealSecondary,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFD2F5F9),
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
            background = Color(0xFFF3F9F6),
            onBackground = Color(0xFF08221A),
            surface = Color.White,
            onSurface = Color(0xFF08221A),
            surfaceVariant = Color(0xFFE0F0E9),
            onSurfaceVariant = Color(0xFF425E53),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF7FBF9),
            surfaceContainer = Color(0xFFECF5F0),
            surfaceContainerHigh = Color(0xFFDFECE6),
            surfaceContainerHighest = Color(0xFFCCE0D7),
            outline = Color(0xFF729587),
            outlineVariant = Color(0xFFD8E8E1),
            error = StatusError,
            onError = Color.White,
            errorContainer = StatusErrorContainer,
            onErrorContainer = StatusError
        )

        AppThemePalette.ROYAL_INDIGO -> lightColorScheme(
            primary = Color(0xFF3730A3),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE0E7FF),
            onPrimaryContainer = Color(0xFF1E1B4B),
            secondary = Color(0xFF4F46E5),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = Color(0xFF3730A3),
            background = Color(0xFFF5F6FB),
            onBackground = Color(0xFF14142E),
            surface = Color.White,
            onSurface = Color(0xFF14142E),
            surfaceVariant = Color(0xFFE5E8F5),
            onSurfaceVariant = Color(0xFF4E5273),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8F9FD),
            surfaceContainer = Color(0xFFEEEFF9),
            surfaceContainerHigh = Color(0xFFE2E5F3),
            surfaceContainerHighest = Color(0xFFD2D7EC),
            outline = Color(0xFF8186AA),
            outlineVariant = Color(0xFFDDE1F2),
            error = StatusError,
            onError = Color.White,
            errorContainer = StatusErrorContainer,
            onErrorContainer = StatusError
        )

        AppThemePalette.WARM_AMBER -> lightColorScheme(
            primary = Color(0xFF9A3412),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFEF3C7),
            onPrimaryContainer = Color(0xFF451A03),
            secondary = Color(0xFFD97706),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFEDD5),
            onSecondaryContainer = Color(0xFF7C2D12),
            background = Color(0xFFFAF7F2),
            onBackground = Color(0xFF23160A),
            surface = Color.White,
            onSurface = Color(0xFF23160A),
            surfaceVariant = Color(0xFFF1E8DC),
            onSurfaceVariant = Color(0xFF665240),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFFDFBF8),
            surfaceContainer = Color(0xFFF6EFE6),
            surfaceContainerHigh = Color(0xFFEDE3D6),
            surfaceContainerHighest = Color(0xFFE0D2C0),
            outline = Color(0xFF9E8772),
            outlineVariant = Color(0xFFE9DDD0),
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
            background = Color(0xFFF4F6F9),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE2E8F0),
            onSurfaceVariant = Color(0xFF475569),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF8FAFC),
            surfaceContainer = Color(0xFFF1F5F9),
            surfaceContainerHigh = Color(0xFFE5ECF3),
            surfaceContainerHighest = Color(0xFFD2DCE8),
            outline = Color(0xFF64748B),
            outlineVariant = Color(0xFFDDE5EE),
            error = StatusError,
            onError = Color.White,
            errorContainer = StatusErrorContainer,
            onErrorContainer = StatusError
        )
    }
}

private fun buildDarkColorScheme(palette: AppThemePalette): ColorScheme {
    return when (palette) {
        AppThemePalette.TAMIN_BLUE -> darkColorScheme(
            primary = DarkPrimary,
            onPrimary = DarkOnPrimary,
            primaryContainer = DarkPrimaryContainer,
            onPrimaryContainer = DarkOnPrimaryContainer,
            secondary = DarkSecondary,
            onSecondary = DarkOnSecondary,
            secondaryContainer = DarkSecondaryContainer,
            onSecondaryContainer = DarkOnSecondaryContainer,
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            surfaceContainerLowest = DarkSurfaceContainerLowest,
            surfaceContainerLow = DarkSurfaceContainerLow,
            surfaceContainer = DarkSurfaceContainer,
            surfaceContainerHigh = DarkSurfaceContainerHigh,
            surfaceContainerHighest = DarkSurfaceContainerHighest,
            outline = DarkOutline,
            outlineVariant = DarkOutlineVariant,
            error = DarkStatusError,
            onError = Color(0xFF49060B),
            errorContainer = DarkStatusErrorContainer,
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
            background = Color(0xFF091411),
            onBackground = Color(0xFFE2F5EE),
            surface = Color(0xFF101F1B),
            onSurface = Color(0xFFE2F5EE),
            surfaceVariant = Color(0xFF1D332C),
            onSurfaceVariant = Color(0xFFA0C5B8),
            surfaceContainerLowest = Color(0xFF060E0C),
            surfaceContainerLow = Color(0xFF132520),
            surfaceContainer = Color(0xFF182F28),
            surfaceContainerHigh = Color(0xFF203B33),
            surfaceContainerHighest = Color(0xFF2A4A40),
            outline = Color(0xFF52776A),
            outlineVariant = Color(0xFF233E35),
            error = DarkStatusError,
            onError = Color(0xFF49060B),
            errorContainer = DarkStatusErrorContainer,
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
            background = Color(0xFF0D0E1B),
            onBackground = Color(0xFFE8E9FA),
            surface = Color(0xFF141628),
            onSurface = Color(0xFFE8E9FA),
            surfaceVariant = Color(0xFF242742),
            onSurfaceVariant = Color(0xFFB0B4DA),
            surfaceContainerLowest = Color(0xFF090A14),
            surfaceContainerLow = Color(0xFF181A30),
            surfaceContainer = Color(0xFF1F213B),
            surfaceContainerHigh = Color(0xFF282A4A),
            surfaceContainerHighest = Color(0xFF32355B),
            outline = Color(0xFF616590),
            outlineVariant = Color(0xFF2B2E52),
            error = DarkStatusError,
            onError = Color(0xFF49060B),
            errorContainer = DarkStatusErrorContainer,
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
            background = Color(0xFF14100C),
            onBackground = Color(0xFFF5ECE3),
            surface = Color(0xFF1D1711),
            onSurface = Color(0xFFF5ECE3),
            surfaceVariant = Color(0xFF33281E),
            onSurfaceVariant = Color(0xFFC8B4A0),
            surfaceContainerLowest = Color(0xFF0E0B08),
            surfaceContainerLow = Color(0xFF231C14),
            surfaceContainer = Color(0xFF2B2219),
            surfaceContainerHigh = Color(0xFF362B20),
            surfaceContainerHighest = Color(0xFF433528),
            outline = Color(0xFF7A6653),
            outlineVariant = Color(0xFF3E3124),
            error = DarkStatusError,
            onError = Color(0xFF49060B),
            errorContainer = DarkStatusErrorContainer,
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
            background = Color(0xFF0A1018),
            onBackground = Color(0xFFE2E8F0),
            surface = Color(0xFF121A25),
            onSurface = Color(0xFFE2E8F0),
            surfaceVariant = Color(0xFF232F3F),
            onSurfaceVariant = Color(0xFF94A3B8),
            surfaceContainerLowest = Color(0xFF070B11),
            surfaceContainerLow = Color(0xFF161F2C),
            surfaceContainer = Color(0xFF1C2737),
            surfaceContainerHigh = Color(0xFF253347),
            surfaceContainerHighest = Color(0xFF314259),
            outline = Color(0xFF64748B),
            outlineVariant = Color(0xFF2A384B),
            error = DarkStatusError,
            onError = Color(0xFF49060B),
            errorContainer = DarkStatusErrorContainer,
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
        headerGradient = if (isDark) {
            listOf(palette.darkHeroStart, palette.darkHeroMid, palette.darkHeroEnd)
        } else {
            listOf(palette.headerStart, palette.headerMid, palette.headerEnd)
        },
        cardBorder = colorScheme.outlineVariant,
        success = if (isDark) DarkStatusSuccess else StatusSuccess,
        successContainer = if (isDark) DarkStatusSuccessContainer else StatusSuccessContainer,
        warning = if (isDark) DarkStatusWarning else StatusWarning,
        warningContainer = if (isDark) DarkStatusWarningContainer else StatusWarningContainer,
        error = if (isDark) DarkStatusError else StatusError,
        errorContainer = if (isDark) DarkStatusErrorContainer else StatusErrorContainer,
        info = if (isDark) DarkStatusInfo else StatusInfo,
        infoContainer = if (isDark) DarkStatusInfoContainer else StatusInfoContainer,
        purple = if (isDark) DarkAccentPurple else AccentPurple,
        purpleContainer = if (isDark) DarkAccentPurpleContainer else AccentPurpleContainer
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = Color.Transparent.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = Color.Transparent.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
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
