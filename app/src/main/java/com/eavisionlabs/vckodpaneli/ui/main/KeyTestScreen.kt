package com.eavisionlabs.vckodpaneli.ui.main

import android.os.SystemClock
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eavisionlabs.vckodpaneli.ime.ImeBridge
import com.eavisionlabs.vckodpaneli.ui.components.IconTap
import com.eavisionlabs.vckodpaneli.ui.components.NeonButton
import com.eavisionlabs.vckodpaneli.ui.theme.Mono
import com.eavisionlabs.vckodpaneli.ui.theme.VC
import com.eavisionlabs.vckodpaneli.ui.theme.VCIcons

/**
 * Oyunu taklit eden test: ekranda yazı alanı yok, tuşlar pencere (Activity) düzeyinde
 * okunur — Vice City'nin klavye girişini aldığı yerle aynı. MainActivity.dispatchKeyEvent
 * buraya aktarır.
 */
object KeyTestLog {
    @Volatile
    var active = false
    val entries = mutableStateListOf<String>()
    private val downAt = HashMap<Int, Long>()

    /** true dönerse olay test tarafından tüketildi. */
    fun onKey(e: KeyEvent): Boolean {
        if (!active) return false
        when (e.action) {
            KeyEvent.ACTION_DOWN -> if (e.repeatCount == 0) downAt[e.keyCode] = SystemClock.uptimeMillis()
            KeyEvent.ACTION_UP -> {
                val held = downAt.remove(e.keyCode)?.let { SystemClock.uptimeMillis() - it }
                val ch = e.unicodeChar.takeIf { it != 0 }?.toChar()?.toString()
                    ?: KeyEvent.keyCodeToString(e.keyCode).removePrefix("KEYCODE_")
                entries.add("$ch(${held ?: "?"}ms sc${e.scanCode} d${e.deviceId})")
            }
            KeyEvent.ACTION_MULTIPLE -> entries.add("[çoklu:${e.characters}]")
        }
        return true
    }
}

@Composable
fun KeyTestScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current

    DisposableEffect(Unit) {
        KeyTestLog.active = true
        onDispose { KeyTestLog.active = false }
    }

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
                Text("Tuş Testi", color = VC.Cyan, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Text("Oyun gibi: yazı alanı yok, tuşlar pencereden okunur", color = VC.Muted, fontSize = 13.sp)
            }
        }
        InfoCard(
            "1) \"Paneli Aç\"a bas. 2) THUGSTOOLS'u seç, \"Hileyi Çalıştır\". " +
                "3) Panel kapanınca harfler aşağıda tek tek görünmeli."
        )
        NeonButton(
            text = "Paneli Aç",
            onClick = {
                focus.clearFocus(force = true)
                val msg = when (ImeBridge.openPanel()) {
                    ImeBridge.OpenResult.Requested -> null
                    ImeBridge.OpenResult.KeyboardNotActive -> "VC Kod Paneli klavyesi seçili değil (Kurulum 2. adım)."
                    ImeBridge.OpenResult.NoConnection -> "Klavye bu ekrana bağlanmadı. Ekrana bir kez dokunup tekrar dene."
                }
                if (msg != null) Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
            },
            icon = VCIcons.Keyboard,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            if (KeyTestLog.entries.isEmpty()) "Gelen tuşlar: —"
            else "Gelen tuşlar (${KeyTestLog.entries.size}):\n" + KeyTestLog.entries.joinToString("  "),
            color = VC.Cyan, fontFamily = Mono, fontSize = 13.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(VC.Surface)
                .padding(12.dp),
        )
        NeonButton("Temizle", { KeyTestLog.entries.clear() }, primary = false, modifier = Modifier.fillMaxWidth(), height = 46.dp)
        Text(
            "Harfler burada görünüyor ama oyunda hile çıkmıyorsa: telefon tuşları iletiyor, oyun ise " +
                "klavye uygulamasından gelen tuşları kabul etmiyor demektir.",
            color = VC.Muted, fontSize = 13.sp,
        )
    }
}
