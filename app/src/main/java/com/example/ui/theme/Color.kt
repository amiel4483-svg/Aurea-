package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.model.AppAppearanceMode
import com.example.data.model.ReadingTheme
import java.util.Calendar

// Printed Book / E-Ink Semantic Tokens — NO bright digital colors!
// Default: warm bone cream paper, deep matte printing ink, dark charcoal, muted antique bronze-gold.
val PaperCreamBg = Color(0xFFF5F0E4)
val PaperCreamSurface = Color(0xFFFAF6EC)
val PaperCreamCard = Color(0xFFEEE8D9)
val PaperCreamBorder = Color(0xFFD0C6B2)
val InkBlack = Color(0xFF1D1B18)
val InkCharcoal = Color(0xFF2E2B26)
val InkMuted = Color(0xFF615B50)
val MutedAntiqueGold = Color(0xFF8A7243)
val MutedGoldSoft = Color(0xFFE7DEC9)

// Sepia Parchment
val SepiaBg = Color(0xFFEDE0C6)
val SepiaSurface = Color(0xFFF4E9D3)
val SepiaCard = Color(0xFFE4D5B7)
val SepiaBorder = Color(0xFFC4B08D)
val SepiaInk = Color(0xFF2F2316)
val SepiaMuted = Color(0xFF6E5B45)
val SepiaGold = Color(0xFF7B612C)

// True OLED Pure Black Night Paper
val OledBg = Color(0xFF000000)
val OledSurface = Color(0xFF0C0C0E)
val OledCard = Color(0xFF151416)
val OledBorder = Color(0xFF2A2723)
val OledInk = Color(0xFFDDD7CB)
val OledMuted = Color(0xFF888276)
val OledGold = Color(0xFFA68E55)

// Walnut Wood Shelf Tones
val WalnutTop = Color(0xFF4A3424)
val WalnutMid = Color(0xFF332216)
val WalnutDeep = Color(0xFF1E130B)
val WalnutLip = Color(0xFF5C422E)

// Muted Literary Highlight Inks (low-saturation, book-friendly)
val HighlightGold = Color(0xFFC9AE6C)
val HighlightAmber = Color(0xFFB88754)
val HighlightSage = Color(0xFF6E8C73)
val HighlightRose = Color(0xFFA66F76)

// Restraint semantic error
val BookError = Color(0xFF8F3D38)
val BookErrorDark = Color(0xFFC97872)

// Legacy aliases routed cleanly to semantic values so existing imports stay harmonious
val ObsidianBlack = PaperCreamBg
val ObsidianSurface = PaperCreamSurface
val ObsidianContainer = PaperCreamCard
val ObsidianContainerHigh = Color(0xFFE5DEC9)
val ObsidianBorder = PaperCreamBorder
val GoldPrimary = MutedAntiqueGold
val GoldBright = InkCharcoal
val GoldContainer = MutedGoldSoft
val OnGold = PaperCreamSurface
val IvoryText = InkBlack
val ParchmentMuted = InkMuted
val WarmError = BookError

data class AureaSkin(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val paperPanel: Color,
    val border: Color,
    val strongBorder: Color,
    val ink: Color,
    val mutedInk: Color,
    val accent: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val shelfTop: Color,
    val shelfMid: Color,
    val shelfDeep: Color,
    val shelfEdge: Color,
    val grainAlpha: Float,
    val error: Color,
    val pageEdgePaper: Color
)

fun AppAppearanceMode.resolveEffectiveTheme(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): ReadingTheme =
    when (this) {
        AppAppearanceMode.PAPER -> ReadingTheme.PAPER
        AppAppearanceMode.SEPIA -> ReadingTheme.SEPIA
        AppAppearanceMode.OLED -> ReadingTheme.OLED
        AppAppearanceMode.AUTO -> if (hourOfDay >= 20 || hourOfDay < 7) ReadingTheme.OLED else ReadingTheme.PAPER
    }

