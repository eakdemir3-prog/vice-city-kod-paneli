package com.eavisionlabs.vckodpaneli.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Favoriler ve son kullanılanlar. Ana uygulama ile klavye servisi aynı süreçte
 * çalıştığı için tek bir örnek ikisini de anında günceller.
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

    /** Harfler arası bekleme (ms). Bazı cihazlarda oyun hızlı tuşları kaçırabilir. */
    var keyDelayMs: Long
        get() = prefs.getLong(KEY_DELAY, 45L)
        set(value) = prefs.edit().putLong(KEY_DELAY, value.coerceIn(10L, 250L)).apply()

    private val _sendMode = MutableStateFlow(prefs.getInt(KEY_MODE, 0).coerceIn(0, SEND_MODE_COUNT - 1))
    /** Gönderim yöntemi: 0..3 (KeySender.Mode sırası). */
    val sendMode: StateFlow<Int> = _sendMode.asStateFlow()

    fun setSendMode(mode: Int) {
        val m = ((mode % SEND_MODE_COUNT) + SEND_MODE_COUNT) % SEND_MODE_COUNT
        _sendMode.value = m
        prefs.edit().putInt(KEY_MODE, m).apply()
    }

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

    companion object {
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_RECENTS = "recents"
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_DELAY = "key_delay_ms"
        private const val KEY_MODE = "send_mode_v2"
        const val SEND_MODE_COUNT = 4
        private const val MAX_RECENTS = 15

        @Volatile
        private var instance: UserPrefs? = null

        fun get(context: Context): UserPrefs =
            instance ?: synchronized(this) {
                instance ?: UserPrefs(context).also { instance = it }
            }
    }
}
