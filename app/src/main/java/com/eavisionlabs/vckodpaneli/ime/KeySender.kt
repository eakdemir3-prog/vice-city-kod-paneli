package com.eavisionlabs.vckodpaneli.ime

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.delay

/**
 * Hile kodunu, oyunun klavyeden yazılmış gibi algılayacağı tuş olaylarına çevirir
 * ve yalnızca aktif giriş bağlantısı (InputConnection) üzerinden gönderir.
 *
 * Vice City kodları harf harf yazılan tuşlarla kontrol eder; metin kutusu yoktur.
 * Bu yüzden commitText yerine her harf için KEY_DOWN + KEY_UP gönderilir.
 */
object KeySender {

    sealed interface Result {
        data object Sent : Result
        data class Failed(val sentChars: Int, val reason: String) : Result
    }

    fun keyCodeFor(ch: Char): Int? = when (ch) {
        in 'A'..'Z' -> KeyEvent.KEYCODE_A + (ch - 'A')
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
        connection: () -> InputConnection?,
    ): Result {
        val upper = code.uppercase()
        val start = connection() ?: return Result.Failed(0, "Etkin giriş bağlantısı yok.")
        upper.forEachIndexed { index, ch ->
            val ic = connection()
            if (ic == null || ic !== start) {
                return Result.Failed(index, "Giriş bağlantısı gönderim sırasında değişti.")
            }
            val keyCode = keyCodeFor(ch) ?: return Result.Failed(index, "Geçersiz karakter: $ch")
            val downTime = SystemClock.uptimeMillis()
            if (!ic.sendKeyEvent(event(downTime, downTime, KeyEvent.ACTION_DOWN, keyCode))) {
                return Result.Failed(index, "Bağlantı tuş olayını kabul etmedi.")
            }
            delay(PRESS_MS)
            if (!ic.sendKeyEvent(event(downTime, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, keyCode))) {
                return Result.Failed(index, "Bağlantı tuş olayını kabul etmedi.")
            }
            delay(delayMs)
        }
        return Result.Sent
    }

    private fun event(downTime: Long, eventTime: Long, action: Int, keyCode: Int): KeyEvent =
        KeyEvent(
            downTime, eventTime, action, keyCode, 0, 0,
            KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
            KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE,
            InputDevice.SOURCE_KEYBOARD,
        )

    private const val PRESS_MS = 18L
}
