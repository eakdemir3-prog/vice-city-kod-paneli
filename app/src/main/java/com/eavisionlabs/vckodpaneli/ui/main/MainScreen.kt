package com.eavisionlabs.vckodpaneli.ui.main

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eavisionlabs.vckodpaneli.data.Catalog
import com.eavisionlabs.vckodpaneli.data.Cheat
import com.eavisionlabs.vckodpaneli.data.UserPrefs
import com.eavisionlabs.vckodpaneli.data.effectiveStatus
import com.eavisionlabs.vckodpaneli.ui.components.GameCheckCard
import com.eavisionlabs.vckodpaneli.ui.components.CategoryChips
import com.eavisionlabs.vckodpaneli.ui.components.IconTap
import com.eavisionlabs.vckodpaneli.ui.components.NeonButton
import com.eavisionlabs.vckodpaneli.ui.components.NeonChip
import com.eavisionlabs.vckodpaneli.ui.components.NoteBadge
import com.eavisionlabs.vckodpaneli.ui.components.StatusBadge
import com.eavisionlabs.vckodpaneli.ui.theme.Mono
import com.eavisionlabs.vckodpaneli.ui.theme.VC
import com.eavisionlabs.vckodpaneli.ui.theme.VCIcons

private enum class Tab(val label: String) { KATALOG("Katalog"), FAVORILER("★ Favoriler"), SON("Son Kullanılanlar") }

@Composable
fun MainScreen(
    catalog: Catalog,
    prefs: UserPrefs,
    status: SetupStatus,
    onOpenSetup: () -> Unit,
    onOpenKeyTest: () -> Unit,
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var tab by rememberSaveable { mutableStateOf(Tab.KATALOG) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showManual by rememberSaveable { mutableStateOf(false) }
    var showInfo by rememberSaveable { mutableStateOf(false) }
    val favorites by prefs.favorites.collectAsState()
    val recents by prefs.recents.collectAsState()
    val verified by prefs.verifiedCodes.collectAsState()

    val list: List<Cheat> = remember(tab, query, category, favorites, recents) {
        val filtered = catalog.filter(query, category)
        when (tab) {
            Tab.KATALOG -> filtered
            Tab.FAVORILER -> filtered.filter { it.id in favorites }
            Tab.SON -> {
                val ids = filtered.map { it.id }.toSet()
                recents.filter { it in ids }.mapNotNull { catalog.cheat(it) }
            }
        }
    }

    val copy: (Cheat) -> Unit = { c ->
        clipboard.setText(AnnotatedString(c.code))
        Toast.makeText(ctx, "Kopyalandı: ${c.code}", Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxSize()) {
        // Üst çubuk
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(VC.Surface, VC.Navy)))
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VC.Surface2)
                    .border(2.dp, VC.Cyan, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(VCIcons.Bolt, null, tint = VC.Pink, modifier = Modifier.size(26.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Vice City Kod Paneli", color = VC.Text, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                Text("${catalog.cheats.size} hile · çevrimdışı katalog", color = VC.Cyan, fontSize = 12.sp)
            }
            IconTap(VCIcons.Keyboard, "Giriş Testi", tint = VC.Pink, onClick = onOpenKeyTest)
            IconTap(VCIcons.Info, "Katalog bilgisi", tint = VC.Muted) { showInfo = true }
            IconTap(VCIcons.Wrench, "Kurulum", tint = if (status.coreReady) VC.Muted else VC.Amber, onClick = onOpenSetup)
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            item(key = "gamecheck") { GameCheckCard(prefs, compact = false) }
            if (!status.coreReady) {
                item(key = "setup_warn") {
                    WarningCard(
                        "Özel klavye henüz seçili değil; oyunda panel açılmaz.",
                        "Kurulumu Tamamla", onOpenSetup,
                    )
                }
            }
            item(key = "manual") {
                WarningCard(
                    "Oyun klavyeyi açmıyor mu? Kodu kopyala ve Bluetooth/USB klavyeyle elle gir.",
                    "Elle Giriş Adımları", { showManual = true }, accent = false,
                )
            }
            item(key = "tabs") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Tab.entries.forEach { t -> NeonChip(t.label, tab == t) { tab = t } }
                }
            }
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Hile adı, kod ya da açıklama ara", color = VC.Muted) },
                    leadingIcon = { Icon(VCIcons.Search, null, tint = VC.Cyan) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconTap(VCIcons.Close, "Temizle", tint = VC.Muted) { query = "" }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VC.Cyan,
                        unfocusedBorderColor = VC.Stroke,
                        focusedContainerColor = VC.Surface,
                        unfocusedContainerColor = VC.Surface,
                        cursorColor = VC.Pink,
                        focusedTextColor = VC.Text,
                        unfocusedTextColor = VC.Text,
                    ),
                )
            }
            item(key = "cats") {
                CategoryChips(catalog.categories, category, { category = it })
            }
            item(key = "count") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${list.size} sonuç", color = VC.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    if (tab == Tab.SON && recents.isNotEmpty()) {
                        TextButton(onClick = { prefs.clearRecents() }) { Text("Geçmişi temizle", color = VC.Pink) }
                    }
                }
            }
            if (list.isEmpty()) {
                item(key = "empty") {
                    Text(
                        when (tab) {
                            Tab.FAVORILER -> "Favori yok. Bir hiledeki ☆ işaretine dokunarak ekle."
                            Tab.SON -> "Henüz panelden kod gönderilmedi."
                            Tab.KATALOG -> "Aramana uyan hile yok."
                        },
                        color = VC.Muted,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                }
            }
            items(list, key = { "c_" + it.id }) { cheat ->
                CheatCard(
                    cheat = cheat,
                    catalog = catalog,
                    favorite = cheat.id in favorites,
                    verified = verified,
                    expanded = expandedId == cheat.id,
                    onToggleExpand = { expandedId = if (expandedId == cheat.id) null else cheat.id },
                    onToggleFavorite = { prefs.toggleFavorite(cheat.id) },
                    onCopy = { copy(cheat) },
                )
            }
        }
    }

    if (showManual) ManualEntryDialog { showManual = false }
    if (showInfo) CatalogInfoDialog(catalog) { showInfo = false }
}

