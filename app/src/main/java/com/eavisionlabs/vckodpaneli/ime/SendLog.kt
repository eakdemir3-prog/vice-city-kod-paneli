package com.eavisionlabs.vckodpaneli.ime

import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hata ayıklama günlüğü. Her satır hem Logcat'e (etiket "VCKodPaneli") hem de
 * uygulamadaki Giriş Testi ekranına yazılır; bilgisayar olmadan telefonda okunabilir.
 */
object SendLog {
    const val TAG = "VCKodPaneli"
    private const val MAX = 300
    private val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    val lines = mutableStateListOf<String>()

    fun d(msg: String) {
        Log.d(TAG, msg)
        val line = "${fmt.format(Date())} $msg"
        // Compose durumuna ana iş parçacığından yazılır (servis ve aktivite ana iş parçacığında çalışır).
        lines.add(line)
        while (lines.size > MAX) lines.removeAt(0)
    }

    fun clear() = lines.clear()

    fun text(): String = lines.joinToString("\n")
}
