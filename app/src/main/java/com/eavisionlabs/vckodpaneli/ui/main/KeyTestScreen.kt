package com.eavisionlabs.vckodpaneli.ui.main

import android.os.SystemClock
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eavisionlabs.vckodpaneli.data.UserPrefs
import com.eavisionlabs.vckodpaneli.ime.ImeBridge
import com.eavisionlabs.vckodpaneli.ime.KeySender
import com.eavisionlabs.vckodpaneli.ime.SendLog
import com.eavisionlabs.vckodpaneli.ui.components.GameCheckCard
import com.eavisionlabs.vckodpaneli.ui.components.IconTap
import com.eavisionlabs.vckodpaneli.ui.components.NeonButton
import com.eavisionlabs.vckodpaneli.ui.theme.Mono
import com.eavisionlabs.vckodpaneli.ui.theme.VC
import com.eavisionlabs.vckodpaneli.ui.theme.VCIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val TEST_CODE = "ASPIRINE"

/**
 * Giriş Testi'nin yakaladığı tuşlar. Ekranda yazı alanı yoktur; tuşlar Vice City'deki
 * gibi pencere (Activity) düzeyinde okunur. MainActivity.dispatchKeyEvent buraya aktarır.
 */
object KeyTestLog {
    @Volatile
    var active = false

    /** Basılıp bırakılmış harfler, sırayla. */
    var typed by mutableStateOf("")
        private set
    val entries = mutableStateListOf<String>()
    var unpaired by mutableStateOf(0)
        private set
    private val downAt = HashMap<Int, Long>()

    fun reset() {
        typed = ""
        entries.clear()
        unpaired = 0
        downAt.clear()
    }

    /** true dönerse olay test tarafından tüketildi. */
    fun onKey(e: KeyEvent): Boolean {
        if (!active) return false
        val ch = e.unicodeChar.takeIf { it != 0 }?.toChar()?.uppercaseChar()
        when (e.action) {
            KeyEvent.ACTION_DOWN -> if (e.repeatCount == 0) {
                downAt[e.keyCode] = SystemClock.uptimeMillis()
                unpaired++
            }
            KeyEvent.ACTION_UP -> {
                val t0 = downAt.remove(e.keyCode)
                if (t0 != null) unpaired--
                val label = ch?.toString() ?: KeyEvent.keyCodeToString(e.keyCode).removePrefix("KEYCODE_")
                val held = t0?.let { "${SystemClock.uptimeMillis() - it}ms" } ?: "?"
                entries.add("$label($held)")
                if (t0 != null && ch != null) typed += ch
                SendLog.d("[Giriş Testi] alındı: $label bas+bırak, sc=${e.scanCode} cihaz=${e.deviceId}")
            }
            KeyEvent.ACTION_MULTIPLE -> entries.add("[çoklu:${e.characters}]")
        }
        return true
    }
}