fun ReadingTheme.toSkin(): AureaSkin = when (this) {
    ReadingTheme.PAPER -> AureaSkin(
        isDark = false,
        background = PaperCreamBg,
        surface = PaperCreamSurface,
        paperPanel = PaperCreamCard,
        border = PaperCreamBorder,
        strongBorder = Color(0xFFA89E8A),
        ink = InkBlack,
        mutedInk = InkMuted,
        accent = MutedAntiqueGold,
        accentContainer = MutedGoldSoft,
        onAccent = PaperCreamSurface,
        shelfTop = WalnutTop,
        shelfMid = WalnutMid,
        shelfDeep = WalnutDeep,
        shelfEdge = WalnutLip,
        grainAlpha = 0.042f,
        error = BookError,
        pageEdgePaper = Color(0xFFEBE4D2)
    )
    ReadingTheme.SEPIA -> AureaSkin(
        isDark = false,
        background = SepiaBg,
        surface = SepiaSurface,
        paperPanel = SepiaCard,
        border = SepiaBorder,
        strongBorder = Color(0xFF9F8B69),
        ink = SepiaInk,
        mutedInk = SepiaMuted,
        accent = SepiaGold,
        accentContainer = Color(0xFFDDCCA8),
        onAccent = SepiaSurface,
        shelfTop = Color(0xFF523925),
        shelfMid = Color(0xFF392618),
        shelfDeep = Color(0xFF21140B),
        shelfEdge = Color(0xFF694B33),
        grainAlpha = 0.055f,
        error = BookError,
        pageEdgePaper = Color(0xFFE1D2B4)
    )
    ReadingTheme.OBSIDIAN -> AureaSkin(
        isDark = true,
        background = Color(0xFF141312),
        surface = Color(0xFF1C1B19),
        paperPanel = Color(0xFF24221F),
        border = Color(0xFF38342E),
        strongBorder = Color(0xFF524B41),
        ink = Color(0xFFE0DACD),
        mutedInk = Color(0xFF968F82),
        accent = OledGold,
        accentContainer = Color(0xFF2A2418),
        onAccent = Color(0xFF141312),
        shelfTop = Color(0xFF2D2016),
        shelfMid = Color(0xFF1D140D),
        shelfDeep = Color(0xFF0E0A06),
        shelfEdge = Color(0xFF3D2C1F),
        grainAlpha = 0.032f,
        error = BookErrorDark,
        pageEdgePaper = Color(0xFF2C2925)
    )
    ReadingTheme.OLED -> AureaSkin(
        isDark = true,
        background = OledBg,
        surface = OledSurface,
        paperPanel = OledCard,
        border = OledBorder,
        strongBorder = Color(0xFF423D35),
        ink = OledInk,
        mutedInk = OledMuted,
        accent = OledGold,
        accentContainer = Color(0xFF221E15),
        onAccent = OledBg,
        shelfTop = Color(0xFF241A12),
        shelfMid = Color(0xFF150F0A),
        shelfDeep = Color(0xFF060403),
        shelfEdge = Color(0xFF33261B),
        grainAlpha = 0.024f,
        error = BookErrorDark,
        pageEdgePaper = Color(0xFF23211D)
    )
}

data class ReaderPalette(
    val background: Color,
    val pageSurface: Color,
    val ink: Color,
    val mutedInk: Color,
    val accent: Color,
    val spineDark: Color,
    val spineHighlight: Color,
    val chromeBg: Color,
    val isDark: Boolean,
    val pageBorder: Color,
    val grainAlpha: Float
)

fun ReadingTheme.palette(): ReaderPalette = when (this) {
    ReadingTheme.PAPER -> ReaderPalette(
        background = Color(0xFFECE5D5),
        pageSurface = Color(0xFFF7F2E7),
        ink = InkBlack,
        mutedInk = InkMuted,
        accent = MutedAntiqueGold,
        spineDark = Color(0xFFCFC4AE),
        spineHighlight = Color(0xFFFCF9F2),
        chromeBg = Color(0xF5F2EBDC),
        isDark = false,
        pageBorder = Color(0xFFD5CCB8),
        grainAlpha = 0.045f
    )
    ReadingTheme.SEPIA -> ReaderPalette(
        background = Color(0xFFE3D3B5),
        pageSurface = Color(0xFFF2E6CE),
        ink = SepiaInk,
        mutedInk = SepiaMuted,
        accent = SepiaGold,
        spineDark = Color(0xFFC2AC86),
        spineHighlight = Color(0xFFFAF0DC),
        chromeBg = Color(0xF5EADBC0),
        isDark = false,
        pageBorder = Color(0xFFC7B28E),
        grainAlpha = 0.055f
    )
    ReadingTheme.OBSIDIAN -> ReaderPalette(
        background = Color(0xFF0D0C0B),
        pageSurface = Color(0xFF161513),
        ink = Color(0xFFE1DBCE),
        mutedInk = Color(0xFF948D80),
        accent = OledGold,
        spineDark = Color(0xFF050504),
        spineHighlight = Color(0xFF282520),
        chromeBg = Color(0xF5121110),
        isDark = true,
        pageBorder = Color(0xFF2C2924),
        grainAlpha = 0.030f
    )
    ReadingTheme.OLED -> ReaderPalette(
        background = Color(0xFF000000),
        pageSurface = Color(0xFF000000),
        ink = OledInk,
        mutedInk = OledMuted,
        accent = OledGold,
        spineDark = Color(0xFF181614),
        spineHighlight = Color(0xFF2B2720),
        chromeBg = Color(0xF5070707),
        isDark = true,
        pageBorder = Color(0xFF24211D),
        grainAlpha = 0.020f
    )
}
