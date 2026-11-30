package com.atasoyyazilim.kurankerim.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Okuyucu, Mushaf sayfası ve okuma ayarları; gündüz (Okuyucu.dc.html) ve gece (GeceOkuyucu.dc.html). */
data class OkuyucuRenkleri(
    val gece: Boolean,
    val zemin: Color,
    val baslik: Color,
    val ikon: Color,
    val ikincil: Color,
    val arapca: Color,
    val meal: Color,
    val numara: Color,
    val numaraAktif: Color,
    val numaraCerceve: Color,
    val numaraCerceveAktif: Color,
    val aktifZemin: Color,
    val aktifKenar: Color?,
    val ayirici: Color,
    val besmele: Color,
    val kartusZemin: Color,
    val kartusNoktali: Color,
    val kartusAlt: Color,
    val oynatici: Color,
    val oynaticiKenar: Color?,
    val oynaticiMetin: Color,
    val oynaticiIkincil: Color,
    val ilerlemeZemin: Color,
    val dugmeIcon: Color,
    val sayfaZemin: Color,
    val kagit: Color,
    val sayfaUst: Color,
    val seciliAyet: Color,
    val sayfa: Color,
    val tutamac: Color,
    val dugmeAcik: Color,
    val dugmeAcikMetin: Color,
    val segment: Color,
    val kart: Color,
    val kartKenar: Color,
    val kartAyirici: Color,
    val radyo: Color,
    val okunuyor: Color
)

val GunduzOkuyucu = OkuyucuRenkleri(
    gece = false, zemin = Renk.Fildisi, baslik = Renk.Murekkep, ikon = Renk.Murekkep, ikincil = Renk.Kul,
    arapca = Renk.ArapcaMetin, meal = Renk.MealMetin, numara = Renk.AltinYazi, numaraAktif = Renk.AltinYazi,
    numaraCerceve = Renk.TezhipAltin, numaraCerceveAktif = Renk.TezhipAltin, aktifZemin = Renk.AyetVurgu, aktifKenar = null,
    ayirici = Renk.KumKenar, besmele = Renk.ZumrutDerin, kartusZemin = Renk.Murekkep, kartusNoktali = Renk.TezhipAltinAcik,
    kartusAlt = Renk.SisYesil, oynatici = Renk.Murekkep, oynaticiKenar = null, oynaticiMetin = Renk.Fildisi,
    oynaticiIkincil = Renk.SisYesil, ilerlemeZemin = Renk.IlerlemeZemin, dugmeIcon = Renk.Murekkep,
    sayfaZemin = Renk.SayfaZemin, kagit = Renk.Fildisi, sayfaUst = Renk.AltinYaziKoyu, seciliAyet = Renk.SeciliAyet,
    sayfa = Renk.Fildisi, tutamac = Renk.KumTutamac, dugmeAcik = Renk.KumDugme, dugmeAcikMetin = Renk.AltinYaziKoyu,
    segment = Renk.KumSegment, kart = Renk.Beyaz, kartKenar = Renk.KumKenar, kartAyirici = Renk.KumAyirici,
    radyo = Renk.KumRadyo, okunuyor = Renk.ZumrutDerin
)

val GeceOkuyucu = OkuyucuRenkleri(
    gece = true, zemin = Renk.GeceZemin, baslik = Renk.Fildisi, ikon = Renk.TezhipAltinAcik, ikincil = Renk.GeceIkincil,
    arapca = Renk.Fildisi, meal = Renk.GeceMeal, numara = Renk.TezhipAltin, numaraAktif = Renk.TezhipAltinAcik,
    numaraCerceve = Renk.AltinYazi, numaraCerceveAktif = Renk.TezhipAltin, aktifZemin = Renk.GeceKart, aktifKenar = Renk.GeceKenar,
    ayirici = Renk.GeceAyirici, besmele = Renk.TezhipAltin, kartusZemin = Renk.GeceKart, kartusNoktali = Renk.AltinYazi,
    kartusAlt = Renk.GeceIkincil, oynatici = Renk.GeceKart, oynaticiKenar = Renk.GeceKenar, oynaticiMetin = Renk.Fildisi,
    oynaticiIkincil = Renk.GeceIkincil, ilerlemeZemin = Renk.GeceKenar, dugmeIcon = Renk.GeceZemin,
    sayfaZemin = Renk.GeceZemin, kagit = Renk.GeceKart, sayfaUst = Renk.TezhipAltin, seciliAyet = Renk.GeceKenar,
    sayfa = Renk.GeceKart, tutamac = Renk.GeceKenar, dugmeAcik = Renk.GeceZemin, dugmeAcikMetin = Renk.TezhipAltinAcik,
    segment = Renk.GeceZemin, kart = Renk.GeceZemin, kartKenar = Renk.GeceKenar, kartAyirici = Renk.GeceAyirici,
    radyo = Renk.GeceKenar, okunuyor = Renk.TezhipAltinAcik
)

@Composable
fun okuyucuRenkleri(): OkuyucuRenkleri = if (LocalTemaRenkleri.current.gece) GeceOkuyucu else GunduzOkuyucu
