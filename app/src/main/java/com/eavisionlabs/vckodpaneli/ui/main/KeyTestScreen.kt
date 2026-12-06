package com.eavisionlabs.vckodpaneli.ui.main

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.InputType
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.eavisionlabs.vckodpaneli.ime.ShizukuSender
import com.eavisionlabs.vckodpaneli.ui.components.IconTap
import com.eavisionlabs.vckodpaneli.ui.components.NeonButton
import com.eavisionlabs.vckodpaneli.ui.theme.Mono
import com.eavisionlabs.vckodpaneli.ui.theme.VC
import com.eavisionlabs.vckodpaneli.ui.theme.VCIcons
import kotlinx.coroutines.delay

/**
 * Oyun gibi davranan (metin kutusu olmayan) bir alan. Klavyeden gelen tuşları kaydeder;
 * böylece hangi yöntemin tuşları gerçekten ilettiği telefonda görülür.
 */
@SuppressLint("ViewConstructor")
private class KeyProbeView(context: Context, private val onLog: (String) -> Unit) : View(context) {
    init {
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun onCheckIsTextEditor(): Boolean = true

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection {
        outAttrs.inputType = InputType.TYPE_NULL
        outAttrs.imeOptions = EditorInfo.IME_FLAG_NO_FULLSCREEN or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        return BaseInputConnection(this, false)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val ch = event.unicodeChar
        val label = if (ch != 0) ch.toChar().toString() else KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        val soft = if (event.flags and KeyEvent.FLAG_SOFT_KEYBOARD != 0) "s" else ""
        onLog(label + soft)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean = true

    override fun onKeyMultiple(keyCode: Int, repeatCount: Int, event: KeyEvent): Boolean {
        onLog("[çoklu:${event.characters}]")
        return true
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) openKeyboard()
        return true
    }

    fun openKeyboard() {
        requestFocus()
        context.getSystemService(InputMethodManager::class.java).showSoftInput(this, 0)
    }
}

@Composable
fun KeyTestScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val log = remember { mutableStateListOf<String>() }
    var shizuku by remember { mutableStateOf(ShizukuSender.state()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            shizuku = ShizukuSender.state()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp)) {
            IconTap(VCIcons.Close, "Geri", tint = VC.Muted, onClick = onBack)
            Column(Modifier.padding(top = 4.dp)) {
                Text("Tuş Testi", color = VC.Cyan, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Text("Hangi yöntem tuşları iletiyor?", color = VC.Muted, fontSize = 13.sp)
            }
        }

        // Oyun yerine geçen alan
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            AndroidView(
                factory = { c -> KeyProbeView(c) { s -> log.add(s) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VC.NavyDeep)
                    .border(2.dp, VC.Pink, RoundedCornerShape(12.dp)),
            )
            Text(
                "↑ Bu pembe kutuya dokun → hile paneli açılır → THUGSTOOLS seç → Hileyi Çalıştır. " +
                    "Her yöntemi pembe Yöntem düğmesiyle sırayla dene.",
                color = VC.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                "Gelen tuşlar: " + if (log.isEmpty()) "—" else log.joinToString(" "),
                color = VC.Cyan, fontFamily = Mono, fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VC.Surface)
                    .padding(10.dp),
            )
            Row(Modifier.padding(top = 6.dp)) {
                NeonButton("Temizle", { log.clear() }, primary = false, height = 44.dp)
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            InfoCard(
                "Yöntem 1–4 tuşları klavye uygulaması üzerinden yollar. Vice City bunları okumazsa " +
                    "Yöntem 5 tuşları sistemin giriş katmanından, fiziksel klavye gibi gönderir. " +
                    "Bunun için ücretsiz Shizuku uygulaması gerekir."
            )
            val (label, color) = when (shizuku) {
                ShizukuSender.State.READY -> "Yöntem 5 hazır" to VC.Green
                ShizukuSender.State.NO_PERMISSION -> "Shizuku çalışıyor, izin bekleniyor" to VC.Amber
                ShizukuSender.State.NOT_RUNNING -> "Shizuku çalışmıyor / yüklü değil" to VC.Red
            }
            Text(label, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                "Yöntem 5 kurulumu:\n" +
                    "1. Shizuku'yu Play Store'dan yükle.\n" +
                    "2. Ayarlar → Telefon hakkında → MIUI/HyperOS sürümüne 7 kez dokun (Geliştirici seçenekleri açılır).\n" +
                    "3. Ayarlar → Ek ayarlar → Geliştirici seçenekleri → Kablosuz hata ayıklama'yı aç (Wi-Fi gerekir).\n" +
                    "4. Shizuku'yu aç → \"Kablosuz hata ayıklama ile başlat\" → Eşleştirme'yi izle.\n" +
                    "5. Buraya dön → \"Shizuku İzni Ver\".",
                color = VC.Text, fontSize = 14.sp,
            )
            Row {
                NeonButton(
                    "Shizuku'yu Yükle",
                    {
                        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${ShizukuSender.PACKAGE}"))
                        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${ShizukuSender.PACKAGE}"))
                        runCatching { ctx.startActivity(market) }.onFailure { runCatching { ctx.startActivity(web) } }
                    },
                    primary = false, modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                NeonButton(
                    "Shizuku İzni Ver",
                    { ShizukuSender.requestPermission() },
                    enabled = shizuku == ShizukuSender.State.NO_PERMISSION,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
