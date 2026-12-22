package com.azul991354.androidstudiomobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class IdePalette(
    val isDark: Boolean,
    val windowBg: Color,
    val islandBg: Color,
    val editorBg: Color,
    val gutterBg: Color,
    val toolbarBg: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val selectionBg: Color,
    val accentBlue: Color,
    val accentGreen: Color,
    val errorColor: Color,
    val warnColor: Color,
    val tabActiveBg: Color,
    val tabIndicator: Color,
    val syntaxKeyword: Color,
    val syntaxString: Color,
    val syntaxComment: Color,
    val syntaxNumber: Color,
    val syntaxAnnotation: Color,
    val syntaxType: Color,
    val syntaxFunction: Color,
    val syntaxTag: Color,
    val syntaxAttr: Color,
    val syntaxPlain: Color,
)

val IslandsDarkPalette = IdePalette(
    isDark = true,
    windowBg = IslandsColors.Gray10,
    islandBg = IslandsColors.Gray20,
    editorBg = Color(0xFF1E1F22),
    gutterBg = Color(0xFF1E1F22),
    toolbarBg = IslandsColors.Gray30,
    border = IslandsColors.Gray40,
    textPrimary = IslandsColors.Gray140,
    textSecondary = IslandsColors.Gray110,
    textMuted = IslandsColors.Gray80,
    selectionBg = IslandsColors.Blue40,
    accentBlue = IslandsColors.Blue90,
    accentGreen = IslandsColors.Green90,
    errorColor = IslandsColors.Red90,
    warnColor = IslandsColors.AmberSoft,
    tabActiveBg = IslandsColors.Gray30,
    tabIndicator = IslandsColors.Blue90,
    syntaxKeyword = IslandsColors.SyntaxKeywordDark,
    syntaxString = IslandsColors.SyntaxStringDark,
    syntaxComment = IslandsColors.SyntaxCommentDark,
    syntaxNumber = IslandsColors.SyntaxNumberDark,
    syntaxAnnotation = IslandsColors.SyntaxAnnotationDark,
    syntaxType = IslandsColors.SyntaxTypeDark,
    syntaxFunction = IslandsColors.SyntaxFunctionDark,
    syntaxTag = IslandsColors.SyntaxTagDark,
    syntaxAttr = IslandsColors.SyntaxAttrDark,
    syntaxPlain = IslandsColors.SyntaxPlainDark,
)

val IslandsLightPalette = IdePalette(
    isDark = false,
    windowBg = IslandsColors.Gray150,
    islandBg = IslandsColors.Gray160,
    editorBg = Color(0xFFFFFFFF),
    gutterBg = Color(0xFFF7F8FA),
    toolbarBg = Color(0xFFEBECF0),
    border = IslandsColors.Gray130,
    textPrimary = IslandsColors.Gray20,
    textSecondary = IslandsColors.Gray50,
    textMuted = IslandsColors.Gray80,
    selectionBg = Color(0xFFD0DFFE),
    accentBlue = IslandsColors.Blue80,
    accentGreen = IslandsColors.Green80,
    errorColor = IslandsColors.Red70,
    warnColor = Color(0xFF9A6700),
    tabActiveBg = Color(0xFFFFFFFF),
    tabIndicator = IslandsColors.Blue80,
    syntaxKeyword = IslandsColors.SyntaxKeywordLight,
    syntaxString = IslandsColors.SyntaxStringLight,
    syntaxComment = IslandsColors.SyntaxCommentLight,
    syntaxNumber = IslandsColors.SyntaxNumberLight,
    syntaxAnnotation = IslandsColors.SyntaxAnnotationLight,
    syntaxType = IslandsColors.SyntaxTypeLight,
    syntaxFunction = IslandsColors.SyntaxFunctionLight,
    syntaxTag = IslandsColors.SyntaxTagLight,
    syntaxAttr = IslandsColors.SyntaxAttrLight,
    syntaxPlain = IslandsColors.SyntaxPlainLight,
)

val LocalIdePalette = staticCompositionLocalOf { IslandsDarkPalette }

private val DarkMaterialScheme = darkColorScheme(
    primary = IslandsColors.Blue90,
    onPrimary = Color.White,
    secondary = IslandsColors.Green90,
    onSecondary = Color.White,
    background = IslandsColors.Gray10,
    onBackground = IslandsColors.Gray140,
    surface = IslandsColors.Gray20,
    onSurface = IslandsColors.Gray140,
    surfaceVariant = IslandsColors.Gray30,
    onSurfaceVariant = IslandsColors.Gray110,
    outline = IslandsColors.Gray40,
    error = IslandsColors.Red90,
)

private val LightMaterialScheme = lightColorScheme(
    primary = IslandsColors.Blue80,
    onPrimary = Color.White,
    secondary = IslandsColors.Green80,
    onSecondary = Color.White,
    background = IslandsColors.Gray150,
    onBackground = IslandsColors.Gray20,
    surface = IslandsColors.Gray160,
    onSurface = IslandsColors.Gray20,
    surfaceVariant = Color(0xFFEBECF0),
    onSurfaceVariant = IslandsColors.Gray50,
    outline = IslandsColors.Gray130,
    error = IslandsColors.Red70,
)

@Composable
fun AndStudMobileTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) IslandsDarkPalette else IslandsLightPalette
    val colorScheme = if (darkTheme) DarkMaterialScheme else LightMaterialScheme
    CompositionLocalProvider(LocalIdePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IdeTypography,
            content = content,
        )
    }
}
