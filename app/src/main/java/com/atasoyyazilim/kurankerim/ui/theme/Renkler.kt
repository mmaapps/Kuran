package com.atasoyyazilim.kurankerim.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Tasarımın renkleri — 02_TASARIM/TASARIM_KURALLARI.md §1 ile BİREBİR aynı.
 * Yeni renk eklenmez; ekranlarda Color(0x...) yazılmaz, buradan kullanılır.
 */
object Renk {
    val YesilKoyu = Color(0xFF0B2E26)
    val YesilMadalyon = Color(0xFF0F3D33)
    val Zumrut = Color(0xFF0F5C4A)
    val Altin = Color(0xFFD4AF5A)
    val AltinAcik = Color(0xFFE2C277)
    val AltinKoyu = Color(0xFFB8923A)
    val AltinMetin = Color(0xFF7A5C14)
    val Krem = Color(0xFFFBF6EA)
    val Kagit = Color(0xFFFFFBF0)
    val MushafIcCerceve = Color(0xFFD9C28A) // Mushaf.dc.html
    val MushafZemin = Color(0xFFEFE5CC)
    val Kenar = Color(0xFFEDE5D1)
    val Cizgi = Color(0xFFE7DFCB)
    val Ayirici = Color(0xFFF3EDDD)
    val Metin = Color(0xFF1B2421)
    val MetinIkincil = Color(0xFF5B6560)
    val KoyuMetin = Color(0xFFCFE0D8)
    val KoyuMetinSoluk = Color(0xFFA9C2B8)
    val VurguAcik = Color(0xFFF6EDD6)
    val YesilAcik = Color(0xFFE6F0EC)
    val KelimeSecili = Color(0xFFEBD592)
    val OkunanAyet = Color(0xFFF5E8C4)
    val Su = Color(0xFF8ED1E6)
    val Basari = Color(0xFF7FD6A8)
    // Namaz.dc.html: segment kontrolünün özgün zemin rengi.
    val SegmentZemin = Color(0xFFEFE6D0)
    // Mushaf.dc.html: kelime alt sayfasındaki özgün renkler.
    val KelimeTutamac = Color(0xFFE0D8C4)
    val KelimeKapatZemin = Color(0xFFF4EFE3)
    val VakitGecmis = Color(0xFFC9C2B0) // EzanVakti.dc.html
    val VakitZilKapali = Color(0xFFB5AE9C) // EzanVakti.dc.html
    val KabeSiyah = Color(0xFF111111) // Kible.dc.html
    val Beyaz = Color(0xFFFFFFFF)

    // Profesyonel set (Okuyucu/MushafSayfa/OkumaAyar/AnaSayfa/GeceOkuyucu.dc.html), kullanıcı onaylı yeni renkler.
    val Fildisi = Color(0xFFFCF8EE)
    val Murekkep = Color(0xFF0A2A22)
    val ZumrutDerin = Color(0xFF0F4D3E)
    val TezhipAltin = Color(0xFFC9A24A)
    val TezhipAltinAcik = Color(0xFFE6C980)
    val AyetVurgu = Color(0xFFF7EDD2)
    val GeceZemin = Color(0xFF06191A)
    val GeceKart = Color(0xFF0C2E28)
    val GeceKenar = Color(0xFF1E4A40)
    val GeceAyirici = Color(0xFF15332D)
    val GeceMeal = Color(0xFFC2D4CC)
    val GeceIkincil = Color(0xFF8FB0A4)
    val SisYesil = Color(0xFFB9CFC5)
    val Kul = Color(0xFF5E6662)
    val MealMetin = Color(0xFF2A302D)
    val ArapcaMetin = Color(0xFF1A1F1C)
    val AltinYazi = Color(0xFF8A6A1E)
    val AltinYaziKoyu = Color(0xFF6E5418)
    val KumKenar = Color(0xFFEAE1CB)
    val KumAyirici = Color(0xFFF1EADA)
    val KumTutamac = Color(0xFFDED4BC)
    val KumDugme = Color(0xFFF3ECDA)
    val KumSegment = Color(0xFFF0E8D4)
    val KumRadyo = Color(0xFFCFC5AE)
    val SayfaZemin = Color(0xFFEDE3C8)
    val SeciliAyet = Color(0xFFF1DE9E)
    val IlerlemeZemin = Color(0xFF1E5A4A)
    val KonumKenar = Color(0xFF2C5E50)
    val PerdeGolge = Color(0xFF3B4440)
}

/** Açık ve gece temasında değişen renkler (Ayarlar.dc.html). */
data class TemaRenkleri(
    val zemin: Color,
    val kart: Color,
    val kenar: Color,
    val metin: Color,
    val baslik: Color,
    val ikincil: Color,
    val altinMetin: Color,
    val kagit: Color,
    val aktif: Color,
    val gece: Boolean
)

val AcikRenkler = TemaRenkleri(
    zemin = Renk.Krem,
    kart = Renk.Beyaz,
    kenar = Renk.Kenar,
    metin = Renk.Metin,
    baslik = Renk.YesilKoyu,
    ikincil = Renk.MetinIkincil,
    altinMetin = Renk.AltinMetin,
    kagit = Renk.Kagit,
    aktif = Renk.Zumrut,
    gece = false
)

val GeceRenkleri = TemaRenkleri(
    zemin = Color(0xFF0E1A17),
    kart = Color(0xFF16261F),
    kenar = Color(0xFF24382F),
    metin = Color(0xFFE8EFEB),
    baslik = Color(0xFFFFFFFF),
    ikincil = Renk.KoyuMetinSoluk,
    altinMetin = Renk.Altin,
    kagit = Color(0xFF1C2E26),
    aktif = Renk.AltinAcik,
    gece = true
)
