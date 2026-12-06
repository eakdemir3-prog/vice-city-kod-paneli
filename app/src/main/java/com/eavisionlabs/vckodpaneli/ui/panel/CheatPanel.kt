package com.eavisionlabs.vckodpaneli.ui.panel

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eavisionlabs.vckodpaneli.data.Catalog
import com.eavisionlabs.vckodpaneli.data.Cheat
import com.eavisionlabs.vckodpaneli.data.UserPrefs
import com.eavisionlabs.vckodpaneli.data.effectiveStatus
import com.eavisionlabs.vckodpaneli.ui.components.GameCheckCard
import com.eavisionlabs.vckodpaneli.ime.PanelState
import com.eavisionlabs.vckodpaneli.ui.components.CategoryChips
import com.eavisionlabs.vckodpaneli.ui.components.FILTER_FAVORITES
import com.eavisionlabs.vckodpaneli.ui.components.IconTap
import com.eavisionlabs.vckodpaneli.ui.components.NeonButton
import com.eavisionlabs.vckodpaneli.ui.components.NoteBadge
import com.eavisionlabs.vckodpaneli.ui.components.StatusBadge
import com.eavisionlabs.vckodpaneli.ui.theme.Mono
import com.eavisionlabs.vckodpaneli.ui.theme.VC
import com.eavisionlabs.vckodpaneli.ui.theme.VCIcons
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import com.eavisionlabs.vckodpaneli.ui.components.NeonChip

private const val GAME_PACKAGE = "com.rockstargames.gtavc"

@Composable
fun CheatPanel(
    state: PanelState,
    catalog: Catalog,
    prefs: UserPrefs,
    onRun: () -> Unit,
    onCancel: () -> Unit,
    onSwitchKeyboard: () -> Unit,
    onManualKey: (Char, Boolean) -> Unit,
) {
    val cfg = LocalConfiguration.current
    val landscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE
    val panelHeight = (cfg.screenHeightDp * if (landscape) 0.86f else 0.58f).dp
    val favorites by prefs.favorites.collectAsState()
    val verified by prefs.verifiedCodes.collectAsState()

    val list = remember(state.query, state.category, favorites) {
        if (state.category == FILTER_FAVORITES) {
            catalog.filter(state.query, null).filter { it.id in favorites }
        } else {
            catalog.filter(state.query, state.category)
        }
    }
    val selected = state.selectedId?.let { catalog.cheat(it) }

    Column(
        Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .background(Brush.verticalGradient(listOf(VC.Surface, VC.Navy)))
            .border(1.dp, VC.Stroke, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // Başlık
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(VCIcons.Bolt, null, tint = VC.Pink, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (state.manual) "Harf Klavyesi" else "Hangi hileyi çalıştırmak istiyorsun?",
                color = VC.Text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TargetLabel(state)
            NeonChip(if (state.manual) "☰ Listeden Seç" else "⌨ Harf Klavyesi", state.manual, compact = true) {
                state.manual = !state.manual
                state.miniKeyboard = false
            }
            IconTap(VCIcons.Swap, "Klavyeyi değiştir", tint = VC.Muted, size = 44.dp, onClick = onSwitchKeyboard)
            IconTap(VCIcons.Close, "Kapat", tint = VC.Muted, size = 44.dp, onClick = onCancel)
        }

        if (!state.connected || state.error != null) {
            Banner(
                text = state.error ?: "Giriş bağlantısı yok. Kod gönderilemez. Oyuna dönüp ekrana bir kez dokun, sonra paneli yeniden aç.",
            )
        }
        GameCheckCard(prefs, compact = true, modifier = Modifier.padding(top = 6.dp))

        if (state.manual) {
            ManualTyping(
                typed = state.typed,
                targetCode = selected?.code,
                landscape = landscape,
                onClear = { state.typed = "" },
                onKey = onManualKey,
                modifier = Modifier.weight(1f),
            )
        } else {
            // Arama + kategori filtreleri
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchBox(
                    query = state.query,
                    active = state.miniKeyboard,
                    onClick = { state.miniKeyboard = !state.miniKeyboard },
                    modifier = Modifier.width(if (landscape) 230.dp else 150.dp),
                )
                Spacer(Modifier.width(8.dp))
                CategoryChips(
                    categories = catalog.categories,
                    selected = state.category,
                    onSelect = { state.category = it },
                    showFavorites = true,
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Liste (+ yatayda sağda arama klavyesi)
            Row(Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp)) {
                val listState = rememberLazyListState()
                LaunchedEffect(state.query, state.category) { listState.scrollToItem(0) }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (list.isEmpty()) {
                        Text(
                            if (state.category == FILTER_FAVORITES && state.query.isBlank())
                                "Henüz favori yok. Ana uygulamada ★ ile ekleyebilirsin."
                            else "Sonuç yok.",
                            color = VC.Muted,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(list, key = { it.id }) { cheat ->
                                PanelRow(
                                    cheat = cheat,
                                    selected = cheat.id == state.selectedId,
                                    verified = verified,
                                    onClick = {
                                        state.selectedId = if (state.selectedId == cheat.id) null else cheat.id
                                    },
                                )
                            }
                        }
                    }
                }
                if (state.miniKeyboard) {
                    Spacer(Modifier.width(8.dp))
                    MiniKeyboard(
                        onKey = { state.query += it },
                        onBackspace = { state.query = state.query.dropLast(1) },
                        onClear = { state.query = "" },
                        onDone = { state.miniKeyboard = false },
                        modifier = Modifier.width(if (landscape) 330.dp else 200.dp).fillMaxHeight(),
                    )
                }
            }

            // Alt çubuk
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    if (selected != null) {
                        Text(selected.name, color = VC.Text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(selected.code, color = VC.Cyan, fontFamily = Mono, fontSize = 13.sp, maxLines = 1)
                    } else {
                        Text("Bir hile seç", color = VC.Muted, fontSize = 14.sp)
                    }
                }
                NeonButton(
                    text = "İptal",
                    onClick = onCancel,
                    primary = false,
                    enabled = !state.sending,
                    modifier = Modifier.width(120.dp),
                )
                Spacer(Modifier.width(10.dp))
                NeonButton(
                    text = if (state.sending) "Gönderiliyor…" else "Hileyi Çalıştır",
                    onClick = onRun,
                    icon = VCIcons.Bolt,
                    enabled = selected != null && state.connected && !state.sending,
                    modifier = Modifier.width(if (landscape) 230.dp else 190.dp),
                )
            }
        }
    }
}

