package com.bookreader.app.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookreader.app.R
import com.bookreader.app.domain.model.AppTheme

// Custom color schemes for book-like feel
object BookColorSchemes {
    // Light: Warm paper, dark ink, gold accents
    val Light = lightColorScheme(
        surface = Color(0xFFFDF6E3),        // Paper cream
        surfaceVariant = Color(0xFFF5E6C8), // Slightly darker paper
        surfaceContainerHigh = Color(0xFFE8DCC8),
        surfaceContainerHighest = Color(0xFFDCC8B0),
        primary = Color(0xFF8B6914),        // Gold
        primaryContainer = Color(0xFFFFF3D4),
        secondary = Color(0xFF5D4E37),      // Dark brown ink
        secondaryContainer = Color(0xFFF0E6D8),
        tertiary = Color(0xFF6B4423),       // Leather brown
        tertiaryContainer = Color(0xFFF5E6D3),
        onSurface = Color(0xFF2D2926),      // Near-black ink
        onSurfaceVariant = Color(0xFF4A4030),
        onPrimary = Color(0xFFFFFFFF),
        onPrimaryContainer = Color(0xFF3D2E00),
        onSecondary = Color(0xFFFFFFFF),
        onSecondaryContainer = Color(0xFF1F1808),
        outline = Color(0xFFC9B896),        // Paper edge
        outlineVariant = Color(0xFFDCC8B0),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFF1C1812),
        inverseOnSurface = Color(0xFFF5E6C8),
        inversePrimary = Color(0xFFD4A843),
    )

    // Dark: Dark parchment, warm white text, copper accents
    val Dark = darkColorScheme(
        surface = Color(0xFF1C1812),        // Dark parchment
        surfaceVariant = Color(0xFF28241C),
        surfaceContainerHigh = Color(0xFF342F24),
        surfaceContainerHighest = Color(0xFF3E382A),
        primary = Color(0xFFD4A843),        // Bright gold
        primaryContainer = Color(0xFF4A3B00),
        secondary = Color(0xFFC9B896),      // Warm gray
        secondaryContainer = Color(0xFF3D3628),
        tertiary = Color(0xFFE8C56D),       // Warm amber
        tertiaryContainer = Color(0xFF4A3B00),
        onSurface = Color(0xFFF5E6C8),      // Warm white
        onSurfaceVariant = Color(0xFFDCC8B0),
        onPrimary = Color(0xFF1A1200),
        onPrimaryContainer = Color(0xFFFFF3D4),
        onSecondary = Color(0xFF1A1608),
        onSecondaryContainer = Color(0xFFF5E6D8),
        outline = Color(0xFF4A4030),
        outlineVariant = Color(0xFF3E382A),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFFF5E6C8),
        inverseOnSurface = Color(0xFF1C1812),
        inversePrimary = Color(0xFF8B6914),
    )

    // Sepia: Vintage book feel
    val Sepia = lightColorScheme(
        surface = Color(0xFFF4ECD8),        // Sepia paper
        surfaceVariant = Color(0xFFE8DCC8),
        surfaceContainerHigh = Color(0xFFDCC8B0),
        surfaceContainerHighest = Color(0xFFD0BCA0),
        primary = Color(0xFF5D4037),        // Dark brown
        primaryContainer = Color(0xFFE8DCC8),
        secondary = Color(0xFF6D4C41),      // Medium brown
        secondaryContainer = Color(0xFFF0E0D0),
        tertiary = Color(0xFF8D6E63),       // Muted brown
        tertiaryContainer = Color(0xFFF5E0D0),
        onSurface = Color(0xFF3E2723),      // Dark brown text
        onSurfaceVariant = Color(0xFF5D4037),
        onPrimary = Color(0xFFFFFFFF),
        onPrimaryContainer = Color(0xFF3E2723),
        onSecondary = Color(0xFFFFFFFF),
        onSecondaryContainer = Color(0xFF3E2723),
        outline = Color(0xFFBCAA96),
        outlineVariant = Color(0xFFD0BCA0),
        scrim = Color(0xFF000000),
        inverseSurface = Color(0xFF3E2723),
        inverseOnSurface = Color(0xFFF4ECD8),
        inversePrimary = Color(0xFFD7CCC8),
    )
}