@Composable
fun KeyTestScreen(prefs: UserPrefs, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var androidResult by remember { mutableStateOf<String?>(null) }
    val inputTest by prefs.inputTestPassed.collectAsState()
    val auto by prefs.autoWorked.collectAsState()
    val manual by prefs.manualWorked.collectAsState()

    DisposableEffect(Unit) {
        KeyTestLog.active = true
        onDispose { KeyTestLog.active = false }
    }

    val typed = KeyTestLog.typed
    val success = typed == TEST_CODE && KeyTestLog.unpaired == 0
    // Harf Klavyesiyle elle yazılınca da sonuç kaydedilir.
    LaunchedEffect(success) { if (success) prefs.setInputTest(true) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            IconTap(VCIcons.Close, "Geri", tint = VC.Muted, onClick = onBack)
            Spacer(Modifier.width(4.dp))
            Column(Modifier.padding(top = 4.dp)) {
                Text("Giriş Testi", color = VC.Cyan, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Text("Oyunla aynı gönderme işlevi; yazı alanı yok, tuşlar pencereden okunur", color = VC.Muted, fontSize = 13.sp)
            }
        }

        InfoCard(
            "Bu test, telefonun klavye panelinden gelen tuşları bir uygulama penceresine iletip iletmediğini ölçer. " +
                "Başarılı olması oyunun hileyi işlediğini göstermez; onu oyunda can 75 iken ASPIRINE gönderip canın 100 olmasıyla anlarız."
        )

        NeonButton(
            text = if (running) "Gönderiliyor…" else "1) Otomatik Gönder: $TEST_CODE",
            enabled = !running,
            onClick = {
                focus.clearFocus(force = true)
                val svc = ImeBridge.service()
                if (svc == null) {
                    Toast.makeText(ctx, "VC Kod Paneli klavyesi seçili değil (Kurulum 2. adım).", Toast.LENGTH_LONG).show()
                } else {
                    KeyTestLog.reset()
                    androidResult = null
                    running = true
                    scope.launch {
                        delay(200)
                        val r = svc.deliver(TEST_CODE, "Giriş Testi")
                        delay(400) // son olayların pencereye ulaşması için
                        androidResult = when (r) {
                            is KeySender.Result.Delivered -> "Android ${r.events}/${TEST_CODE.length * 2} tuş olayını kabul etti."
                            is KeySender.Result.Failed -> "Gönderim durdu (${r.sentChars}/${r.total} harf): ${r.reason}"
                        }
                        val ok = KeyTestLog.typed == TEST_CODE && KeyTestLog.unpaired == 0
                        prefs.setInputTest(ok)
                        SendLog.d("[Giriş Testi] sonuç: ${if (ok) "BAŞARILI" else "BAŞARISIZ"} — beklenen $TEST_CODE, alınan '${KeyTestLog.typed}'")
                        running = false
                    }
                }
            },
            icon = VCIcons.Bolt,
            modifier = Modifier.fillMaxWidth(),
        )
        NeonButton(
            text = "2) Harf Klavyesiyle Yaz",
            primary = false,
            enabled = !running,
            onClick = {
                focus.clearFocus(force = true)
                KeyTestLog.reset()
                androidResult = null
                val msg = when (ImeBridge.openPanel(manual = true)) {
                    ImeBridge.OpenResult.Requested -> null
                    ImeBridge.OpenResult.KeyboardNotActive -> "VC Kod Paneli klavyesi seçili değil (Kurulum 2. adım)."
                    ImeBridge.OpenResult.NoConnection -> "Klavye bu ekrana bağlanmadı. Ekrana bir kez dokunup tekrar dene."
                }
                if (msg != null) Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
            },
            icon = VCIcons.Keyboard,
            modifier = Modifier.fillMaxWidth(),
        )

        val resultText: String
        val resultColor: Color
        when {
            success -> {
                resultText = "BAŞARILI — ekran tam olarak $TEST_CODE aldı"
                resultColor = VC.Green
            }
            typed.isEmpty() && androidResult == null -> {
                resultText = "Henüz tuş gelmedi"
                resultColor = VC.Muted
            }
            else -> {
                val extra = if (KeyTestLog.unpaired > 0) " (bırakılmayan ${KeyTestLog.unpaired} tuş)" else ""
                resultText = "BAŞARISIZ — beklenen $TEST_CODE, alınan '${typed.ifEmpty { "—" }}'$extra"
                resultColor = VC.Red
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(VC.Surface)
                .border(1.dp, if (resultColor == VC.Muted) VC.Stroke else resultColor, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Alınan harfler: ${typed.ifEmpty { "—" }}", color = VC.Cyan, fontFamily = Mono, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (KeyTestLog.entries.isNotEmpty()) {
                Text(KeyTestLog.entries.joinToString("  "), color = VC.Muted, fontFamily = Mono, fontSize = 12.sp)
            }
            androidResult?.let { Text(it, color = VC.Text, fontSize = 13.sp) }
            Text(resultText, color = resultColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("Kayıtlı Giriş Testi: ${triText(inputTest, "başarılı", "başarısız", "yapılmadı")}", color = VC.Muted, fontSize = 12.sp)
        }

        Text("Oyunda doğrulama", color = VC.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        InfoCard(
            "Vice City'de canın 75 iken paneli aç, \"Canı doldur\"u seç, \"Hileyi Çalıştır\". Sonra paneli tekrar aç: " +
                "üstte \"Can 100'e çıktı mı?\" sorusu çıkar. Aynısını Harf Klavyesiyle ASPIRINE yazarak dene. " +
                "\"Oyunda test edildi\" yalnızca \"Evet, çalıştı\" deyince işaretlenir."
        )
        GameCheckCard(prefs, compact = false)
        Text(
            "Otomatik: ${triText(auto, "çalıştı", "çalışmadı", "denenmedi")} · " +
                "Harf Klavyesi: ${triText(manual, "çalıştı", "çalışmadı", "denenmedi")} · " +
                "Otomatik zamanlama: ${prefs.autoTiming()}",
            color = VC.Muted, fontSize = 13.sp,
        )
        NeonButton(
            "Doğrulama sonuçlarını sıfırla", { prefs.resetVerification() },
            primary = false, modifier = Modifier.fillMaxWidth(), height = 44.dp,
        )

        Row {
            Text("Günlük", color = VC.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            NeonButton("Kopyala", {
                clipboard.setText(AnnotatedString(SendLog.text()))
                Toast.makeText(ctx, "Günlük kopyalandı", Toast.LENGTH_SHORT).show()
            }, primary = false, height = 40.dp)
            Spacer(Modifier.width(6.dp))
            NeonButton("Temizle", { SendLog.clear() }, primary = false, height = 40.dp)
        }
        Text(
            if (SendLog.lines.isEmpty()) "—" else SendLog.lines.takeLast(80).joinToString("\n"),
            color = Color(0xFFB8C2F0), fontFamily = Mono, fontSize = 11.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(VC.NavyDeep)
                .padding(10.dp),
        )
        Spacer(Modifier.padding(bottom = 24.dp))
    }
}

private fun triText(v: Boolean?, yes: String, no: String, none: String) = when (v) {
    true -> yes
    false -> no
    null -> none
}
