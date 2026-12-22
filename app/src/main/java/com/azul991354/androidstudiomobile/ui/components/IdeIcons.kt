package com.azul991354.androidstudiomobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.ui.theme.IslandsColors

@Composable
fun FileTypeBadge(
    fileName: String,
    isDirectory: Boolean,
    modifier: Modifier = Modifier,
) {
    val (label, bg, fg) = if (isDirectory) {
        Triple("DIR", IslandsColors.Gray50, IslandsColors.Gray130)
    } else {
        when (fileName.substringAfterLast('.', "").lowercase()) {
            "kt" -> Triple("KT", Color(0xFF4A3163), Color(0xFFC792EA))
            "kts" -> Triple("KTS", Color(0xFF28425E), Color(0xFF71A1FE))
            "java" -> Triple("J", Color(0xFF5A3924), Color(0xFFE5B567))
            "xml" -> Triple("XML", Color(0xFF274B34), Color(0xFF6DB083))
            "json" -> Triple("{}", Color(0xFF4F4624), Color(0xFFE5C07B))
            "md" -> Triple("MD", Color(0xFF2A4371), Color(0xFF92B7FF))
            "properties", "toml" -> Triple("CFG", Color(0xFF3E4148), Color(0xFFC3C5CB))
            else -> Triple("TXT", Color(0xFF33353B), Color(0xFF9FA2A8))
        }
    }

    Box(
        modifier = modifier
            .size(width = 24.dp, height = 16.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            lineHeight = 10.sp,
        )
    }
}
