package com.eavisionlabs.vckodpaneli.ui.main

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import com.eavisionlabs.vckodpaneli.ime.CheatKeyboardService
import com.eavisionlabs.vckodpaneli.overlay.FloatingButtonService

data class SetupStatus(
    val keyboardEnabled: Boolean,
    val keyboardSelected: Boolean,
    val overlayAllowed: Boolean,
    val notificationsAllowed: Boolean,
    val bubbleRunning: Boolean,
    val gameInstalled: Boolean,
) {
    val coreReady: Boolean get() = keyboardEnabled && keyboardSelected

    companion object {
        const val GAME_PACKAGE = "com.rockstargames.gtavc"

        fun imeId(context: Context): String =
            ComponentName(context, CheatKeyboardService::class.java).flattenToShortString()

        fun read(context: Context): SetupStatus {
            val imm = context.getSystemService(InputMethodManager::class.java)
            val myComponent = ComponentName(context, CheatKeyboardService::class.java)
            val enabled = imm.enabledInputMethodList.any { it.component == myComponent }
            val current = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            val bySetting = current != null &&
                ComponentName.unflattenFromString(current) == myComponent
            val byImm = Build.VERSION.SDK_INT >= 34 &&
                imm.currentInputMethodInfo?.component == myComponent
            val selected = bySetting || byImm
            val notif = Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            val game = try {
                context.packageManager.getPackageInfo(GAME_PACKAGE, 0); true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
            return SetupStatus(
                keyboardEnabled = enabled,
                keyboardSelected = selected,
                overlayAllowed = Settings.canDrawOverlays(context),
                notificationsAllowed = notif,
                bubbleRunning = FloatingButtonService.running,
                gameInstalled = game,
            )
        }
    }
}
