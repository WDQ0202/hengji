package com.hengji.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 品牌色：墨绿主色（生长/足迹），暖橙点缀（连续天数与成就）。 */
val Ink = Color(0xFF16211D)
val Moss = Color(0xFF177E63)
val MossDeep = Color(0xFF0E5A45)
val MossLight = Color(0xFFD7EBE2)
val Clay = Color(0xFFE07A3F)
val ClayLight = Color(0xFFFBE6D8)
val Paper = Color(0xFFF5F8F6)
val PaperDark = Color(0xFF0F1513)
val Mist = Color(0xFFE4EBE7)

/** 分类色板，用于习惯卡片与图表的区分。 */
val CategoryColors = listOf(
    Color(0xFF177E63), // 学习
    Color(0xFFE07A3F), // 运动
    Color(0xFF3E6B8A), // 作息
    Color(0xFF8A5A9B)  // 生活
)

private val LightColors = lightColorScheme(
    primary = Moss,
    onPrimary = Color.White,
    primaryContainer = MossLight,
    onPrimaryContainer = MossDeep,
    secondary = Clay,
    onSecondary = Color.White,
    secondaryContainer = ClayLight,
    onSecondaryContainer = Color(0xFF7A3A12),
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFECF2EE),
    onSurfaceVariant = Color(0xFF52605A),
    outline = Color(0xFFB9C6C0),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF74C9AC),
    onPrimary = Color(0xFF04281E),
    primaryContainer = Color(0xFF1C4C3D),
    onPrimaryContainer = Color(0xFFC7ECD9),
    secondary = Color(0xFFF0A574),
    onSecondary = Color(0xFF3C1D07),
    secondaryContainer = Color(0xFF553014),
    onSecondaryContainer = Color(0xFFFFDBBF),
    background = PaperDark,
    onBackground = Color(0xFFE3EAE6),
    surface = Color(0xFF161D1A),
    onSurface = Color(0xFFE3EAE6),
    surfaceVariant = Color(0xFF22302B),
    onSurfaceVariant = Color(0xFFB2C0BA),
    outline = Color(0xFF5C6B65),
    error = Color(0xFFF2B8B5)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
)

@Composable
fun HengjiTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
