package com.eavisionlabs.vckodpaneli.ime

import java.lang.ref.WeakReference

/**
 * Oyun üstündeki kısayol düğmesi ve bildirim, aynı süreçte çalışan klavye
 * servisine bu köprü üzerinden ulaşır.
 */
object ImeBridge {
    @Volatile
    private var ref: WeakReference<CheatKeyboardService>? = null

    fun attach(service: CheatKeyboardService) {
        ref = WeakReference(service)
    }

    fun detach(service: CheatKeyboardService) {
        if (ref?.get() === service) ref = null
    }

    fun service(): CheatKeyboardService? = ref?.get()

    sealed interface OpenResult {
        data object Requested : OpenResult
        data object KeyboardNotActive : OpenResult
        data object NoConnection : OpenResult
    }

    fun openPanel(manual: Boolean = false): OpenResult {
        val s = service() ?: return OpenResult.KeyboardNotActive
        return s.showPanel(manual)
    }
}
