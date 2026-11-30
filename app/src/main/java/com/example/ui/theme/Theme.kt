package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AppColorTheme(
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val lightLabelKu: String
) {
    EMERALD_GOLD(Color(0xFF0F5132), Color(0xFF9A6700), "سەوز و زێڕین"),
    ROYAL_NAVY(Color(0xFF1E3A8A), Color(0xFF0284C7), "شینی شاهانە"),
    AMBER_BRONZE(Color(0xFF92400E), Color(0xFFD97706), "زێڕینی گەرم"),
    CRIMSON_RUBY(Color(0xFF881337), Color(0xFFBE123C), "یاقووتی سوور"),
    PLUM_VIOLET(Color(0xFF581C87), Color(0xFF7C3AED), "مۆری شاهانە"),
    TEAL_OCEAN(Color(0xFF115E59), Color(0xFF0D9488), "فیروزەیی دەریا");

    companion object {
        fun fromRaw(raw: String?): AppColorTheme =
            entries.firstOrNull { it.name == raw } ?: EMERALD_GOLD
    }
}

private fun buildLightScheme(preset: AppColorTheme): ColorScheme = when (preset) {
    AppColorTheme.EMERALD_GOLD -> lightColorScheme(
        primary = EmeraldPrimary,
        onPrimary = Color.White,
        primaryContainer = EmeraldContainer,
        onPrimaryContainer = OnEmeraldContainer,
        secondary = BrassSecondary,
        onSecondary = Color.White,
        secondaryContainer = BrassContainer,
        onSecondaryContainer = OnBrassContainer,
        tertiary = SlateTertiary,
        onTertiary = Color.White,
        tertiaryContainer = SlateContainer,
        onTertiaryContainer = OnSlateContainer,
        background = IvoryBackground,
        onBackground = InkOnIvory,
        surface = IvorySurface,
        onSurface = InkOnIvory,
        surfaceVariant = IvorySurfaceVariant,
        onSurfaceVariant = InkMuted,
        outline = IvoryOutline,
        error = DebitCrimson,
        onError = Color.White,
        errorContainer = DebitCrimsonBg,
        onErrorContainer = DebitCrimson
    )

    AppColorTheme.ROYAL_NAVY -> lightColorScheme(
        primary = Color(0xFF1E3A8A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF172554),
        secondary = Color(0xFF0284C7),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF0C4A6E),
        tertiary = Color(0xFF4338CA),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE0E7FF),
        onTertiaryContainer = Color(0xFF1E1B4B),
        background = Color(0xFFF6F8FC),
        onBackground = Color(0xFF111827),
        surface = Color.White,
        onSurface = Color(0xFF111827),
        surfaceVariant = Color(0xFFE9EFF8),
        onSurfaceVariant = Color(0xFF4B5563),
        outline = Color(0xFFCBD5E1),
        error = DebitCrimson,
        onError = Color.White,
        errorContainer = DebitCrimsonBg,
        onErrorContainer = DebitCrimson
    )

    AppColorTheme.AMBER_BRONZE -> lightColorScheme(
        primary = Color(0xFF92400E),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF451A03),
        secondary = Color(0xFFD97706),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFEDD5),
        onSecondaryContainer = Color(0xFF7C2D12),
        tertiary = Color(0xFF57534E),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE7E5E4),
        onTertiaryContainer = Color(0xFF1C1917),
        background = Color(0xFFFDFBF7),
        onBackground = Color(0xFF1C1917),
        surface = Color.White,
        onSurface = Color(0xFF1C1917),
        surfaceVariant = Color(0xFFF5EFE6),
        onSurfaceVariant = Color(0xFF57534E),
        outline = Color(0xFFD6CCC2),
        error = DebitCrimson,
        onError = Color.White,
        errorContainer = DebitCrimsonBg,
        onErrorContainer = DebitCrimson
    )

    AppColorTheme.CRIMSON_RUBY -> lightColorScheme(
        primary = Color(0xFF881337),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE4E6),
        onPrimaryContainer = Color(0xFF4C0519),
        secondary = Color(0xFF9A6700),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFEF3C7),
        onSecondaryContainer = Color(0xFF451A03),
        tertiary = Color(0xFF475569),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE2E8F0),
        onTertiaryContainer = Color(0xFF0F172A),
        background = Color(0xFFFFFAFA),
        onBackground = Color(0xFF1F1215),
        surface = Color.White,
        onSurface = Color(0xFF1F1215),
        surfaceVariant = Color(0xFFF9ECEF),
        onSurfaceVariant = Color(0xFF5C4B50),
        outline = Color(0xFFE2CFD4),
        error = DebitCrimson,
        onError = Color.White,
        errorContainer = DebitCrimsonBg,
        onErrorContainer = DebitCrimson
    )

    AppColorTheme.PLUM_VIOLET -> lightColorScheme(
        primary = Color(0xFF581C87),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF3E8FF),
        onPrimaryContainer = Color(0xFF3B0764),
        secondary = Color(0xFF7C3AED),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEDE9FE),
        onSecondaryContainer = Color(0xFF2E1065),
        tertiary = Color(0xFF0F766E),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFCCFBF1),
        onTertiaryContainer = Color(0xFF134E4A),
        background = Color(0xFFFAF8FF),
        onBackground = Color(0xFF1A1523),
        surface = Color.White,
        onSurface = Color(0xFF1A1523),
        surfaceVariant = Color(0xFFF1ECF9),
        onSurfaceVariant = Color(0xFF554D63),
        outline = Color(0xFFD8CFE8),
        error = DebitCrimson,
        onError = Color.White,
        errorContainer = DebitCrimsonBg,
        onErrorContainer = DebitCrimson
    )

    AppColorTheme.TEAL_OCEAN -> lightColorScheme(
        primary = Color(0xFF115E59),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFCCFBF1),
        onPrimaryContainer = Color(0xFF042F2E),
        secondary = Color(0xFF0284C7),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF0C4A6E),
        tertiary = Color(0xFFD97706),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFEF3C7),
        onTertiaryContainer = Color(0xFF451A03),
        background = Color(0xFFF5FAFA),
        onBackground = Color(0xFF0F1D1C),
        surface = Color.White,
        onSurface = Color(0xFF0F1D1C),
        surfaceVariant = Color(0xFFE6F1F0),
        onSurfaceVariant = Color(0xFF475C5A),
        outline = Color(0xFFC2D6D4),
        error = DebitCrimson,
        onError = Color.White,
        errorContainer = DebitCrimsonBg,
        onErrorContainer = DebitCrimson
    )
}

