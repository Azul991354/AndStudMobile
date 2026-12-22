package com.azul991354.androidstudiomobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azul991354.androidstudiomobile.tools.PreviewNode
import com.azul991354.androidstudiomobile.tools.PreviewResult
import com.azul991354.androidstudiomobile.ui.theme.LocalIdePalette

@Composable
fun LayoutPreviewPane(
    result: PreviewResult,
    modifier: Modifier = Modifier,
) {
    val palette = LocalIdePalette.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.islandBg)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.toolbarBg)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Design · ${result.sourceKind}",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Nativo (sin layoutlib x86)",
                color = palette.accentGreen,
                fontSize = 10.sp,
            )
        }
        HorizontalDivider(color = palette.border, thickness = 1.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.windowBg)
                .padding(14.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (result.error != null || result.root == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.islandBg)
                        .border(1.dp, palette.errorColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = result.error ?: "No hay vista previa disponible para este archivo.",
                        color = palette.errorColor,
                        fontSize = 12.sp,
                    )
                }
            } else {
                // Phone frame mockup
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0E0F11))
                        .border(2.dp, palette.border, RoundedCornerShape(22.dp))
                        .padding(8.dp),
                ) {
                    // Status bar bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            .background(Color(0xFF141517)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(palette.border),
                        )
                    }
                    // Rendered screen
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                            .background(parseHexColor(result.root.backgroundHex) ?: Color(0xFF191A1C))
                            .verticalScroll(rememberScrollState()),
                    ) {
                        RenderPreviewNode(result.root)
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderPreviewNode(node: PreviewNode) {
    val bg = parseHexColor(node.backgroundHex)
    val fg = parseHexColor(node.textColorHex) ?: Color(0xFFDDDFE4)
    val pad = node.paddingDp.coerceIn(0, 32).dp

    when (node.tag) {
        "LinearLayout", "ScrollView", "FrameLayout", "ConstraintLayout", "RelativeLayout" -> {
            val baseMod = Modifier
                .fillMaxWidth()
                .then(if (bg != null) Modifier.background(bg) else Modifier)
                .padding(pad)

            if (node.orientation == "horizontal" && node.children.isNotEmpty()) {
                Row(
                    modifier = baseMod,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    node.children.forEach { child ->
                        Box(modifier = Modifier.weight(1f)) {
                            RenderPreviewNode(child)
                        }
                    }
                }
            } else {
                Column(
                    modifier = baseMod,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    node.children.forEach { child -> RenderPreviewNode(child) }
                }
            }
        }
        "CardView", "MaterialCardView" -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = bg ?: Color(0xFF26282C)),
                shape = RoundedCornerShape(10.dp),
            ) {
                Column(
                    modifier = Modifier.padding(if (node.paddingDp > 0) pad else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    node.children.forEach { RenderPreviewNode(it) }
                }
            }
        }
        "TextView" -> {
            Text(
                text = node.text.ifBlank { "TextView" },
                color = fg,
                fontSize = node.textSizeSp.coerceIn(10f, 30f).sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (bg != null) Modifier.background(bg) else Modifier)
                    .padding(pad),
            )
        }
        "Button" -> {
            Button(
                onClick = { },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = node.text.ifBlank { "Button" }, fontSize = 13.sp)
            }
        }
        "EditText" -> {
            var tmp by remember(node.hint) { mutableStateOf("") }
            OutlinedTextField(
                value = tmp,
                onValueChange = { tmp = it },
                placeholder = { Text(node.hint.ifBlank { "Entrada de texto" }, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        "Switch" -> {
            var checked by remember { mutableStateOf(true) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = node.text.ifBlank { "Switch" }, color = fg, fontSize = 13.sp)
                Switch(checked = checked, onCheckedChange = { checked = it })
            }
        }
        "ImageView" -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF33353B)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "ImageView", color = Color(0xFF9FA2A8), fontSize = 11.sp)
            }
        }
        else -> {
            if (node.children.isNotEmpty()) {
                Column(modifier = Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    node.children.forEach { RenderPreviewNode(it) }
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "<${node.tag}> ${node.text}", color = fg, fontSize = 12.sp)
            }
        }
    }
}

private fun parseHexColor(hex: String?): Color? {
    if (hex.isNullOrBlank() || !hex.startsWith("#")) return null
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrNull()
}
