package com.eavisionlabs.vckodpaneli.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eavisionlabs.vckodpaneli.data.UserPrefs
import com.eavisionlabs.vckodpaneli.ui.theme.VC

/** ASPIRINE için başarı ölçütü: can 75 iken gönderilince 100 olmalı. */
fun expectedEffect(code: String): String = when (code) {
    "ASPIRINE" -> "Can 100'e çıktı mı?"
    "PRECIOUSPROTECTION" -> "Zırh 100'e çıktı mı?"
    "THUGSTOOLS", "PROFESSIONALTOOLS", "NUTTERTOOLS" -> "Silahlar geldi mi?"
    else -> "Oyunda etkisi oldu mu?"
}

/**
 * Son gönderimin oyundaki sonucunu kullanıcıya sorar. Android'in tuşları kabul etmesi
 * ile oyunun hileyi işlemesi ayrı tutulur: "Oyunda test edildi" yalnızca burada
 * "Evet" denince verilir.
 */
@Composable
fun GameCheckCard(prefs: UserPrefs, compact: Boolean, modifier: Modifier = Modifier) {
    val pending by prefs.pendingCheck.collectAsState()
    val auto by prefs.autoWorked.collectAsState()
    val manual by prefs.manualWorked.collectAsState()
    val inputTest by prefs.inputTestPassed.collectAsState()
    val unverified = inputTest == true && auto == false && manual == false
    val p = pending

    if (p != null) {
        val shape = RoundedCornerShape(12.dp)
        Row(
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(VC.Cyan.copy(alpha = 0.10f))
                .border(1.dp, VC.Cyan.copy(alpha = 0.6f), shape)
                .padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Son gönderim: ${p.code} (${p.method.label})",
                    color = VC.Text, fontWeight = FontWeight.Bold, fontSize = if (compact) 13.sp else 15.sp, maxLines = 1,
                )
                Text(expectedEffect(p.code), color = VC.Cyan, fontSize = 12.sp, maxLines = 1)
            }
            NeonChip("Evet, çalıştı", false, compact = true) { prefs.answerPending(true) }
            Spacer(Modifier.width(6.dp))
            NeonChip("Hayır", false, compact = true) { prefs.answerPending(false) }
        }
    } else if (unverified) {
        val shape = RoundedCornerShape(12.dp)
        Column(
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(VC.Amber.copy(alpha = 0.12f))
                .border(1.dp, VC.Amber.copy(alpha = 0.7f), shape)
                .padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 10.dp),
        ) {
            Text(
                "Bu cihazda oyun içi giriş doğrulanamadı",
                color = VC.Amber, fontWeight = FontWeight.Bold, fontSize = if (compact) 13.sp else 15.sp,
            )
            Text(
                "Giriş Testi başarılı: telefon tuşları iletiyor. Ama oyun ne otomatik gönderime ne Harf Klavyesine tepki verdi.",
                color = VC.Text, fontSize = 12.sp, maxLines = if (compact) 1 else 3,
            )
        }
    }
}
