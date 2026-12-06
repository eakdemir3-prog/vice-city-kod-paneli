package com.eavisionlabs.vckodpaneli.ime

import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.eavisionlabs.vckodpaneli.data.Catalog
import com.eavisionlabs.vckodpaneli.data.CatalogRepository
import com.eavisionlabs.vckodpaneli.data.SendMethod
import com.eavisionlabs.vckodpaneli.data.UserPrefs
import com.eavisionlabs.vckodpaneli.ui.panel.CheatPanel
import com.eavisionlabs.vckodpaneli.ui.theme.VCTheme
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Panelin klavye servisi tarafından tutulan durumu. */
class PanelState {
    var connected by mutableStateOf(false)
    var targetPackage by mutableStateOf<String?>(null)
    var sending by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var selectedId by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    var category by mutableStateOf<String?>(null)
    var miniKeyboard by mutableStateOf(false)
    /** Harf Klavyesi: her basış aynı tuş işleviyle oyuna anında gider. */
    var manual by mutableStateOf(false)
    var typed by mutableStateOf("")

    fun resetForNewSession() {
        selectedId = null
        query = ""
        category = null // varsayılan sekme: Tümü
        miniKeyboard = false
        error = null
        sending = false
        typed = ""
    }
}

/**
 * Özel klavye. Klavye açıldığında normal tuşlar yerine
 * "Hangi hileyi çalıştırmak istiyorsun?" panelini gösterir.
 *
 * Tuşların gittiği yer: [currentInputConnection]. Vice City'de metin kutusu olmadığı için
 * bu, Android'in odaktaki oyun penceresine verdiği yedek bağlantıdır; gönderilen tuş
 * olayları o pencereye iletilir. Panelin arama kutusu kendi iç klavyesini kullanır ve
 * odağı değiştirmez; bu yüzden bağlantı yalnızca Android onStartInput/onFinishInput/
 * onBindInput/onUnbindInput çağırdığında değişir. Her değişim [connGen] sayacını artırır
 * ve günlüğe yazılır; gönderim sırasında sayaç değişirse gönderim durur.
 */
