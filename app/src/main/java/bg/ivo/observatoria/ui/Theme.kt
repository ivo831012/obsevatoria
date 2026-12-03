package bg.ivo.observatoria.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import bg.ivo.observatoria.R

@Immutable
data class Palette(
    val id: String,
    val title: String,
    val bg0: Color,
    val bg1: Color,
    val nebulaA: Color,
    val nebulaB: Color,
    val accent: Color,
    val accent2: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val glass: Color,
    val glassEdge: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
    val star: Color,
    val isRed: Boolean = false
)

object Palettes {
    private fun base(id: String, title: String, bg0: Long, bg1: Long, nA: Long, nB: Long, a: Long, a2: Long) = Palette(
        id, title, Color(bg0), Color(bg1), Color(nA), Color(nB), Color(a), Color(a2),
        text = Color(0xFFF4F1FF), textDim = Color(0xFFB9B4D6), textFaint = Color(0xFF7D7899),
        glass = Color(0x1FFFFFFF), glassEdge = Color(0x33FFFFFF),
        good = Color(0xFF6CF2B0), warn = Color(0xFFFFC966), bad = Color(0xFFFF6B7A), star = Color.White
    )

    val nebula = base("nebula", "Мъглявина", 0xFF05050F, 0xFF130D2C, 0xFF5B2A9E, 0xFFA0306E, 0xFFB79CFF, 0xFFFF7AD9)
    val aurora = base("aurora", "Сияние", 0xFF030A0E, 0xFF07202A, 0xFF0E6B5E, 0xFF1B3F92, 0xFF5CF2B5, 0xFF4CC3FF)
    val mars = base("mars", "Марс", 0xFF0B0505, 0xFF1D0C0A, 0xFF8A2E12, 0xFF5E1D3E, 0xFFFFA162, 0xFFFFD27A)
    val sapphire = base("sapphire", "Сапфир", 0xFF03050E, 0xFF0A1330, 0xFF1C3C9A, 0xFF4A1E8A, 0xFF7FB2FF, 0xFFA9F1FF)

    val presets = listOf(nebula, aurora, mars, sapphire)

    fun custom(hue: Float): Palette = base("custom", "Твой цвят", 0, 0, 0, 0, 0, 0).copy(
        bg0 = Color.hsv(hue, 0.55f, 0.05f), bg1 = Color.hsv(hue, 0.6f, 0.15f),
        nebulaA = Color.hsv(hue, 0.7f, 0.55f), nebulaB = Color.hsv((hue + 55f) % 360f, 0.65f, 0.45f),
        accent = Color.hsv(hue, 0.45f, 1f), accent2 = Color.hsv((hue + 40f) % 360f, 0.5f, 1f)
    )

    val red = Palette(
        "red", "Нощно червено", Color(0xFF000000), Color(0xFF0C0000), Color(0xFF3A0000), Color(0xFF240000),
        Color(0xFFFF3B2F), Color(0xFFC2261E), Color(0xFFFF5A4A), Color(0xFFB8392E), Color(0xFF7A231C),
        Color(0x1AFF2A1A), Color(0x40FF3B2F), Color(0xFFFF6A50), Color(0xFFE0402F), Color(0xFF9E1E16), Color(0xFFFF4A3A), true
    )

    fun of(id: String, hue: Float, redMode: Boolean): Palette = when {
        redMode -> red
        id == "custom" -> custom(hue)
        else -> presets.firstOrNull { it.id == id } ?: nebula
    }
}

val LocalPalette = staticCompositionLocalOf { Palettes.nebula }

val Display = FontFamily(
    Font(R.font.unbounded, FontWeight.Light),
    Font(R.font.unbounded, FontWeight.Normal),
    Font(R.font.unbounded, FontWeight.SemiBold),
    Font(R.font.unbounded, FontWeight.Bold),
    Font(R.font.unbounded, FontWeight.Black)
)

val Body = FontFamily(
    Font(R.font.manrope, FontWeight.Light),
    Font(R.font.manrope, FontWeight.Normal),
    Font(R.font.manrope, FontWeight.Medium),
    Font(R.font.manrope, FontWeight.SemiBold),
    Font(R.font.manrope, FontWeight.Bold),
    Font(R.font.manrope, FontWeight.ExtraBold)
)

object T {
    fun display(size: TextUnit, weight: FontWeight = FontWeight.SemiBold, color: Color = Color.Unspecified) =
        TextStyle(fontFamily = Display, fontWeight = weight, fontSize = size, color = color, letterSpacing = (-0.01).em, lineHeight = size * 1.15f)

    fun body(size: TextUnit = 15.sp, weight: FontWeight = FontWeight.Normal, color: Color = Color.Unspecified) =
        TextStyle(fontFamily = Body, fontWeight = weight, fontSize = size, color = color, lineHeight = size * 1.45f)

    fun label(size: TextUnit = 11.sp, color: Color = Color.Unspecified) =
        TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = size, color = color, letterSpacing = 0.14.em)

    val numeric = TextStyle(fontFamily = Display, fontWeight = FontWeight.Light)
}