private fun buildDarkScheme(preset: AppColorTheme): ColorScheme = when (preset) {
    AppColorTheme.EMERALD_GOLD -> darkColorScheme(
        primary = DarkEmeraldPrimary,
        onPrimary = DarkOnEmerald,
        primaryContainer = DarkEmeraldContainer,
        onPrimaryContainer = DarkOnEmeraldContainer,
        secondary = DarkBrassSecondary,
        onSecondary = Color(0xFF2B1D00),
        secondaryContainer = DarkBrassContainer,
        onSecondaryContainer = Color(0xFFFDE68A),
        tertiary = Color(0xFF93C5FD),
        onTertiary = Color(0xFF0A2533),
        background = DarkBackground,
        onBackground = DarkInk,
        surface = DarkSurface,
        onSurface = DarkInk,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkInkMuted,
        outline = DarkOutline,
        error = DebitCrimsonDark,
        onError = Color(0xFF450A0A),
        errorContainer = DebitCrimsonBgDark,
        onErrorContainer = DebitCrimsonDark
    )

    AppColorTheme.ROYAL_NAVY -> darkColorScheme(
        primary = Color(0xFF93C5FD),
        onPrimary = Color(0xFF0F1E4A),
        primaryContainer = Color(0xFF1E3A8A),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFF38BDF8),
        onSecondary = Color(0xFF082F49),
        secondaryContainer = Color(0xFF0C4A6E),
        onSecondaryContainer = Color(0xFFE0F2FE),
        tertiary = Color(0xFFA5B4FC),
        onTertiary = Color(0xFF1E1B4B),
        background = Color(0xFF0B101B),
        onBackground = Color(0xFFE5EAF5),
        surface = Color(0xFF121A2B),
        onSurface = Color(0xFFE5EAF5),
        surfaceVariant = Color(0xFF1D2840),
        onSurfaceVariant = Color(0xFF9CA9C2),
        outline = Color(0xFF33415C),
        error = DebitCrimsonDark,
        onError = Color(0xFF450A0A),
        errorContainer = DebitCrimsonBgDark,
        onErrorContainer = DebitCrimsonDark
    )

    AppColorTheme.AMBER_BRONZE -> darkColorScheme(
        primary = Color(0xFFFCD34D),
        onPrimary = Color(0xFF3B1B04),
        primaryContainer = Color(0xFF78350F),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFFFDBA74),
        onSecondary = Color(0xFF431407),
        secondaryContainer = Color(0xFF7C2D12),
        onSecondaryContainer = Color(0xFFFFEDD5),
        tertiary = Color(0xFFD6D3D1),
        onTertiary = Color(0xFF1C1917),
        background = Color(0xFF14110E),
        onBackground = Color(0xFFF5EFEA),
        surface = Color(0xFF1F1A15),
        onSurface = Color(0xFFF5EFEA),
        surfaceVariant = Color(0xFF2D251E),
        onSurfaceVariant = Color(0xFFB8ABA0),
        outline = Color(0xFF473B30),
        error = DebitCrimsonDark,
        onError = Color(0xFF450A0A),
        errorContainer = DebitCrimsonBgDark,
        onErrorContainer = DebitCrimsonDark
    )

    AppColorTheme.CRIMSON_RUBY -> darkColorScheme(
        primary = Color(0xFFFDA4AF),
        onPrimary = Color(0xFF4C0519),
        primaryContainer = Color(0xFF881337),
        onPrimaryContainer = Color(0xFFFFE4E6),
        secondary = Color(0xFFFBBF24),
        onSecondary = Color(0xFF2B1D00),
        secondaryContainer = Color(0xFF473308),
        onSecondaryContainer = Color(0xFFFDE68A),
        tertiary = Color(0xFFCBD5E1),
        onTertiary = Color(0xFF0F172A),
        background = Color(0xFF170D10),
        onBackground = Color(0xFFF7ECEE),
        surface = Color(0xFF221419),
        onSurface = Color(0xFFF7ECEE),
        surfaceVariant = Color(0xFF321E25),
        onSurfaceVariant = Color(0xFFC2A8B0),
        outline = Color(0xFF4D313B),
        error = DebitCrimsonDark,
        onError = Color(0xFF450A0A),
        errorContainer = DebitCrimsonBgDark,
        onErrorContainer = DebitCrimsonDark
    )

    AppColorTheme.PLUM_VIOLET -> darkColorScheme(
        primary = Color(0xFFD8B4FE),
        onPrimary = Color(0xFF3B0764),
        primaryContainer = Color(0xFF581C87),
        onPrimaryContainer = Color(0xFFF3E8FF),
        secondary = Color(0xFFA78BFA),
        onSecondary = Color(0xFF2E1065),
        secondaryContainer = Color(0xFF4C1D95),
        onSecondaryContainer = Color(0xFFEDE9FE),
        tertiary = Color(0xFF5EEAD4),
        onTertiary = Color(0xFF042F2E),
        background = Color(0xFF120E1A),
        onBackground = Color(0xFFF1ECF9),
        surface = Color(0xFF1C1628),
        onSurface = Color(0xFFF1ECF9),
        surfaceVariant = Color(0xFF2A223B),
        onSurfaceVariant = Color(0xFFB3A7C9),
        outline = Color(0xFF44375C),
        error = DebitCrimsonDark,
        onError = Color(0xFF450A0A),
        errorContainer = DebitCrimsonBgDark,
        onErrorContainer = DebitCrimsonDark
    )

    AppColorTheme.TEAL_OCEAN -> darkColorScheme(
        primary = Color(0xFF5EEAD4),
        onPrimary = Color(0xFF042F2E),
        primaryContainer = Color(0xFF115E59),
        onPrimaryContainer = Color(0xFFCCFBF1),
        secondary = Color(0xFF38BDF8),
        onSecondary = Color(0xFF082F49),
        secondaryContainer = Color(0xFF0C4A6E),
        onSecondaryContainer = Color(0xFFE0F2FE),
        tertiary = Color(0xFFFCD34D),
        onTertiary = Color(0xFF3B1B04),
        background = Color(0xFF0B1414),
        onBackground = Color(0xFFE7F2F1),
        surface = Color(0xFF12201F),
        onSurface = Color(0xFFE7F2F1),
        surfaceVariant = Color(0xFF1D302F),
        onSurfaceVariant = Color(0xFF9AB4B2),
        outline = Color(0xFF304D4B),
        error = DebitCrimsonDark,
        onError = Color(0xFF450A0A),
        errorContainer = DebitCrimsonBgDark,
        onErrorContainer = DebitCrimsonDark
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HaresLedgerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorTheme: AppColorTheme = AppColorTheme.EMERALD_GOLD,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) buildDarkScheme(colorTheme) else buildLightScheme(colorTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
