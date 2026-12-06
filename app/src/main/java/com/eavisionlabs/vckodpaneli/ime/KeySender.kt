package com.eavisionlabs.vckodpaneli.ime

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.delay

/**
 * Tek tuş gönderme işlevi. Otomatik gönderim, Harf Klavyesi ve Giriş Testi
 * yalnızca [emit] üzerinden tuş yollar; hepsi aynı olayları üretir.
 *
 * Önemli ayrım: [emit]'in true dönmesi yalnızca Android'in olayı aktif giriş
 * bağlantısı üzerinden hedef pencereye ilettiği anlamına gelir. Oyunun hileyi
 * işleyip işlemediğini uygulama göremez; bunu kullanıcı oyunda kontrol eder.
 */
object KeySender {

    data class Timing(val holdMs: Long, val gapMs: Long) {
        override fun toString() = "basılı ${holdMs}ms / ara ${gapMs}ms"
    }

    /** Elle yazmaya yakın varsayılan zamanlama. */
    val DEFAULT_TIMING = Timing(holdMs = 120, gapMs = 160)

    /** Linux giriş tarama kodları: A..Z ve 0..9 (fiziksel klavyedeki değerler). */
    private val LETTER_SCAN = intArrayOf(
        30, 48, 46, 32, 18, 33, 34, 35, 23, 36, 37, 38, 50,
        49, 24, 25, 16, 19, 31, 20, 22, 47, 17, 45, 21, 44,
    )
    private val DIGIT_SCAN = intArrayOf(11, 2, 3, 4, 5, 6, 7, 8, 9, 10)

    class Key(val char: Char, val keyCode: Int, val scanCode: Int)

    fun keyFor(ch: Char): Key? = when (val u = ch.uppercaseChar()) {
        in 'A'..'Z' -> Key(u, KeyEvent.KEYCODE_A + (u - 'A'), LETTER_SCAN[u - 'A'])
        in '0'..'9' -> Key(u, KeyEvent.KEYCODE_0 + (u - '0'), DIGIT_SCAN[u - '0'])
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

    /** Tek bir tuş olayı (basma ya da bırakma) gönderir ve dönüş değerini günlüğe yazar. */
    fun emit(ic: InputConnection, key: Key, action: Int, downTime: Long, eventTime: Long, source: String): Boolean {
        val ev = KeyEvent(
            downTime, eventTime, action, key.keyCode, 0, 0,
            keyboardDeviceId(), key.scanCode, 0, InputDevice.SOURCE_KEYBOARD,
        )
        val ok = ic.sendKeyEvent(ev)
        val a = if (action == KeyEvent.ACTION_DOWN) "BAS " else "BIRAK"
        SendLog.d("[$source] $a ${key.char} kod=${key.keyCode} sc=${key.scanCode} → Android ${if (ok) "kabul etti" else "REDDETTİ"}")
        return ok
    }

    sealed interface Result {
        /** Bütün olaylar Android tarafından kabul edildi (oyunun işlediği anlamına gelmez). */
        data class Delivered(val events: Int) : Result
        data class Failed(val sentChars: Int, val total: Int, val reason: String) : Result
    }

    /**
     * Kodu harf harf gönderir: her harf için BAS → [Timing.holdMs] bekle → BIRAK → [Timing.gapMs] bekle.
     * @param validConnection Her olaydan önce çağrılır; bağlantı kaybolduysa ya da hedef
     *        değiştiyse null döner ve gönderim durur.
     */
    suspend fun sendCode(
        code: String,
        timing: Timing,
        source: String,
        validConnection: () -> InputConnection?,
    ): Result {
        val keys = code.map { keyFor(it) ?: return Result.Failed(0, code.length, "Geçersiz karakter: $it") }
        var events = 0
        keys.forEachIndexed { index, key ->
            val ic1 = validConnection()
                ?: return Result.Failed(index, code.length, "Giriş bağlantısı kayboldu ya da hedef değişti.")
            val down = SystemClock.uptimeMillis()
            if (!emit(ic1, key, KeyEvent.ACTION_DOWN, down, down, source)) {
                return Result.Failed(index, code.length, "Android '${key.char}' basışını reddetti.")
            }
            events++
            delay(timing.holdMs)
            // Bırakma olayı, basılan tuş takılı kalmasın diye bağlantı değişse bile aynı bağlantıya denenir.
            val ic2 = validConnection()
            val upOk = emit(ic2 ?: ic1, key, KeyEvent.ACTION_UP, down, SystemClock.uptimeMillis(), source)
            if (ic2 == null) return Result.Failed(index, code.length, "Giriş bağlantısı '${key.char}' basılıyken değişti.")
            if (!upOk) return Result.Failed(index, code.length, "Android '${key.char}' bırakışını reddetti.")
            events++
            if (index < keys.lastIndex) delay(timing.gapMs)
        }
        return Result.Delivered(events)
    }
}
