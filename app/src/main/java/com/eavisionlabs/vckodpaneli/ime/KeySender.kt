package com.eavisionlabs.vckodpaneli.ime

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.delay

/**
 * Hile kodunu yalnızca aktif giriş bağlantısı (InputConnection) üzerinden gönderir.
 *
 * Vice City klavyeyi her oyun karesinde "tuş şu an basılı mı?" diye yoklar. Basma ve
 * bırakma aynı kare içinde olursa harf hiç görülmez. Bu yüzden her harf, insan parmağı
 * gibi birkaç kare boyunca basılı tutulur ve harfler arasında da bekleme bırakılır.
 */
object KeySender {

    enum class Mode(val label: String, val detail: String, val holdMs: Long, val gapMs: Long) {
        BASILI("Yöntem 1", "Basılı tuş (önerilen)", 110, 110),
        BASILI_YAVAS("Yöntem 2", "Basılı tuş, yavaş", 200, 200),
        SANAL_BASILI("Yöntem 3", "Sanal klavye tuşu, basılı", 110, 110),
        METIN("Yöntem 4", "Harf harf metin", 0, 150);

        companion object {
            fun of(i: Int): Mode = entries[i.coerceIn(0, entries.size - 1)]
        }
    }

    sealed interface Result {
        data object Sent : Result
        data class Failed(val sentChars: Int, val reason: String) : Result
    }

    fun keyCodeFor(ch: Char): Int? = when (val u = ch.uppercaseChar()) {
        in 'A'..'Z' -> KeyEvent.KEYCODE_A + (u - 'A')
        in '0'..'9' -> KeyEvent.KEYCODE_0 + (u - '0')
        else -> null
    }

    /**
     * @param connection Gönderim boyunca o anki bağlantıyı döndürür. Bağlantı
     * değişir ya da kaybolursa gönderim durdurulur; başka bir uygulamaya harf yazılmaz.
     */
    suspend fun send(
        code: String,
        mode: Mode,
        connection: () -> InputConnection?,
    ): Result {
        val start = connection() ?: return Result.Failed(0, "Etkin giriş bağlantısı yok.")
        code.forEachIndexed { index, raw ->
            val ic = connection()
            if (ic == null || ic !== start) {
                return Result.Failed(index, "Giriş bağlantısı gönderim sırasında değişti.")
            }
            val keyCode = keyCodeFor(raw) ?: return Result.Failed(index, "Geçersiz karakter: $raw")
            val ok = when (mode) {
                Mode.BASILI, Mode.BASILI_YAVAS -> press(ic, keyCode, mode.holdMs, soft = false)
                Mode.SANAL_BASILI -> press(ic, keyCode, mode.holdMs, soft = true)
                Mode.METIN -> ic.commitText(raw.lowercaseChar().toString(), 1)
            }
            if (!ok) return Result.Failed(index, "Bağlantı karakteri kabul etmedi.")
            delay(mode.gapMs)
        }
        return Result.Sent
    }

    private suspend fun press(ic: InputConnection, keyCode: Int, holdMs: Long, soft: Boolean): Boolean {
        val flags = if (soft) KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE else 0
        val down = SystemClock.uptimeMillis()
        val ok = ic.sendKeyEvent(
            KeyEvent(down, down, KeyEvent.ACTION_DOWN, keyCode, 0, 0,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags, InputDevice.SOURCE_KEYBOARD)
        )
        if (!ok) return false
        delay(holdMs)
        return ic.sendKeyEvent(
            KeyEvent(down, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, keyCode, 0, 0,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags, InputDevice.SOURCE_KEYBOARD)
        )
    }
}
