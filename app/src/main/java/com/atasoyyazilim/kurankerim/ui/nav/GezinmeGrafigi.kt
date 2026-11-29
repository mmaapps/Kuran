package com.atasoyyazilim.kurankerim.ui.nav

import androidx.compose.runtime.*
import com.atasoyyazilim.kurankerim.ses.EzanServisi
import com.atasoyyazilim.kurankerim.ui.ekranlar.EzanAniEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.NamazEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.KibleEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.ZikirmatikEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.EsmaEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.ElifBaEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.DualarEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.HadisEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.IlmihalEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.HatimEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.KazaEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.AyarlarEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.HakkindaEkrani
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.atasoyyazilim.kurankerim.ui.ekranlar.TasarimBekleyenEkran
import com.atasoyyazilim.kurankerim.ui.ekranlar.AnaSayfaEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.MushafEkrani
import com.atasoyyazilim.kurankerim.ui.ekranlar.EzanVaktiEkrani

/**
 * Gezinme. Codex her ekranı yazdıkça ilgili satırdaki TasarimBekleyenEkran'ı gerçek ekranla değiştirir,
 * örn. `composable(Ekran.MUSHAF.rota) { MushafEkrani(...) }`.
 */
@Composable
fun GezinmeGrafigi(navController: NavHostController = rememberNavController(), guncellemeKontrol: () -> Unit = {}, ezanAcIstegi: Long = 0L, tilavetAcIstegi: Long = 0L) {
    val oynatma by EzanServisi.durum.collectAsState()
    LaunchedEffect(oynatma?.oturum, ezanAcIstegi) {
        if(oynatma!=null && navController.currentDestination?.route!=Ekran.EZAN_ANI.rota)
            navController.navigate(Ekran.EZAN_ANI.rota){launchSingleTop=true}
    }
    LaunchedEffect(tilavetAcIstegi){
        if(tilavetAcIstegi>0L&&oynatma==null&&navController.currentDestination?.route?.startsWith("mushaf")!=true)
            navController.navigate(Ekran.MUSHAF.rota){launchSingleTop=true}
    }
    NavHost(navController = navController, startDestination = Ekran.ANA.rota) {
        composable("mushaf/sayfa/{sayfa}",arguments=listOf(navArgument("sayfa"){type=NavType.IntType})){giris->
            MushafEkrani(geri={navController.popBackStack()},hedefSayfa=giris.arguments?.getInt("sayfa"))
        }
        Ekran.entries.forEach { ekran ->
            composable(ekran.rota) {
                if (ekran == Ekran.ANA) {
                    AnaSayfaEkrani(git = { hedef -> navController.navigate(hedef.rota) { launchSingleTop = true } })
                } else if (ekran == Ekran.MUSHAF) {
                    MushafEkrani(geri = { navController.popBackStack() })
                } else if (ekran == Ekran.VAKITLER) {
                    EzanVaktiEkrani(git = { hedef -> navController.navigate(hedef.rota) { launchSingleTop = true } })
                } else if(ekran == Ekran.EZAN_ANI) {
                    EzanAniEkrani(
                        kapat={navController.navigate(Ekran.ANA.rota){popUpTo(Ekran.ANA.rota){inclusive=false};launchSingleTop=true}},
                        susturSonrasi={navController.navigate(Ekran.VAKITLER.rota){popUpTo(Ekran.ANA.rota){inclusive=false};launchSingleTop=true}}
                    )
                } else if(ekran==Ekran.NAMAZ) {
                    NamazEkrani(geri={navController.popBackStack()},kaza={navController.navigate(Ekran.KAZA.rota){launchSingleTop=true}})
                } else if(ekran==Ekran.KIBLE) {
                    KibleEkrani(geri={navController.popBackStack()})
                } else if(ekran==Ekran.ZIKIRMATIK) {
                    ZikirmatikEkrani(geri={navController.popBackStack()})
                } else if(ekran==Ekran.ESMA) {
                    EsmaEkrani(geri={navController.popBackStack()})
                } else if(ekran==Ekran.ELIFBA) {
                    ElifBaEkrani(geri={navController.popBackStack()})
                } else if(ekran==Ekran.DUALAR) {
                    DualarEkrani(geri={navController.popBackStack()})
                } else if(ekran==Ekran.HADIS) {
                    HadisEkrani(git={hedef->navController.navigate(hedef.rota){launchSingleTop=true}})
                } else if(ekran==Ekran.ILMIHAL) {
                    IlmihalEkrani(geri={navController.popBackStack()},esma={navController.navigate(Ekran.ESMA.rota){launchSingleTop=true}})
                } else if(ekran==Ekran.HATIM) {
                    HatimEkrani(geri={navController.popBackStack()},ac={n->navController.navigate("mushaf/sayfa/$n"){launchSingleTop=true}})
                } else if(ekran==Ekran.KAZA) {
                    KazaEkrani(geri={navController.popBackStack()})
                } else if(ekran==Ekran.AYARLAR) {
                    AyarlarEkrani(git={hedef->navController.navigate(hedef.rota){launchSingleTop=true}},guncelleme=guncellemeKontrol)
                } else if(ekran==Ekran.HAKKINDA) {
                    HakkindaEkrani(geri={navController.popBackStack()})
                } else TasarimBekleyenEkran(
                    ekran = ekran,
                    guncellemeKontrol = guncellemeKontrol,
                    git = { hedef -> navController.navigate(hedef.rota) { launchSingleTop = true } },
                    geri = { navController.popBackStack() }
                )
            }
        }
    }
}