@Composable
private fun TargetLabel(state: PanelState) {
    val pkg = state.targetPackage
    val (text, color) = when {
        !state.connected -> "Bağlantı yok" to VC.Red
        pkg == GAME_PACKAGE -> "Hedef: Vice City" to VC.Green
        pkg.isNullOrBlank() -> "Hedef: bilinmiyor" to VC.Amber
        else -> "Hedef: $pkg" to VC.Amber
    }
    Text(
        text, color = color, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 6.dp).widthIn(max = 200.dp),
    )
}

@Composable
private fun Banner(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(VC.Red.copy(alpha = 0.14f))
            .border(1.dp, VC.Red.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(VCIcons.Info, null, tint = VC.Red, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = VC.Text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SearchBox(query: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .height(42.dp)
            .clip(shape)
            .background(VC.NavyDeep)
            .border(1.dp, if (active) VC.Cyan else VC.Stroke, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(VCIcons.Search, null, tint = if (active) VC.Cyan else VC.Muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            if (query.isEmpty()) "Hile ara" else query + if (active) "▏" else "",
            color = if (query.isEmpty()) VC.Muted else VC.Text,
            fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PanelRow(cheat: Cheat, selected: Boolean, verified: Set<String>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(shape)
            .background(if (selected) VC.CyanDim.copy(alpha = 0.55f) else VC.Surface2.copy(alpha = 0.7f))
            .border(if (selected) 2.dp else 1.dp, if (selected) VC.Cyan else VC.Stroke, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(50))
                .border(2.dp, if (selected) VC.Cyan else VC.Stroke, RoundedCornerShape(50))
                .background(if (selected) VC.Cyan else VC.NavyDeep),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(VCIcons.Check, null, tint = VC.NavyDeep, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(cheat.name, color = VC.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(cheat.description, color = VC.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(cheat.code, color = if (selected) VC.Cyan else VC.Muted, fontFamily = Mono, fontSize = 11.sp, maxLines = 1)
            Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (cheat.versionNote != null) NoteBadge()
                StatusBadge(cheat.effectiveStatus(verified))
            }
        }
    }
}

/** Harf Klavyesi: her tuş basılı tutulduğu sürece oyunda da basılı kalır. */
@Composable
private fun ManualTyping(
    typed: String,
    targetCode: String?,
    landscape: Boolean,
    onClear: () -> Unit,
    onKey: (Char, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Yazılan: " + typed.ifEmpty { "—" },
                    color = VC.Cyan, fontFamily = Mono, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (targetCode != null) "Yazacağın kod: $targetCode" else "Oynarken kodu harf harf bas (ör. THUGSTOOLS).",
                    color = VC.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            NeonChip("Temizle", false, compact = true, onClick = onClear)
        }
        Spacer(Modifier.height(6.dp))
        val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
        Column(
            Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            rows.forEachIndexed { i, row ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = if (landscape) (i * 22).dp else (i * 10).dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    row.forEach { ch ->
                        PressKey(ch.toString(), Modifier.weight(1f)) { down -> onKey(ch, down) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PressKey(label: String, modifier: Modifier, onPress: (Boolean) -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(onPress)
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(9.dp))
            .background(if (pressed) VC.Cyan else VC.Surface2)
            .border(1.dp, if (pressed) VC.Cyan else VC.Stroke, RoundedCornerShape(9.dp))
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressed = true
                    latest(true)
                    tryAwaitRelease()
                    pressed = false
                    latest(false)
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (pressed) VC.NavyDeep else VC.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Panelin kendi içindeki arama klavyesi (klavye servisi kendi metin kutusuna yazamaz). */
@Composable
private fun MiniKeyboard(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(VC.NavyDeep)
            .border(1.dp, VC.Stroke, RoundedCornerShape(12.dp))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        rows.forEachIndexed { i, row ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { ch ->
                    Key(ch.toString(), Modifier.weight(1f)) { onKey(ch.lowercase()) }
                }
                if (i == 2) Key("⌫", Modifier.weight(1.6f), accent = true, onClick = onBackspace)
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Key("Temizle", Modifier.weight(1.4f), accent = true, onClick = onClear)
            Key("Boşluk", Modifier.weight(2f)) { onKey(" ") }
            Key("Tamam", Modifier.weight(1.4f), accent = true, onClick = onDone)
        }
    }
}

@Composable
private fun Key(label: String, modifier: Modifier, accent: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(7.dp))
            .background(if (accent) VC.PinkDim else VC.Surface2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = VC.Text, fontSize = if (label.length > 1) 11.sp else 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
