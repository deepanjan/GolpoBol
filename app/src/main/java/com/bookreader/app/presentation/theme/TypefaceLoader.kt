package com.bookreader.app.presentation.theme

import android.content.Context
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.bookreader.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Typography helpers backed by the bundled OpenType fonts in `res/font`.
 *
 *  - Playfair Display  -> display / chapter / book titles
 *  - Cormorant Garamond-> body copy and narration text
 *  - Cinzel            -> small-caps UI labels
 */
object FontLoader {

    /** The font families used by the book UI. */
    fun fontFamilies(): FontFamilies = FontFamilies(
        playfairDisplay = FontFamily(
            Font(R.font.playfair_display_regular, FontWeight.Normal),
            Font(R.font.playfair_display_medium, FontWeight.Medium),
            Font(R.font.playfair_display_semibold, FontWeight.SemiBold),
            Font(R.font.playfair_display_bold, FontWeight.Bold),
        ),
        cormorantGaramond = FontFamily(
            Font(R.font.cormorant_garamond_regular, FontWeight.Normal),
            Font(R.font.cormorant_garamond_italic, FontWeight.Normal, FontStyle.Italic),
            Font(R.font.cormorant_garamond_bold, FontWeight.Bold),
        ),
        cinzel = FontFamily(
            Font(R.font.cinzel_regular, FontWeight.Normal),
            Font(R.font.cinzel_bold, FontWeight.Bold),
        ),
    )

    /** Kept for API compatibility with the original suspend loader. */
    suspend fun loadFonts(context: Context): FontFamilies = withContext(Dispatchers.IO) {
        fontFamilies()
    }

    /** Kept for API compatibility with the original synchronous loader. */
    fun loadFontsSync(context: Context): FontFamilies = fontFamilies()
}

data class FontFamilies(
    val playfairDisplay: FontFamily,
    val cormorantGaramond: FontFamily,
    val cinzel: FontFamily,
)

// System font fallback
object SystemFonts {
    val serif = FontFamily.Default
    val sansSerif = FontFamily.SansSerif
    val monospace = FontFamily.Monospace
}
