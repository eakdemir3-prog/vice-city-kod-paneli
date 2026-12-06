package com.eavisionlabs.vckodpaneli.ui.main

import android.annotation.SuppressLint
import android.content.Context
import android.text.InputType
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.eavisionlabs.vckodpaneli.ui.components.IconTap
import com.eavisionlabs.vckodpaneli.ui.components.NeonButton
import com.eavisionlabs.vckodpaneli.ui.theme.Mono
import com.eavisionlabs.vckodpaneli.ui.theme.VC
import com.eavisionlabs.vckodpaneli.ui.theme.VCIcons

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

    private val downAt = HashMap<Int, Long>()
    private val labels = HashMap<Int, String>()

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.repeatCount > 0) return true
        val ch = event.unicodeChar
        labels[keyCode] = if (ch != 0) ch.toChar().toString() else KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        downAt[keyCode] = SystemClock.uptimeMillis()
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val t0 = downAt.remove(keyCode)
        val held = if (t0 != null) "${SystemClock.uptimeMillis() - t0}" else "?"
        onLog("${labels.remove(keyCode) ?: keyCode}$held")
        return true
    }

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
    val log = remember { mutableStateListOf<String>() }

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

        Column(Modifier.padding(horizontal = 16.dp)) {
            InfoCard(
                "Harfin yanındaki sayı, tuşun kaç milisaniye basılı kaldığıdır. Vice City kısa basışları " +
                    "kaçırabilir; harfler burada görünüyor ama oyunda hile çıkmıyorsa Yöntem 2'yi dene."
            )
        }
    }
}
