package com.bleelblep.glyphzenredesign.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.res.fontResource
import com.bleelblep.glyphzenredesign.R
import javax.inject.Inject
import javax.inject.Singleton

enum class FontVariant {
    HEADLINE, NDOT
}

@Singleton
class FontState @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    var currentVariant by mutableStateOf(settingsRepository.getFontVariant())
        private set

    val headlineFont = FontFamily(
        Font(R.font.ntype_82_headline, FontWeight.Normal),
        Font(R.font.ntype_82_headline, FontWeight.Medium),
        Font(R.font.ntype_82_headline, FontWeight.Bold)
    )

    val ndotFont = FontFamily(
        Font(R.font.ndot55caps, FontWeight.Normal),
        Font(R.font.ndot55caps, FontWeight.Medium),
        Font(R.font.ndot55caps, FontWeight.Bold)
    )

    val regularFont = FontFamily(
        Font(R.font.ntype_82_regular, FontWeight.Normal),
        Font(R.font.ntype_82_regular, FontWeight.Medium),
        Font(R.font.ntype_82_regular, FontWeight.Bold)
    )

    fun toggleFontVariant() {
        currentVariant = if (currentVariant == FontVariant.HEADLINE) {
            FontVariant.NDOT
        } else {
            FontVariant.HEADLINE
        }
        // Save the new variant to persistent storage
        settingsRepository.saveFontVariant(currentVariant)
    }

    fun getTitleFont(): FontFamily {
        return when (currentVariant) {
            FontVariant.HEADLINE -> headlineFont
            FontVariant.NDOT -> ndotFont
        }
    }

    fun getBodyFont(): FontFamily {
        return regularFont
    }
} 