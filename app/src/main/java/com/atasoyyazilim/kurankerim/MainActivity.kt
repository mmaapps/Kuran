package com.atasoyyazilim.kurankerim

import android.os.Bundle
import android.content.Intent
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.atasoyyazilim.kurankerim.data.KaldigimYer
import com.atasoyyazilim.kurankerim.ui.theme.TemaSecimi
import com.atasoyyazilim.kurankerim.ses.EzanServisi
import com.atasoyyazilim.kurankerim.ses.TilavetServisi
import com.atasoyyazilim.kurankerim.vakit.KonumIzleme
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.atasoyyazilim.kurankerim.ui.nav.GezinmeGrafigi
import com.atasoyyazilim.kurankerim.guncelleme.GuncellemeKontrolu
import com.atasoyyazilim.kurankerim.ui.theme.KuranTema

class MainActivity : ComponentActivity() {
    private val ezanAcIstegi=mutableLongStateOf(0L)
    private val tilavetAcIstegi=mutableLongStateOf(0L)
    override fun onNewIntent(intent:Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if(intent.action==EzanServisi.EYLEM_AC)ezanAcIstegi.longValue++
        if(intent.action==TilavetServisi.EYLEM_AC)tilavetAcIstegi.longValue++
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Kenardan kenara çizim: içerik WindowInsets ile kamera deliği ve gezinme tuşlarından korunur.
        enableEdgeToEdge()
        if(intent.action==EzanServisi.EYLEM_AC)ezanAcIstegi.longValue++
        if(intent.action==TilavetServisi.EYLEM_AC)tilavetAcIstegi.longValue++
        setContent {
            val depo=remember{KaldigimYer(applicationContext)}
            val tema by depo.tema.collectAsState(initial=TemaSecimi.OTOMATIK)
            KuranTema(secim=tema) {
                KonumIzleme()
                GuncellemeKontrolu { kontrol -> GezinmeGrafigi(guncellemeKontrol = kontrol, ezanAcIstegi=ezanAcIstegi.longValue, tilavetAcIstegi=tilavetAcIstegi.longValue) }
            }
        }
    }
}
