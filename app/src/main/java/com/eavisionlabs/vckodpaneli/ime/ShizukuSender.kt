package com.eavisionlabs.vckodpaneli.ime

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

/**
 * Shizuku, kullanıcının telefonda "Kablosuz hata ayıklama" ile başlattığı yardımcı uygulamadır.
 * Onun üzerinden çalışan `input keyboard text` komutu, tuşları klavye uygulaması yerine
 * sistemin giriş katmanından (fiziksel klavye gibi) odaktaki pencereye gönderir.
 */
object ShizukuSender {
    const val PACKAGE = "moe.shizuku.privileged.api"
    private const val REQUEST_CODE = 4242

    enum class State(val message: String) {
        NOT_RUNNING("Shizuku çalışmıyor ya da yüklü değil."),
        NO_PERMISSION("Shizuku izni verilmedi."),
        READY("Hazır."),
    }

    fun state(): State = try {
        when {
            !Shizuku.pingBinder() -> State.NOT_RUNNING
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> State.READY
            else -> State.NO_PERMISSION
        }
    } catch (_: Throwable) {
        State.NOT_RUNNING
    }

    fun requestPermission() {
        runCatching { Shizuku.requestPermission(REQUEST_CODE) }
    }

    /** Kodu harf harf, her harf için ayrı `input` komutuyla yazar. */
    suspend fun typeText(code: String, delayMs: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            for (ch in code.lowercase()) {
                require(ch in 'a'..'z' || ch in '0'..'9') { "Geçersiz karakter: $ch" }
                run(arrayOf("input", "keyboard", "text", ch.toString()))
                delay(delayMs)
            }
        }
    }

    private fun run(cmd: Array<String>) {
        // Shizuku 13'te newProcess gizli; resmi örneklerdeki gibi yansıma ile çağrılır.
        val m = Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java,
        )
        m.isAccessible = true
        val p = m.invoke(null, cmd, null, null) as Process
        val exit = p.waitFor()
        if (exit != 0) {
            val err = p.errorStream.bufferedReader().readText().take(200)
            error("komut hatası ($exit) $err")
        }
    }
}
