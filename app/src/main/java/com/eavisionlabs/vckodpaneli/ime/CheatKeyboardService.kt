package com.eavisionlabs.vckodpaneli.ime

import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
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

    fun resetForNewSession() {
        selectedId = null
        query = ""
        category = null // varsayılan sekme: Tümü
        miniKeyboard = false
        error = null
        sending = false
    }
}

/**
 * Özel klavye. Klavye açıldığında normal tuşlar yerine
 * "Hangi hileyi çalıştırmak istiyorsun?" panelini gösterir.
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
    private val mainHandler = Handler(Looper.getMainLooper())

    lateinit var catalog: Catalog
        private set
    lateinit var prefs: UserPrefs
        private set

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
                    )
                }
            }
        }
    }

    /** Yatay ekranda tam ekran metin kutusu (extract view) açılmasın. */
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        refreshConnection(attribute)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!restarting) state.resetForNewSession()
        refreshConnection(info)
    }

    override fun onFinishInput() {
        super.onFinishInput()
        refreshConnection(null)
    }

    override fun onBindInput() {
        super.onBindInput()
        refreshConnection(currentInputEditorInfo)
    }

    override fun onUnbindInput() {
        super.onUnbindInput()
        refreshConnection(null)
    }

    private fun refreshConnection(info: EditorInfo?) {
        state.connected = currentInputConnection != null
        state.targetPackage = info?.packageName
        if (state.connected && state.error?.startsWith(NO_CONN_PREFIX) == true) state.error = null
    }

    /** Oyun üstündeki düğme ya da bildirimden çağrılır. */
    fun showPanel(): ImeBridge.OpenResult {
        if (currentInputConnection == null) {
            refreshConnection(null)
            return ImeBridge.OpenResult.NoConnection
        }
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

    private fun runSelected() {
        if (state.sending) return
        val cheat = state.selectedId?.let { catalog.cheat(it) } ?: return
        val mode = KeySender.Mode.of(prefs.sendMode.value)
        if (mode == KeySender.Mode.SHIZUKU) {
            runViaShizuku(cheat.id, cheat.code)
            return
        }
        val ic = currentInputConnection
        if (ic == null) {
            state.connected = false
            state.error = "$NO_CONN_PREFIX Oyuna dönüp ekrana bir kez dokun, sonra paneli yeniden aç."
            return
        }
        state.sending = true
        state.error = null
        scope.launch {
            val result = KeySender.send(cheat.code, prefs.keyDelayMs, mode) { currentInputConnection }
            state.sending = false
            when (result) {
                is KeySender.Result.Sent -> {
                    prefs.addRecent(cheat.id)
                    requestHideSelf(0)
                    mainHandler.post {
                        Toast.makeText(
                            applicationContext,
                            "Kod gönderildi: ${cheat.code} (${mode.label})\nOyunda hile mesajı çıkmadıysa paneldeki yöntemi değiştir.",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
                is KeySender.Result.Failed -> {
                    state.connected = currentInputConnection != null
                    state.error = if (result.sentChars == 0) {
                        "$NO_CONN_PREFIX ${result.reason} Kod gönderilmedi."
                    } else {
                        "Gönderim yarıda kaldı (${result.sentChars}/${cheat.code.length} harf). ${result.reason} " +
                            "Kod oyuna tam ulaşmadı; tekrar dene."
                    }
                }
            }
        }
    }

    /**
     * Yöntem 5: panel kapanır, oyun odakta kalır; tuşlar Shizuku üzerinden sistem
     * girişi olarak (fiziksel klavye gibi) odaktaki pencereye, yani oyuna gönderilir.
     */
    private fun runViaShizuku(id: String, code: String) {
        val st = ShizukuSender.state()
        if (st != ShizukuSender.State.READY) {
            state.error = "Yöntem 5 hazır değil: ${st.message} Uygulamada Tuş Testi ekranından kur."
            return
        }
        state.sending = true
        state.error = null
        scope.launch {
            requestHideSelf(0)
            kotlinx.coroutines.delay(400) // panel kapanıp oyun girişe dönsün
            val r = ShizukuSender.typeText(code, prefs.keyDelayMs)
            state.sending = false
            if (r.isSuccess) {
                prefs.addRecent(id)
                Toast.makeText(applicationContext, "Kod gönderildi: $code (Yöntem 5)", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    applicationContext,
                    "Yöntem 5 gönderemedi: ${r.exceptionOrNull()?.message ?: "bilinmeyen hata"}",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    /** Metin kutusu olmayan (oyun gibi) hedeflerde inputType NULL olur; bilgi amaçlı. */
    fun isRawKeyTarget(): Boolean =
        (currentInputEditorInfo?.inputType ?: InputType.TYPE_NULL) == InputType.TYPE_NULL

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
