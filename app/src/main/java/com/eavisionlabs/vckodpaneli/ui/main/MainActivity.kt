package com.eavisionlabs.vckodpaneli.ui.main

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.eavisionlabs.vckodpaneli.ui.theme.Mono
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.eavisionlabs.vckodpaneli.data.Catalog
import com.eavisionlabs.vckodpaneli.data.CatalogRepository
import com.eavisionlabs.vckodpaneli.data.UserPrefs
import com.eavisionlabs.vckodpaneli.overlay.FloatingButtonService
import com.eavisionlabs.vckodpaneli.ui.components.NeonButton
import com.eavisionlabs.vckodpaneli.ui.theme.VC
import com.eavisionlabs.vckodpaneli.ui.theme.VCIcons
import com.eavisionlabs.vckodpaneli.ui.theme.VCTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        KeyTestLog.onKey(event) || super.dispatchKeyEvent(event)

    override fun onResume() {
        super.onResume()
        FloatingButtonService.setBubbleVisible(false)
    }

    override fun onPause() {
        FloatingButtonService.setBubbleVisible(true)
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = UserPrefs.get(this)
        val catalog = CatalogRepository.get(this)
        setContent {
            VCTheme {
                Box(Modifier.fillMaxSize().background(VC.Navy).safeDrawingPadding()) {
                    App(prefs, catalog)
                }
            }
        }
    }
}

@Composable
private fun App(prefs: UserPrefs, catalog: Catalog) {
    val ctx = LocalContext.current
    var showSetup by rememberSaveable { mutableStateOf(!prefs.onboardingDone) }
    var status by remember { mutableStateOf(SetupStatus.read(ctx)) }
    var showKeyTest by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { status = SetupStatus.read(ctx) }
    // Klavye seçici bir iletişim kutusu olduğu için onResume tetiklenmez; durumu periyodik yenile.
    LaunchedEffect(showSetup) {
        while (showSetup) {
            delay(1000)
            status = SetupStatus.read(ctx)
        }
    }

    if (showKeyTest) {
        BackHandler { showKeyTest = false }
        KeyTestScreen(prefs = prefs, onBack = { showKeyTest = false })
    } else if (showSetup) {
        BackHandler(enabled = prefs.onboardingDone) { showSetup = false }
        SetupScreen(
            status = status,
            onRefresh = { status = SetupStatus.read(ctx) },
            onDone = {
                prefs.onboardingDone = true
                showSetup = false
            },
        )
    } else {
        MainScreen(
            catalog = catalog,
            prefs = prefs,
            status = status,
            onOpenSetup = { showSetup = true },
            onOpenKeyTest = { showKeyTest = true },
        )
    }
}

