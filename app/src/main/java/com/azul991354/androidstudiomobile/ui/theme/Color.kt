package com.azul991354.androidstudiomobile.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Paleta oficial "Islands Dark / Islands Light" y tokens Darcula
 * extraídos de Android Studio 2026.2.2 (ManyIslandsDark.theme.json,
 * ManyIslandsLight.theme.json y LogcatColorSchemeDarcula.xml).
 */
object IslandsColors {
    // Gray scale (ManyIslandsDark.theme.json)
    val Gray10 = Color(0xFF191A1C)
    val Gray20 = Color(0xFF212326)
    val Gray30 = Color(0xFF26282C)
    val Gray40 = Color(0xFF33353B)
    val Gray50 = Color(0xFF40434A)
    val Gray60 = Color(0xFF4C4F56)
    val Gray70 = Color(0xFF5F6269)
    val Gray80 = Color(0xFF73767C)
    val Gray90 = Color(0xFF8B8E94)
    val Gray100 = Color(0xFF9FA2A8)
    val Gray110 = Color(0xFFB5B7BD)
    val Gray120 = Color(0xFFC3C5CB)
    val Gray130 = Color(0xFFD1D3D9)
    val Gray140 = Color(0xFFDDDFE4)
    val Gray150 = Color(0xFFE9EAEE)
    val Gray160 = Color(0xFFF7F8F9)

    // Blue accent (ManyIslandsDark.theme.json)
    val Blue40 = Color(0xFF233558)
    val Blue50 = Color(0xFF2A4371)
    val Blue70 = Color(0xFF2F5EB9)
    val Blue80 = Color(0xFF3871E1)
    val Blue90 = Color(0xFF538AF9)
    val Blue100 = Color(0xFF71A1FE)
    val Blue120 = Color(0xFFA7C5FF)

    // Green accent (Android / Run)
    val Green40 = Color(0xFF203B2A)
    val Green60 = Color(0xFF29583C)
    val Green80 = Color(0xFF338555)
    val Green90 = Color(0xFF4E9D6C)
    val Green100 = Color(0xFF6DB083)

    // Red / Error
    val Red40 = Color(0xFF4C2529)
    val Red70 = Color(0xFFA4414A)
    val Red90 = Color(0xFFE4656E)
    val Red100 = Color(0xFFF57E84)

    // Amber / Warning
    val Amber = Color(0xFFBBB529)
    val AmberSoft = Color(0xFFE5B567)

    // Syntax Highlighting — Darcula / New UI
    val SyntaxKeywordDark = Color(0xFFCF8E6D)
    val SyntaxStringDark = Color(0xFF6AAB73)
    val SyntaxCommentDark = Color(0xFF7A7E85)
    val SyntaxNumberDark = Color(0xFF2AACB8)
    val SyntaxAnnotationDark = Color(0xFFB3AE60)
    val SyntaxTypeDark = Color(0xFFBCBEC4)
    val SyntaxFunctionDark = Color(0xFF56A8F5)
    val SyntaxTagDark = Color(0xFFD5B778)
    val SyntaxAttrDark = Color(0xFFBABABA)
    val SyntaxPlainDark = Color(0xFFBCBEC4)

    val SyntaxKeywordLight = Color(0xFF0033B3)
    val SyntaxStringLight = Color(0xFF067D17)
    val SyntaxCommentLight = Color(0xFF8C8C8C)
    val SyntaxNumberLight = Color(0xFF1750EB)
    val SyntaxAnnotationLight = Color(0xFF9E880D)
    val SyntaxTypeLight = Color(0xFF080808)
    val SyntaxFunctionLight = Color(0xFF00627A)
    val SyntaxTagLight = Color(0xFF0033B3)
    val SyntaxAttrLight = Color(0xFF174AD4)
    val SyntaxPlainLight = Color(0xFF080808)

    // LogcatColorSchemeDarcula.xml (exact values from original/plugins/android/lib/android.jar)
    val LogcatVerboseBg = Color(0xFFD6D6D6)
    val LogcatVerboseFg = Color(0xFF000000)
    val LogcatVerboseMsg = Color(0xFFBBBBBB)

    val LogcatDebugBg = Color(0xFF305D78)
    val LogcatDebugFg = Color(0xFFBBBBBB)
    val LogcatDebugMsg = Color(0xFF299999)

    val LogcatInfoBg = Color(0xFF6A8759)
    val LogcatInfoFg = Color(0xFFE9F5E6)
    val LogcatInfoMsg = Color(0xFFABC023)

    val LogcatWarnBg = Color(0xFFBBB529)
    val LogcatWarnFg = Color(0xFF000000)
    val LogcatWarnMsg = Color(0xFFBBB529)

    val LogcatErrorBg = Color(0xFFCF5B56)
    val LogcatErrorFg = Color(0xFF000000)
    val LogcatErrorMsg = Color(0xFFFF6B68)

    val LogcatAssertBg = Color(0xFF8B3C3C)
    val LogcatAssertFg = Color(0xFFFFFFFF)
    val LogcatAssertMsg = Color(0xFFFF6B68)
}
