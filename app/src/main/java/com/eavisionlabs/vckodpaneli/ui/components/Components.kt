package com.eavisionlabs.vckodpaneli.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eavisionlabs.vckodpaneli.data.Category
import com.eavisionlabs.vckodpaneli.data.TestStatus
import com.eavisionlabs.vckodpaneli.ui.theme.VC

/** Filtre seçimi: null = Tümü, FAVORITES = favoriler. */
const val FILTER_FAVORITES = "__favoriler__"

@Composable
fun CategoryChips(
    categories: List<Category>,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    showFavorites: Boolean = false,
    compact: Boolean = false,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NeonChip("Tümü", selected == null, compact) { onSelect(null) }
        if (showFavorites) NeonChip("★ Favoriler", selected == FILTER_FAVORITES, compact) { onSelect(FILTER_FAVORITES) }
        categories.forEach { c -> NeonChip(c.name, selected == c.id, compact) { onSelect(c.id) } }
    }
}

@Composable
fun NeonChip(label: String, selected: Boolean, compact: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = if (compact) 40.dp else 44.dp)
            .clip(shape)
            .background(if (selected) VC.Cyan else VC.Surface2)
            .border(1.dp, if (selected) VC.Cyan else VC.Stroke, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 14.dp else 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) VC.NavyDeep else VC.Text,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (compact) 13.sp else 14.sp,
        )
    }
}

@Composable
fun StatusBadge(status: TestStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        TestStatus.TEST_BEKLIYOR -> VC.Amber
        TestStatus.DOGRULANDI -> VC.Green
        TestStatus.CALISMIYOR -> VC.Red
    }
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(status.label, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun NoteBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(VC.Pink.copy(alpha = 0.14f))
            .border(1.dp, VC.Pink.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text("Sürüm notu", color = VC.Pink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Büyük dokunma alanlı neon düğme. */
@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
) {
    val shape = RoundedCornerShape(14.dp)
    val bg: Brush = when {
        !enabled -> Brush.horizontalGradient(listOf(VC.Surface2, VC.Surface2))
        primary -> Brush.horizontalGradient(listOf(VC.Cyan, Color(0xFF5BC8FF), VC.Pink))
        else -> Brush.horizontalGradient(listOf(VC.Surface2, VC.Surface2))
    }
    val fg = when {
        !enabled -> VC.Muted
        primary -> VC.NavyDeep
        else -> VC.Text
    }
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (primary && enabled) Color.Transparent else VC.Stroke, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(PaddingValues(horizontal = 18.dp)),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = fg, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun IconTap(icon: ImageVector, description: String, tint: Color = VC.Text, size: Dp = 48.dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
fun SectionDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, VC.Stroke, Color.Transparent)))
    )
}
