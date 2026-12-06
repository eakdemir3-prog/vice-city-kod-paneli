package com.eavisionlabs.vckodpaneli.data

import android.content.Context
import android.content.SharedPreferences
import com.eavisionlabs.vckodpaneli.ime.KeySender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Oyuna gönderim yöntemi. */
enum class SendMethod(val label: String) { OTOMATIK("Otomatik"), HARF_KLAVYESI("Harf Klavyesi") }

/** Oyunda sonucu kullanıcıya sorulacak son gönderim. */
data class PendingCheck(val code: String, val method: SendMethod)

/**
 * Favoriler, son kullanılanlar ve oyun içi doğrulama sonuçları. Ana uygulama ile
 * klavye servisi aynı süreçte çalıştığı için tek örnek ikisini de anında günceller.
 *
 * "Oyunda test edildi" durumu yalnızca kullanıcı oyunda etkiyi gördüğünü
 * onayladığında verilir; Android'in tuşu kabul etmesi bunun için yeterli sayılmaz.
 */
class UserPrefs private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("vc_kod_paneli", Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(readList(KEY_FAVORITES).toSet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _recents = MutableStateFlow(readList(KEY_RECENTS))
    val recents: StateFlow<List<String>> = _recents.asStateFlow()

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    // ---- Doğrulama ----

    /** Kullanıcının oyunda etkisini gördüğünü onayladığı kodlar. */
    private val _verified = MutableStateFlow(readList(KEY_VERIFIED).toSet())
    val verifiedCodes: StateFlow<Set<String>> = _verified.asStateFlow()

    private val _pending = MutableStateFlow(readPending())
    val pendingCheck: StateFlow<PendingCheck?> = _pending.asStateFlow()

    private val _autoWorked = MutableStateFlow(readTri(KEY_AUTO_WORKED))
    val autoWorked: StateFlow<Boolean?> = _autoWorked.asStateFlow()

    private val _manualWorked = MutableStateFlow(readTri(KEY_MANUAL_WORKED))
    val manualWorked: StateFlow<Boolean?> = _manualWorked.asStateFlow()

    /** Giriş Testi sonucu: null = yapılmadı. */
    private val _inputTest = MutableStateFlow(readTri(KEY_INPUT_TEST))
    val inputTestPassed: StateFlow<Boolean?> = _inputTest.asStateFlow()

    fun setInputTest(passed: Boolean) {
        _inputTest.value = passed
        writeTri(KEY_INPUT_TEST, passed)
    }

    fun setPending(code: String, method: SendMethod) {
        _pending.value = PendingCheck(code, method)
        prefs.edit().putString(KEY_PENDING, "$code|${method.name}").apply()
    }

    fun dismissPending() {
        _pending.value = null
        prefs.edit().remove(KEY_PENDING).apply()
    }

    /** Kullanıcı oyunda sonucu bildirir. */
    fun answerPending(worked: Boolean) {
        val p = _pending.value ?: return
        if (worked) {
            val next = _verified.value + p.code
            _verified.value = next
            writeList(KEY_VERIFIED, next.toList())
        }
        when (p.method) {
            SendMethod.OTOMATIK -> if (_autoWorked.value != true) {
                _autoWorked.value = worked; writeTri(KEY_AUTO_WORKED, worked)
            }
            SendMethod.HARF_KLAVYESI -> if (_manualWorked.value != true) {
                _manualWorked.value = worked; writeTri(KEY_MANUAL_WORKED, worked)
            }
        }
        dismissPending()
    }

    fun resetVerification() {
        _autoWorked.value = null; _manualWorked.value = null; _inputTest.value = null
        prefs.edit().remove(KEY_AUTO_WORKED).remove(KEY_MANUAL_WORKED).remove(KEY_INPUT_TEST).apply()
        dismissPending()
    }

    /** Giriş Testi geçti ama oyun iki yönteme de tepki vermedi. */
    fun gameInputUnverified(): Boolean =
        _inputTest.value == true && _autoWorked.value == false && _manualWorked.value == false

    // ---- Zamanlama ----

    /** Harf Klavyesiyle yazılan son tam kodun ölçülen ortalama zamanlaması. */
    var learnedTiming: KeySender.Timing?
        get() {
            val h = prefs.getLong(KEY_HOLD, -1); val g = prefs.getLong(KEY_GAP, -1)
            return if (h > 0 && g > 0) KeySender.Timing(h, g) else null
        }
        set(value) {
            val e = prefs.edit()
            if (value == null) e.remove(KEY_HOLD).remove(KEY_GAP) else e.putLong(KEY_HOLD, value.holdMs).putLong(KEY_GAP, value.gapMs)
            e.apply()
        }

    /**
     * Otomatik gönderim zamanlaması. Harf Klavyesi oyunda çalıştıysa ve otomatik
     * çalışmadıysa, kullanıcının elle yazarken ölçülen zamanlaması kullanılır.
     */
    fun autoTiming(): KeySender.Timing {
        val learned = learnedTiming
        return if (_manualWorked.value == true && _autoWorked.value != true && learned != null) learned
        else KeySender.DEFAULT_TIMING
    }

    // ---- Favoriler / geçmiş ----

    fun toggleFavorite(id: String) {
        val next = _favorites.value.toMutableSet().apply { if (!add(id)) remove(id) }
        _favorites.value = next
        writeList(KEY_FAVORITES, next.toList())
    }

    fun addRecent(id: String) {
        val next = (listOf(id) + _recents.value.filter { it != id }).take(MAX_RECENTS)
        _recents.value = next
        writeList(KEY_RECENTS, next)
    }

    fun clearRecents() {
        _recents.value = emptyList()
        writeList(KEY_RECENTS, emptyList())
    }

    private fun readList(key: String): List<String> =
        prefs.getString(key, "").orEmpty().split(',').filter { it.isNotBlank() }

    private fun writeList(key: String, list: List<String>) {
        prefs.edit().putString(key, list.joinToString(",")).apply()
    }

    private fun readTri(key: String): Boolean? =
        if (prefs.contains(key)) prefs.getBoolean(key, false) else null

    private fun writeTri(key: String, v: Boolean) {
        prefs.edit().putBoolean(key, v).apply()
    }

    private fun readPending(): PendingCheck? {
        val raw = prefs.getString(KEY_PENDING, null) ?: return null
        val parts = raw.split('|')
        val m = SendMethod.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: return null
        return PendingCheck(parts[0], m)
    }

    companion object {
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_RECENTS = "recents"
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_VERIFIED = "verified_codes"
        private const val KEY_PENDING = "pending_check"
        private const val KEY_AUTO_WORKED = "auto_worked"
        private const val KEY_MANUAL_WORKED = "manual_worked"
        private const val KEY_INPUT_TEST = "input_test_passed"
        private const val KEY_HOLD = "learned_hold"
        private const val KEY_GAP = "learned_gap"
        private const val MAX_RECENTS = 15

        @Volatile
        private var instance: UserPrefs? = null

        fun get(context: Context): UserPrefs =
            instance ?: synchronized(this) {
                instance ?: UserPrefs(context).also { instance = it }
            }
    }
}