class CheatKeyboardService : InputMethodService(),
    LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    val state = PanelState()
    private val scope = MainScope()

    lateinit var catalog: Catalog
        private set
    lateinit var prefs: UserPrefs
        private set

    /** Giriş bağlantısı her başladığında/bittiğinde artar. */
    private var connGen = 0

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        catalog = CatalogRepository.get(this)
        prefs = UserPrefs.get(this)
        ImeBridge.attach(this)
        SendLog.d("Klavye servisi başladı")
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@CheatKeyboardService)
            setViewTreeViewModelStoreOwner(this@CheatKeyboardService)
            setViewTreeSavedStateRegistryOwner(this@CheatKeyboardService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                VCTheme {
                    CheatPanel(
                        state = state,
                        catalog = catalog,
                        prefs = prefs,
                        onRun = ::runSelected,
                        onCancel = ::cancelPanel,
                        onSwitchKeyboard = ::switchKeyboard,
                        onManualKey = ::manualKey,
                    )
                }
            }
        }
    }

    /** Yatay ekranda tam ekran metin kutusu (extract view) açılmasın. */
    override fun onEvaluateFullscreenMode(): Boolean = false

    // ---- Bağlantı izleme ----

    override fun onBindInput() {
        super.onBindInput()
        connectionChanged("onBindInput", currentInputEditorInfo)
    }

    override fun onUnbindInput() {
        super.onUnbindInput()
        connectionChanged("onUnbindInput", null)
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        connectionChanged("onStartInput(restarting=$restarting)", attribute)
    }

    override fun onFinishInput() {
        super.onFinishInput()
        connectionChanged("onFinishInput", null)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!restarting) state.resetForNewSession()
        SendLog.d("Panel açıldı: hedef=${info?.packageName} bağlantı=${if (currentInputConnection != null) "var" else "YOK"} gen=$connGen")
        refreshState(info)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        SendLog.d("Panel kapandı (finishingInput=$finishingInput) gen=$connGen")
    }

    private fun connectionChanged(why: String, info: EditorInfo?) {
        connGen++
        SendLog.d(
            "Bağlantı değişti: $why gen=$connGen hedef=${info?.packageName ?: currentInputEditorInfo?.packageName} " +
                "inputType=${info?.inputType} bağlantı=${if (currentInputConnection != null) "var" else "YOK"}"
        )
        refreshState(info ?: currentInputEditorInfo)
    }

    private fun refreshState(info: EditorInfo?) {
        state.connected = currentInputConnection != null
        state.targetPackage = info?.packageName ?: currentInputEditorInfo?.packageName
        if (state.connected && state.error?.startsWith(NO_CONN_PREFIX) == true) state.error = null
    }

    /** O an geçerli bağlantıyı ve sürüm numarasını sabitler; değişirse null döner. */
    private fun connectionGuard(): (() -> InputConnection?)? {
        val ic = currentInputConnection ?: return null
        val gen = connGen
        return {
            val now = currentInputConnection
            if (now != null && now === ic && connGen == gen) now else null
        }
    }

    // ---- Panel açma/kapama ----

    /** Oyun üstündeki düğme, bildirim ya da Giriş Testi'nden çağrılır. */
    fun showPanel(manual: Boolean = false): ImeBridge.OpenResult {
        if (currentInputConnection == null) {
            refreshState(null)
            SendLog.d("Panel açılamadı: giriş bağlantısı yok")
            return ImeBridge.OpenResult.NoConnection
        }
        state.manual = manual
        requestShowSelf(0)
        return ImeBridge.OpenResult.Requested
    }

    private fun cancelPanel() {
        if (state.sending) return
        requestHideSelf(0)
    }

    private fun switchKeyboard() {
        if (!switchToNextInputMethod(false)) switchToPreviousInputMethod()
    }

    // ---- Ortak gönderim ----

    /**
     * Otomatik gönderim (panel ve Giriş Testi aynı işlevi kullanır).
     * Sonuç yalnızca Android'in olayları kabul edip etmediğini söyler.
     */
    suspend fun deliver(code: String, source: String): KeySender.Result {
        val info = currentInputEditorInfo
        val guard = connectionGuard()
        val timing = prefs.autoTiming()
        SendLog.d(
            "Gönderim başladı: $code kaynak=$source hedef=${info?.packageName} inputType=${info?.inputType} " +
                "bağlantı=${if (guard != null) "var" else "YOK"} gen=$connGen zamanlama=$timing"
        )
        if (guard == null) return KeySender.Result.Failed(0, code.length, "Etkin giriş bağlantısı yok.")
        val r = KeySender.sendCode(code, timing, source, guard)
        SendLog.d(
            when (r) {
                is KeySender.Result.Delivered -> "Gönderim bitti: $code — Android ${r.events}/${code.length * 2} olayı kabul etti. Oyunun işleyip işlemediği ayrıca kontrol edilmeli."
                is KeySender.Result.Failed -> "Gönderim DURDU: $code ${r.sentChars}/${r.total} harf — ${r.reason}"
            }
        )
        return r
    }

    private fun runSelected() {
        if (state.sending) return
        val cheat = state.selectedId?.let { catalog.cheat(it) } ?: return
        state.sending = true
        state.error = null
        scope.launch {
            // Panel gönderim boyunca açık kalır (Harf Klavyesi ile aynı koşul), bittikten sonra kapanır.
            val result = deliver(cheat.code, "Panel")
            state.sending = false
            when (result) {
                is KeySender.Result.Delivered -> {
                    prefs.addRecent(cheat.id)
                    prefs.setPending(cheat.code, SendMethod.OTOMATIK)
                    requestHideSelf(0)
                    Toast.makeText(
                        applicationContext,
                        "Kod gönderildi: ${cheat.code}\nAndroid ${result.events} tuş olayını kabul etti. Oyunda etkiyi kontrol et.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
                is KeySender.Result.Failed -> {
                    refreshState(currentInputEditorInfo)
                    state.error = if (result.sentChars == 0) {
                        "Kod gönderilemedi: ${result.reason}"
                    } else {
                        "Gönderim yarıda kesildi (${result.sentChars}/${result.total} harf): ${result.reason} Kod oyuna tam ulaşmadı."
                    }
                }
            }
        }
    }

    // ---- Harf Klavyesi ----

    private class Press(val ch: Char, val down: Long, var up: Long = 0)
    private val presses = ArrayList<Press>()
    private val openPress = HashMap<Char, Press>()

    /**
     * Harf Klavyesi: tuşa basıldığı an BAS, parmak kalktığı an BIRAK gider —
     * otomatik gönderimle aynı [KeySender.emit] işleviyle.
     */
    private fun manualKey(ch: Char, down: Boolean) {
        val key = KeySender.keyFor(ch) ?: return
        val ic = currentInputConnection
        if (ic == null) {
            refreshState(null)
            state.error = "$NO_CONN_PREFIX Oyuna dönüp ekrana bir kez dokun, sonra paneli yeniden aç."
            SendLog.d("[Harf Klavyesi] ${key.char} gönderilemedi: bağlantı yok")
            return
        }
        val now = SystemClock.uptimeMillis()
        if (down) {
            val p = Press(key.char, now)
            openPress[key.char] = p
            if (KeySender.emit(ic, key, KeyEvent.ACTION_DOWN, now, now, "Harf Klavyesi")) {
                state.typed = (state.typed + key.char).takeLast(40)
                presses.add(p)
                while (presses.size > 40) presses.removeAt(0)
            } else {
                state.error = "Android '${key.char}' basışını reddetti."
            }
        } else {
            val p = openPress.remove(key.char)
            val downTime = p?.down ?: now
            KeySender.emit(ic, key, KeyEvent.ACTION_UP, downTime, now, "Harf Klavyesi")
            p?.up = now
            onManualKeyReleased()
        }
    }

    /** Elle tam bir kod yazıldıysa: sonucu sorulacak gönderim olarak kaydet ve zamanlamayı ölç. */
    private fun onManualKeyReleased() {
        val typed = state.typed
        val code = catalog.cheats.map { it.code }.filter { typed.endsWith(it) }.maxByOrNull { it.length } ?: return
        val last = presses.takeLast(code.length)
        if (last.size < code.length || last.any { it.up == 0L }) return
        val holds = last.map { it.up - it.down }
        val gaps = last.zipWithNext { a, b -> b.down - a.up }.filter { it >= 0 }
        val timing = KeySender.Timing(
            holdMs = holds.average().toLong().coerceIn(40, 600),
            gapMs = (if (gaps.isEmpty()) 160.0 else gaps.average()).toLong().coerceIn(40, 800),
        )
        prefs.learnedTiming = timing
        prefs.setPending(code, SendMethod.HARF_KLAVYESI)
        catalog.cheats.firstOrNull { it.code == code }?.let { prefs.addRecent(it.id) }
        SendLog.d("[Harf Klavyesi] Tam kod yazıldı: $code — ölçülen zamanlama $timing")
    }

    override fun onDestroy() {
        ImeBridge.detach(this)
        scope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    companion object {
        const val NO_CONN_PREFIX = "Giriş bağlantısı yok."
    }
}