// Typography for book reading
object BookTypography {
    private val PlayfairBold = FontFamily(Font(R.font.playfair_display_bold, FontWeight.Bold))
    private val PlayfairSemiBold = FontFamily(Font(R.font.playfair_display_semibold, FontWeight.SemiBold))
    private val PlayfairMedium = FontFamily(Font(R.font.playfair_display_medium, FontWeight.Medium))
    private val PlayfairRegular = FontFamily(Font(R.font.playfair_display_regular, FontWeight.Normal))

    private val CormorantRegular = FontFamily(Font(R.font.cormorant_garamond_regular, FontWeight.Normal))
    private val CormorantItalic = FontFamily(
        Font(R.font.cormorant_garamond_italic, FontWeight.Normal, FontStyle.Italic)
    )
    private val CormorantBold = FontFamily(Font(R.font.cormorant_garamond_bold, FontWeight.Bold))

    private val CinzelRegular = FontFamily(Font(R.font.cinzel_regular, FontWeight.Normal))
    private val CinzelBold = FontFamily(Font(R.font.cinzel_bold, FontWeight.Bold))

    // Display fonts (titles, headings) - Elegant serif
    val displayLarge = TextStyle(
        fontFamily = PlayfairBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.5.sp,
    )

    val displayMedium = TextStyle(
        fontFamily = PlayfairSemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.3.sp,
    )

    val displaySmall = TextStyle(
        fontFamily = PlayfairMedium,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.2.sp,
    )

    // Body fonts (reading text) - Readable serif
    val bodyLarge = TextStyle(
        fontFamily = CormorantRegular,
        fontSize = 18.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.2.sp,
    )

    val bodyMedium = TextStyle(
        fontFamily = CormorantRegular,
        fontSize = 16.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.15.sp,
    )

    val bodySmall = TextStyle(
        fontFamily = CormorantRegular,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    )

    // Label fonts (UI elements) - Small-caps serif
    val labelLarge = TextStyle(
        fontFamily = CinzelRegular,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 1.5.sp,
    )

    val labelMedium = TextStyle(
        fontFamily = CinzelRegular,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 1.2.sp,
    )

    val labelSmall = TextStyle(
        fontFamily = CinzelRegular,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.0.sp,
    )

    // Reading-specific styles
    val readingText = TextStyle(
        fontFamily = CormorantRegular,
        fontSize = 18.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.2.sp,
    )

    val readingTextLarge = TextStyle(
        fontFamily = CormorantRegular,
        fontSize = 22.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.3.sp,
    )

    val chapterTitle = TextStyle(
        fontFamily = PlayfairBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.5.sp,
    )

    val bookTitle = TextStyle(
        fontFamily = PlayfairBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.3.sp,
    )

    val bookAuthor = TextStyle(
        fontFamily = CormorantItalic,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    )
}

// Custom shapes for book-like UI
object BookShapes {
    val pageCorner = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    val bookSpine = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    val buttonRound = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    val cardRound = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    val sheetRound = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val pill = androidx.compose.foundation.shape.RoundedCornerShape(100.dp)
}

// Material 3 typography built from the book fonts
internal val MaterialBookTypography: androidx.compose.material3.Typography =
    androidx.compose.material3.Typography(
        displayLarge = BookTypography.displayLarge,
        displayMedium = BookTypography.displayMedium,
        displaySmall = BookTypography.displaySmall,
        headlineLarge = BookTypography.displaySmall,
        headlineMedium = BookTypography.bodyLarge,
        headlineSmall = BookTypography.bodyMedium,
        titleLarge = BookTypography.labelLarge,
        titleMedium = BookTypography.labelMedium,
        titleSmall = BookTypography.labelSmall,
        bodyLarge = BookTypography.bodyLarge,
        bodyMedium = BookTypography.bodyMedium,
        bodySmall = BookTypography.bodySmall,
        labelLarge = BookTypography.labelLarge,
        labelMedium = BookTypography.labelMedium,
        labelSmall = BookTypography.labelSmall,
    )