@Composable
private fun SetupScreen(status: SetupStatus, onRefresh: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onRefresh() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Kurulum", color = VC.Cyan, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp)
        Text(
            "Vice City'de hile panelinin açılması için bu uygulamanın klavyesini etkinleştirip seçmen gerekir. " +
                "Uygulama internet izni istemez; klavye yalnızca seçtiğin hile kodunu gönderir.",
            color = VC.Muted, fontSize = 15.sp,
        )
        if (!status.gameInstalled) {
            InfoCard("GTA Vice City (com.rockstargames.gtavc) bu cihazda bulunamadı. Panel yine kurulabilir; oyunu yükleyince kullan.")
        }

        StepCard(
            number = 1, title = "Klavyeyi etkinleştir", done = status.keyboardEnabled,
            text = "Açılan ayarlarda \"VC Kod Paneli (Klavye)\" anahtarını aç. Android her üçüncü taraf klavye için " +
                "\"yazdıklarını toplayabilir\" uyarısı gösterir; bu uygulama yazılanları kaydetmez ve internete bağlanmaz.",
            action = "Klavye Ayarlarını Aç",
        ) { ctx.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }

        KeyboardSelectStep(status, onRefresh)

        StepCard(
            number = 3, title = "Oyun üstü düğmeye izin ver", done = status.overlayAllowed,
            text = "Oyunda paneli açan küçük VC düğmesi için \"Diğer uygulamaların üzerinde göster\" iznini aç. " +
                "Düğme odak almaz; oyun kontrolün sende kalır.",
            action = "İzin Ver",
        ) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
            )
        }

        if (Build.VERSION.SDK_INT >= 33) {
            StepCard(
                number = 4, title = "Bildirim izni", done = status.notificationsAllowed,
                text = "Düğme çalışırken kalıcı bir bildirim görünür. Bildirimdeki \"Paneli Aç\" yedek yoldur.",
                action = "Bildirime İzin Ver",
            ) { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }

        StepCard(
            number = if (Build.VERSION.SDK_INT >= 33) 5 else 4,
            title = "Oyun üstü düğmeyi başlat", done = status.bubbleRunning,
            text = "Düğmeyi başlat, sonra Vice City'yi aç. Ekranın sol üstündeki VC düğmesine dokununca panel açılır. " +
                "Düğmeyi sürükleyerek taşıyabilirsin.",
            action = if (status.bubbleRunning) "Düğmeyi Durdur" else "Düğmeyi Başlat",
            enabled = status.overlayAllowed,
        ) {
            if (status.bubbleRunning) FloatingButtonService.stop(ctx) else FloatingButtonService.start(ctx)
            onRefresh()
        }

        InfoCard(
            "Oyunda kullanım: Vice City'yi aç → kayıtlı oyuna gir → VC düğmesine dokun → listeden hileyi seç → " +
                "\"Hileyi Çalıştır\". Panel kapanır ve \"Kod gönderildi\" yazar. Etkiyi oyunda kendin kontrol et; " +
                "oyun doğru kodda ekranda hile mesajı gösterir."
        )

        NeonButton(
            text = if (status.coreReady) "Kataloğa Geç" else "Şimdilik Atla, Kataloğu Aç",
            onClick = {
                if (!status.coreReady) {
                    Toast.makeText(ctx, "Klavye seçilmeden oyunda panel açılmaz. Kodu kopyalayıp elle girebilirsin.", Toast.LENGTH_LONG).show()
                }
                onDone()
            },
            icon = VCIcons.Chevron,
            modifier = Modifier.fillMaxWidth(),
            height = 56.dp,
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun KeyboardSelectStep(status: SetupStatus, onRefresh: () -> Unit) {
    val ctx = LocalContext.current
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var test by remember { mutableStateOf("") }
    var askPicker by remember { mutableStateOf(0) }

    // Bazı telefonlarda (Xiaomi/HyperOS vb.) seçici yalnızca bir yazı alanı odaktayken açılır.
    LaunchedEffect(askPicker) {
        if (askPicker == 0) return@LaunchedEffect
        focus.requestFocus()
        keyboard?.show()
        delay(450)
        ctx.getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        delay(1500)
        onRefresh()
    }

    val shape = RoundedCornerShape(16.dp)
    val done = status.keyboardSelected
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(VC.Surface)
            .border(1.dp, if (done) VC.Green.copy(alpha = 0.7f) else VC.Stroke, shape)
            .padding(16.dp),
    ) {
        StepHeader(2, "Klavyeyi seç", done)
        Spacer(Modifier.height(8.dp))
        Text(
            if (done) {
                "Seçili. Test et: aşağıdaki alana dokun, hile paneli açılmalı. ASPIRINE'i seçip \"Hileyi Çalıştır\"a bas; alanda \"aspirine\" yazmalı."
            } else {
                "\"Klavye Seç\"e bas, açılan listede \"VC Kod Paneli\"ni işaretle.\n\n" +
                    "Liste açılmazsa: aşağıdaki test alanına dokun, klavye açılınca ekranın altındaki ⌨ klavye " +
                    "simgesine (ya da klavyedeki 🌐 tuşuna basılı tut) dokunup \"VC Kod Paneli\"ni seç."
            },
            color = VC.Muted, fontSize = 14.sp,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = test,
            onValueChange = { test = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            singleLine = true,
            label = { Text("Test alanı", color = VC.Muted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VC.Cyan,
                unfocusedBorderColor = VC.Stroke,
                focusedTextColor = VC.Cyan,
                unfocusedTextColor = VC.Cyan,
                cursorColor = VC.Pink,
            ),
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Mono, fontSize = 16.sp),
        )
        Spacer(Modifier.height(12.dp))
        NeonButton(
            text = if (done) "Başka Klavyeye Geç" else "Klavye Seç",
            onClick = { askPicker++ },
            enabled = status.keyboardEnabled,
            primary = !done,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!status.keyboardEnabled) {
            Text("Önce 1. adımı tamamla.", color = VC.Amber, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun StepHeader(number: Int, title: String, done: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(50))
                .background(if (done) VC.Green else VC.Surface2),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                androidx.compose.material3.Icon(VCIcons.Check, null, tint = VC.NavyDeep, modifier = Modifier.size(20.dp))
            } else {
                Text("$number", color = VC.Cyan, fontWeight = FontWeight.ExtraBold)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = VC.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(if (done) "Tamam" else "Bekliyor", color = if (done) VC.Green else VC.Amber, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StepCard(
    number: Int,
    title: String,
    done: Boolean,
    text: String,
    action: String,
    enabled: Boolean = true,
    onAction: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(VC.Surface)
            .border(1.dp, if (done) VC.Green.copy(alpha = 0.7f) else VC.Stroke, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (done) VC.Green else VC.Surface2),
                contentAlignment = Alignment.Center,
            ) {
                if (done) {
                    androidx.compose.material3.Icon(VCIcons.Check, null, tint = VC.NavyDeep, modifier = Modifier.size(20.dp))
                } else {
                    Text("$number", color = VC.Cyan, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = VC.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(if (done) "Tamam" else "Bekliyor", color = if (done) VC.Green else VC.Amber, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(text, color = VC.Muted, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        NeonButton(
            text = action,
            onClick = onAction,
            enabled = enabled,
            primary = !done,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun InfoCard(text: String) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(VC.CyanDim.copy(alpha = 0.25f))
            .border(1.dp, VC.Cyan.copy(alpha = 0.45f), shape)
            .padding(14.dp),
    ) {
        androidx.compose.material3.Icon(VCIcons.Info, null, tint = VC.Cyan, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = VC.Text, fontSize = 14.sp)
    }
}
