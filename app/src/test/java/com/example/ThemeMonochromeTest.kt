package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberSpark
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CobaltGlow
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.CyanMist
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.DimSlate
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InstagramPink
import com.example.ui.theme.LightGray
import com.example.ui.theme.MutedGray
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeutralBorder
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import com.example.ui.theme.YouTubeRed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeMonochromeTest {

    @Test
    fun corePaletteMatchesPureBlackAndWhiteSpec() {
        assertEquals(Color(0xFF000000), PureBlack)
        assertEquals(Color(0xFF1A1A1A), CharcoalSurface)
        assertEquals(Color(0xFFFFFFFF), PureWhite)
        assertEquals(Color(0xFFBDBDBD), LightGray)
        assertEquals(Color(0xFF444444), NeutralBorder)
    }

    @Test
    fun allThemeColorTokensAreStrictlyAchromatic() {
        val allTokens = listOf(
            "PureBlack" to PureBlack,
            "CharcoalSurface" to CharcoalSurface,
            "ElevatedCharcoal" to ElevatedCharcoal,
            "PureWhite" to PureWhite,
            "LightGray" to LightGray,
            "MutedGray" to MutedGray,
            "NeutralBorder" to NeutralBorder,
            "CosmicVoid" to CosmicVoid,
            "DeepSpace" to DeepSpace,
            "NebulaSurface" to NebulaSurface,
            "ElevatedCard" to ElevatedCard,
            "GlassBorder" to GlassBorder,
            "ElectricBlue" to ElectricBlue,
            "CobaltGlow" to CobaltGlow,
            "NeonPurple" to NeonPurple,
            "DeepViolet" to DeepViolet,
            "CyanMist" to CyanMist,
            "OrchidGlow" to OrchidGlow,
            "StarlightWhite" to StarlightWhite,
            "SilverMist" to SilverMist,
            "MutedSlate" to MutedSlate,
            "DimSlate" to DimSlate,
            "EmeraldPulse" to EmeraldPulse,
            "AmberSpark" to AmberSpark,
            "RoseAlert" to RoseAlert,
            "FacebookBlue" to FacebookBlue,
            "InstagramPink" to InstagramPink,
            "YouTubeRed" to YouTubeRed
        )

        allTokens.forEach { (name, color) ->
            assertTrue(
                "Expected $name to be strictly achromatic (R == G == B), but was ($color)",
                color.red == color.green && color.green == color.blue
            )
        }
    }
}