// Material 3 shapes built from the book shapes
internal val MaterialBookShapes: androidx.compose.material3.Shapes =
    androidx.compose.material3.Shapes(
        extraSmall = BookShapes.pageCorner,
        small = BookShapes.buttonRound,
        medium = BookShapes.cardRound,
        large = BookShapes.sheetRound,
        extraLarge = BookShapes.pill,
    )

/**
 * Theme entry point.
 *
 * Exposed as an `object` with an `invoke` operator so that both usages work:
 *   - `BookTheme { ... }`      -> applies the book theme around the content
 *   - `BookTheme.bookColors`   -> current book palette (composition-aware)
 */
object BookTheme {

    @Composable
    operator fun invoke(
        darkTheme: Boolean = isSystemInDarkTheme(),
        themeType: AppTheme = AppTheme.SYSTEM,
        content: @Composable () -> Unit
    ) {
        val colorScheme = when (themeType) {
            AppTheme.LIGHT -> BookColorSchemes.Light
            AppTheme.DARK -> BookColorSchemes.Dark
            AppTheme.SEPIA -> BookColorSchemes.Sepia
            AppTheme.SYSTEM -> if (darkTheme) BookColorSchemes.Dark else BookColorSchemes.Light
        }

        MaterialTheme(
            colorScheme = colorScheme,
            typography = MaterialBookTypography,
            shapes = MaterialBookShapes,
            content = content,
        )
    }

    /** Current book palette, derived from the active Material 3 color scheme. */
    val bookColors: BookColors
        @Composable get() = BookColors.fromColorScheme(MaterialTheme.colorScheme)

    /** Typography used across the book UI. */
    val bookTypography: BookTypography
        get() = BookTypography

    /** Corner shapes used across the book UI. */
    val bookShapes: BookShapes
        get() = BookShapes
}

// Extension properties for easy access
val androidx.compose.material3.MaterialTheme.bookColors: BookColors
    @Composable get() = BookColors.fromColorScheme(colorScheme)

val androidx.compose.material3.MaterialTheme.bookTypography: BookTypography
    get() = BookTypography

val androidx.compose.material3.MaterialTheme.bookShapes: BookShapes
    get() = BookShapes

// Custom color accessors
data class BookColors(
    val paper: Color,
    val paperDark: Color,
    val ink: Color,
    val inkLight: Color,
    val gold: Color,
    val goldLight: Color,
    val leather: Color,
    val shadow: Color,
    val highlight: Color,
    val highlightText: Color,
    val textRead: Color,
    val pageEdge: Color,
) {
    companion object {
        fun fromColorScheme(scheme: ColorScheme): BookColors {
            val isDark = scheme.surface.luminance() < 0.5f
            return if (isDark) {
                BookColors(
                    paper = scheme.surface,
                    paperDark = scheme.surfaceVariant,
                    ink = scheme.onSurface,
                    inkLight = scheme.onSurfaceVariant,
                    gold = scheme.primary,
                    goldLight = scheme.primaryContainer,
                    leather = scheme.tertiary,
                    shadow = scheme.scrim,
                    highlight = Color(0xFFD4A843),
                    highlightText = Color(0xFF1A1200),
                    textRead = scheme.onSurface.copy(alpha = 0.5f),
                    pageEdge = scheme.outline,
                )
            } else {
                BookColors(
                    paper = scheme.surface,
                    paperDark = scheme.surfaceVariant,
                    ink = scheme.onSurface,
                    inkLight = scheme.onSurfaceVariant,
                    gold = scheme.primary,
                    goldLight = scheme.primaryContainer,
                    leather = scheme.tertiary,
                    shadow = scheme.scrim,
                    highlight = Color(0xFFFFD700),
                    highlightText = Color(0xFF2D2926),
                    textRead = scheme.onSurface.copy(alpha = 0.4f),
                    pageEdge = scheme.outline,
                )
            }
        }
    }
}