@Composable
private fun WarningCard(text: String, action: String, onAction: () -> Unit, accent: Boolean = true) {
    val color = if (accent) VC.Amber else VC.Cyan
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.6f), shape)
            .padding(14.dp),
    ) {
        Text(text, color = VC.Text, fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))
        NeonButton(action, onAction, primary = accent, modifier = Modifier.fillMaxWidth(), height = 48.dp)
    }
}

@Composable
private fun CheatCard(
    cheat: Cheat,
    catalog: Catalog,
    favorite: Boolean,
    verified: Set<String>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
) {
    val uri = LocalUriHandler.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(VC.Surface)
            .border(1.dp, if (expanded) VC.Cyan else VC.Stroke, shape)
            .clickable(onClick = onToggleExpand)
            .animateContentSize()
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(cheat.name, color = VC.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(catalog.categoryName(cheat.categoryId), color = VC.Pink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            IconTap(
                if (favorite) VCIcons.StarFilled else VCIcons.StarOutline,
                if (favorite) "Favoriden çıkar" else "Favorilere ekle",
                tint = if (favorite) VC.Amber else VC.Muted,
                onClick = onToggleFavorite,
            )
        }
        Text(cheat.description, color = VC.Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        Row(
            Modifier.padding(top = 10.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VC.NavyDeep)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    cheat.code, color = VC.Cyan, fontFamily = Mono, fontWeight = FontWeight.Bold,
                    fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            NeonButton("Kodu Kopyala", onCopy, primary = false, icon = VCIcons.Copy, height = 46.dp)
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusBadge(cheat.effectiveStatus(verified))
            if (cheat.versionNote != null) NoteBadge()
        }
        if (expanded) {
            if (cheat.versionNote != null) {
                Text(
                    "Sürüm notu: ${cheat.versionNote}",
                    color = VC.Text, fontSize = 13.sp,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VC.PinkDim.copy(alpha = 0.5f))
                        .padding(10.dp),
                )
            }
            if (cheat.aliases.isNotEmpty()) {
                Text(
                    "Alternatif yazım: ${cheat.aliases.joinToString()} (panel her zaman ana kodu gönderir)",
                    color = VC.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp),
                )
            }
            Text(
                if (cheat.code in verified) "Test durumu: oyunda etkisi görüldü (kullanıcı onayı)."
                else "Test durumu: ${cheat.testStatus.label} — gerçek oyunda etkisi henüz onaylanmadı.",
                color = VC.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp),
            )
            Text("Kaynaklar", color = VC.Text, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            cheat.sourceIds.mapNotNull { catalog.source(it) }.forEach { s ->
                Text(
                    "↗ ${s.title}",
                    color = VC.Cyan, fontSize = 13.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { runCatching { uri.openUri(s.url) } }
                        .padding(vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ManualEntryDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VC.Surface,
        title = { Text("Klavyeyle elle giriş", color = VC.Cyan, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ManualStep(VCIcons.Keyboard, "1. Bluetooth klavye", "Klavyeyi eşleştirme moduna al. Telefonda Ayarlar → Bluetooth → yeni cihaz eşle ile bağla.")
                ManualStep(VCIcons.Cable, "1b. USB klavye", "USB-C/OTG adaptörüyle klavyeyi telefona tak. Çoğu telefon ek ayar istemez.")
                ManualStep(VCIcons.Gamepad, "2. Oyuna gir", "Vice City'yi aç, kayıtlı oyunu yükle ve oynanışa geç. Önce oyunu kaydetmen önerilir; bazı hileler geri alınamaz.")
                ManualStep(VCIcons.Copy, "3. Kodu yaz", "Bu uygulamada kodu bul, harf harf klavyeden yaz. Enter'a basma; büyük/küçük harf fark etmez. Yanlış yazarsan baştan yaz.")
                ManualStep(VCIcons.Check, "4. Sonucu kontrol et", "Kod doğru girildiyse oyun ekranda hile mesajı gösterir. Mesaj gelmezse kodu tekrar yaz.")
                Text(
                    "Not: Oyunda metin kutusu olmadığı için kopyalanan kod yapıştırılamaz. \"Kodu Kopyala\" kodu not almak ya da başka bir uygulamada görmek içindir.",
                    color = VC.Muted, fontSize = 13.sp,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Anladım", color = VC.Cyan, fontWeight = FontWeight.Bold) } },
    )
}

@Composable
private fun ManualStep(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String) {
    Row {
        Icon(icon, null, tint = VC.Pink, modifier = Modifier.size(22.dp).padding(top = 2.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = VC.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(text, color = VC.Muted, fontSize = 14.sp)
        }
    }
}

@Composable
private fun CatalogInfoDialog(catalog: Catalog, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VC.Surface,
        title = { Text("Katalog hakkında", color = VC.Cyan, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${catalog.game} için belgelenmiş ${catalog.cheats.size} klavye kodu. Android 10th Anniversary sürümü, " +
                        "PC'deki klasik Vice City kodlarını kullanır. Tümü gerçek cihazda test bekliyor.",
                    color = VC.Text, fontSize = 14.sp,
                )
                Text("Hariç tutulan kodlar", color = VC.Pink, fontWeight = FontWeight.Bold)
                catalog.excluded.forEach { e ->
                    Text("• ${e.code}: ${e.reason}", color = VC.Muted, fontSize = 13.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat", color = VC.Cyan) } },
    )
}
