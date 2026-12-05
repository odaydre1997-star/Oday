package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R

val CairoFontFamily = FontFamily(Font(R.font.cairo, FontWeight.Normal), Font(R.font.cairo, FontWeight.Bold))
val TajawalFontFamily = FontFamily(Font(R.font.tajawal, FontWeight.Normal), Font(R.font.tajawal, FontWeight.Bold))
val AmiriFontFamily = FontFamily(Font(R.font.amiri, FontWeight.Normal), Font(R.font.amiri, FontWeight.Bold))
val MontserratFontFamily = FontFamily(Font(R.font.montserrat, FontWeight.Normal), Font(R.font.montserrat, FontWeight.Bold))
val PoppinsFontFamily = FontFamily(Font(R.font.poppins, FontWeight.Normal), Font(R.font.poppins, FontWeight.Bold))
val PlayfairFontFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal), Font(R.font.playfair_display, FontWeight.Bold))
val PacificoFontFamily = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
val OswaldFontFamily = FontFamily(Font(R.font.oswald, FontWeight.Normal), Font(R.font.oswald, FontWeight.Bold))
val LoraFontFamily = FontFamily(Font(R.font.lora, FontWeight.Normal), Font(R.font.lora, FontWeight.Bold))
val ComfortaaFontFamily = FontFamily(Font(R.font.comfortaa, FontWeight.Normal), Font(R.font.comfortaa, FontWeight.Bold))
val RubikFontFamily = FontFamily(Font(R.font.rubik, FontWeight.Normal), Font(R.font.rubik, FontWeight.Bold))

data class EditorFontOption(
    val id: String,
    val displayName: String,
    val group: String, // "ar", "en", "uk"
    val composeFamily: FontFamily,
    @FontRes val fontRes: Int
)

val EditorFonts = listOf(
    // Arabic
    EditorFontOption("cairo", "Cairo • كايرو", "ar", CairoFontFamily, R.font.cairo),
    EditorFontOption("tajawal", "Tajawal • تجوال", "ar", TajawalFontFamily, R.font.tajawal),
    EditorFontOption("amiri", "Amiri • أميري", "ar", AmiriFontFamily, R.font.amiri),
    EditorFontOption("rubik_ar", "Rubik • روبيك", "ar", RubikFontFamily, R.font.rubik),
    // English
    EditorFontOption("montserrat", "Montserrat", "en", MontserratFontFamily, R.font.montserrat),
    EditorFontOption("poppins", "Poppins", "en", PoppinsFontFamily, R.font.poppins),
    EditorFontOption("playfair", "Playfair Display", "en", PlayfairFontFamily, R.font.playfair_display),
    EditorFontOption("pacifico", "Pacifico", "en", PacificoFontFamily, R.font.pacifico),
    EditorFontOption("oswald", "Oswald", "en", OswaldFontFamily, R.font.oswald),
    // Ukrainian / Cyrillic
    EditorFontOption("montserrat_uk", "Монтсеррат", "uk", MontserratFontFamily, R.font.montserrat),
    EditorFontOption("rubik_uk", "Рубік", "uk", RubikFontFamily, R.font.rubik),
    EditorFontOption("lora_uk", "Лора", "uk", LoraFontFamily, R.font.lora),
    EditorFontOption("comfortaa_uk", "Комфортаа", "uk", ComfortaaFontFamily, R.font.comfortaa),
    EditorFontOption("oswald_uk", "Освальд", "uk", OswaldFontFamily, R.font.oswald),
    EditorFontOption("playfair_uk", "Плейфер", "uk", PlayfairFontFamily, R.font.playfair_display)
)

fun findEditorFont(id: String): EditorFontOption =
    EditorFonts.firstOrNull { it.id == id } ?: EditorFonts.first()

fun resolveAndroidTypeface(context: Context, fontId: String): Typeface {
    val option = findEditorFont(fontId)
    return runCatching {
        ResourcesCompat.getFont(context, option.fontRes) ?: Typeface.DEFAULT_BOLD
    }.getOrDefault(Typeface.DEFAULT_BOLD)
}

val Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
