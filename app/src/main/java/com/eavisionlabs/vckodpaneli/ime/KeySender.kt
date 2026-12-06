package com.eavisionlabs.vckodpaneli.ime

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.delay

/**
 * Hile kodunu yalnızca aktif giriş bağlantısı (InputConnection) üzerinden gönderir.
 * Oyunlar klavyeyi farklı okuduğu için dört yöntem var; kullanıcı panelden seçer.
 */
object KeySender {

    enum class Mode(val label: String, val detail: String) {
        HARF_KUCUK("Yöntem 1", "Harf harf metin (küçük harf) — klasik oyun klavyeleri gibi"),
        HARF_BUYUK("Yöntem 2", "Harf harf metin (BÜYÜK harf)"),
        DONANIM("Yöntem 3", "Donanım klavyesi tuş olayları"),
        SANAL_TUS("Yöntem 4", "Sanal klavye tuş olayları"),
        SHIZUKU("Yöntem 5", "Sistem girişi (Shizuku) — fiziksel klavye gibi");

        companion object {
            fun of(i: Int): Mode = entries[i.coerceIn(0, entries.size - 1)]
        }
    }

    sealed interface Result {
        data object Sent : Result
        data class Failed(val sentChars: Int, val reason: String) : Result
    }

    private val keyMap: KeyCharacterMap by lazy { KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD) }

    fun keyCodeFor(ch: Char): Int? = when (ch.uppercaseChar()) {
        in 'A'..'Z' -> KeyEvent.KEYCODE_A + (ch.uppercaseChar() - 'A')
        in '0'..'9' -> KeyEvent.KEYCODE_0 + (ch - '0')
        else -> null
    }

    /**
     * @param connection Gönderim boyunca o anki bağlantıyı döndürür. Bağlantı
     * değişir ya da kaybolursa gönderim durdurulur; başka bir uygulamaya harf yazılmaz.
     */
    suspend fun send(
        code: String,
        delayMs: Long,
        mode: Mode,
        connection: () -> InputConnection?,
    ): Result {
        val start = connection() ?: return Result.Failed(0, "Etkin giriş bağlantısı yok.")
        code.forEachIndexed { index, raw ->
            val ic = connection()
            if (ic == null || ic !== start) {
                return Result.Failed(index, "Giriş bağlantısı gönderim sırasında değişti.")
            }
            if (keyCodeFor(raw) == null) return Result.Failed(index, "Geçersiz karakter: $raw")
            val ok = when (mode) {
                Mode.HARF_KUCUK -> ic.commitText(raw.lowercaseChar().toString(), 1)
                Mode.HARF_BUYUK -> ic.commitText(raw.uppercaseChar().toString(), 1)
                Mode.DONANIM -> sendHardware(ic, raw.lowercaseChar())
                Mode.SANAL_TUS -> sendSoft(ic, keyCodeFor(raw)!!)
                Mode.SHIZUKU -> return Result.Failed(index, "Yöntem 5 klavye bağlantısını kullanmaz.")
            }
            if (!ok) return Result.Failed(index, "Bağlantı karakteri kabul etmedi.")
            delay(delayMs)
        }
        return Result.Sent
    }

    /** Fiziksel klavye gibi: yazılım bayrağı yok, kaynak KEYBOARD. */
    private suspend fun sendHardware(ic: InputConnection, ch: Char): Boolean {
        val events = keyMap.getEvents(charArrayOf(ch)) ?: return false
        for (e in events) {
            val t = SystemClock.uptimeMillis()
            val ev = KeyEvent(t, t, e.action, e.keyCode, 0, e.metaState, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD)
            if (!ic.sendKeyEvent(ev)) return false
            if (e.action == KeyEvent.ACTION_DOWN) delay(PRESS_MS)
        }
        return true
    }

    private suspend fun sendSoft(ic: InputConnection, keyCode: Int): Boolean {
        val down = SystemClock.uptimeMillis()
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        if (!ic.sendKeyEvent(KeyEvent(down, down, KeyEvent.ACTION_DOWN, keyCode, 0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags, InputDevice.SOURCE_KEYBOARD))) return false
        delay(PRESS_MS)
        return ic.sendKeyEvent(KeyEvent(down, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, keyCode, 0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags, InputDevice.SOURCE_KEYBOARD))
    }

    private const val PRESS_MS = 18L
}
