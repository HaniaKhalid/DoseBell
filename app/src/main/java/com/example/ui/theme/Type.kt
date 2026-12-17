package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val DisplayFontFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val BodyFontFamily = FontFamily(
  Font(R.font.lexend, FontWeight.Normal),
  Font(R.font.lexend, FontWeight.Medium),
  Font(R.font.lexend, FontWeight.SemiBold),
)

fun buildDoseBellTypography(accessibilityMode: Boolean): Typography {
  val scale = if (accessibilityMode) 1.18f else 1.0f
  return Typography(
    displaySmall = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (32f * scale).sp,
      lineHeight = (40f * scale).sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (26f * scale).sp,
      lineHeight = (34f * scale).sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (22f * scale).sp,
      lineHeight = (30f * scale).sp,
    ),
    titleLarge = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (20f * scale).sp,
      lineHeight = (28f * scale).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (17f * scale).sp,
      lineHeight = (24f * scale).sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (16f * scale).sp,
      lineHeight = (24f * scale).sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (15f * scale).sp,
      lineHeight = (22f * scale).sp,
    ),
    bodySmall = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (13.5f * scale).sp,
      lineHeight = (20f * scale).sp,
    ),
    labelLarge = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (15f * scale).sp,
      lineHeight = (20f * scale).sp,
    ),
    labelMedium = TextStyle(
      fontFamily = BodyFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (13f * scale).sp,
      lineHeight = (18f * scale).sp,
    ),
  )
}
