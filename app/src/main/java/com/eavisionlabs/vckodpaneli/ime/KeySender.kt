package com.eavisionlabs.vckodpaneli.ime

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.delay

/**
 * Hile kodunu yalnızca aktif giriş bağlantısı (InputConnection) üzerinden, fiziksel
 * klavyeye olabildiğince benzeyen tuş olaylarıyla gönderir:
 *  - Her harf insan parmağı gibi basılı tutulur (oyun klavyeyi kare kare yoklar; çok kısa
 *    basış hiç görülmeyebilir).
 *  - Her olaya gerçek klavyedeki tarama kodu (scan code) eklenir; PC'den uyarlanan oyun
 *    kodu tuşları tarama koduyla eşliyor olabilir. Sanal tuşlarda bu değer normalde 0'dır.
 *  - Yazılım klavyesi bayrağı konmaz, kaynak KEYBOARD'dır.
 *  - Bağlı gerçek bir harf klavyesi varsa (Bluetooth/USB) onun cihaz kimliği kullanılır.
 */
object KeySender {
    private const val HOLD_MS = 100L
    private const val GAP_MS = 100L

    /** Linux giriş tarama kodları: A..Z */
    private val LETTER_SCAN = intArrayOf(
        30, 48, 46, 32, 18, 33, 34, 35, 23, 36, 37, 38, 50,
        49, 24, 25, 16, 19, 31, 20, 22, 47, 17, 45, 21, 44,
    )
    /** 0..9 */
    private val DIGIT_SCAN = intArrayOf(11, 2, 3, 4, 5, 6, 7, 8, 9, 10)

    sealed interface Result {
        data object Sent : Result
        data class Failed(val sentChars: Int, val reason: String) : Result
    }

    private class Key(val keyCode: Int, val scanCode: Int)

    private fun keyFor(ch: Char): Key? = when (val u = ch.uppercaseChar()) {
        in 'A'..'Z' -> Key(KeyEvent.KEYCODE_A + (u - 'A'), LETTER_SCAN[u - 'A'])
        in '0'..'9' -> Key(KeyEvent.KEYCODE_0 + (u - '0'), DIGIT_SCAN[u - '0'])
        else -> null
    }

    /** Bağlı fiziksel harf klavyesi varsa onun kimliği, yoksa sanal klavye kimliği. */
    fun keyboardDeviceId(): Int {
        for (id in InputDevice.getDeviceIds()) {
            val dev: InputDevice = InputDevice.getDevice(id) ?: continue
            if (!dev.isVirtual && dev.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC) return id
        }
        return KeyCharacterMap.VIRTUAL_KEYBOARD
    }

    /**
     * @param connection Gönderim boyunca o anki bağlantıyı döndürür. Bağlantı
     * değişir ya da kaybolursa gönderim durdurulur; başka bir uygulamaya harf yazılmaz.
     */
    suspend fun send(code: String, connection: () -> InputConnection?): Result {
        val start = connection() ?: return Result.Failed(0, "Etkin giriş bağlantısı yok.")
        val deviceId = keyboardDeviceId()
        code.forEachIndexed { index, ch ->
            val ic = connection()
            if (ic == null || ic !== start) {
                return Result.Failed(index, "Giriş bağlantısı gönderim sırasında değişti.")
            }
            val key = keyFor(ch) ?: return Result.Failed(index, "Geçersiz karakter: $ch")
            val downTime = SystemClock.uptimeMillis()
            if (!ic.sendKeyEvent(event(downTime, downTime, KeyEvent.ACTION_DOWN, key, deviceId))) {
                return Result.Failed(index, "Bağlantı tuşu kabul etmedi.")
            }
            delay(HOLD_MS)
            if (!ic.sendKeyEvent(event(downTime, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, key, deviceId))) {
                return Result.Failed(index, "Bağlantı tuşu kabul etmedi.")
            }
            delay(GAP_MS)
        }
        return Result.Sent
    }

    /** Elle Yaz için tek bir tuş olayı (basma ya da bırakma). */
    fun sendRaw(ic: InputConnection, ch: Char, action: Int, downTime: Long, eventTime: Long): Boolean {
        val key = keyFor(ch) ?: return false
        return ic.sendKeyEvent(event(downTime, eventTime, action, key, keyboardDeviceId()))
    }

    private fun event(downTime: Long, eventTime: Long, action: Int, key: Key, deviceId: Int) = KeyEvent(
        downTime, eventTime, action, key.keyCode, 0, 0,
        deviceId, key.scanCode, 0, InputDevice.SOURCE_KEYBOARD,
    )
}
