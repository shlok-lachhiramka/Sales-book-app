package com.shlok.salesbook.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ledger = Color(0xFF1B5E20)
val LedgerLight = Color(0xFFE8F5E9)
val Amber = Color(0xFFFFB300)
val Paper = Color(0xFFF7F5EF)
val CashColor = Color(0xFF2E7D32)
val OnlineColor = Color(0xFF1565C0)
val CashBg = Color(0xFFE8F5E9)
val OnlineBg = Color(0xFFE3F2FD)

private val colors = lightColorScheme(
    primary = Ledger,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF0A3D0F),
    secondary = Amber,
    onSecondary = Color(0xFF3E2A00),
    secondaryContainer = Color(0xFFFFECB3),
    onSecondaryContainer = Color(0xFF3E2A00),
    tertiary = OnlineColor,
    background = Paper,
    onBackground = Color(0xFF1C1B17),
    surface = Color.White,
    onSurface = Color(0xFF1C1B17),
    surfaceVariant = Color(0xFFEFEBE0),
    onSurfaceVariant = Color(0xFF4A4639),
    surfaceContainer = Color(0xFFF1EEE4),
    surfaceContainerLow = Color(0xFFFBFAF6),
    surfaceContainerHigh = Color(0xFFEDE9DD),
    outline = Color(0xFF8A8576),
    outlineVariant = Color(0xFFD9D4C5),
    error = Color(0xFFC62828),
)

// Slightly larger than default so it is easy to read in the shop.
private val base = Typography()
private val type = Typography(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    bodyLarge = base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
    labelLarge = base.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
)

val Money = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp)

@Composable
fun SalesBookTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}
