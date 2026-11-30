package com.atasoyyazilim.kurankerim.ui.ekranlar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.*
import com.atasoyyazilim.kurankerim.ui.bilesenler.AltSekmeCubugu
import com.atasoyyazilim.kurankerim.ui.bilesenler.Simge
import com.atasoyyazilim.kurankerim.ui.bilesenler.cizgiSimge
import com.atasoyyazilim.kurankerim.ui.nav.Ekran
import com.atasoyyazilim.kurankerim.ui.theme.*
import com.atasoyyazilim.kurankerim.vakit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val tr = Locale("tr", "TR")

private data class Kisayol(val ekran: Ekran, val etiket: Int, val ikon: ImageVector?, val hat: String? = null)
private val kisayollar = listOf(
    Kisayol(Ekran.KIBLE, R.string.ana_kible, cizgiSimge("kible", "M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18z", "M12 3v3M12 18v3M3 12h3M18 12h3M14.5 9.5L12 14l-2.5.5L12 10z", kalinlik = 1.7f)),
    Kisayol(Ekran.ZIKIRMATIK, R.string.ana_zikirmatik, cizgiSimge("zikir", "M12 3.5a8.5 8.5 0 1 1 0 17a8.5 8.5 0 1 1 0-17z", "M12 8a4 4 0 1 1 0 8a4 4 0 1 1 0-8z", kalinlik = 1.7f)),
    Kisayol(Ekran.ESMA, R.string.ana_esma, null, "الله"),
    Kisayol(Ekran.DUALAR, R.string.ana_dualar, cizgiSimge("dua", "M8 21v-7l-3-3 3-2 4 3 4-3 3 2-3 3v7", "M12 12V4", kalinlik = 1.7f))
)
private val digerleri = listOf(
    Kisayol(Ekran.HATIM, R.string.ana_hatim, cizgiSimge("hatim", "M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3z", "M9 11l2 2 4-4", kalinlik = 1.7f)),
    Kisayol(Ekran.HADIS, R.string.ana_hadis, cizgiSimge("hadis", "M7 4h10a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H7", "M7 4a2 2 0 0 0-2 2v1h4V6a2 2 0 0 0-2-2z", "M11 10h5M11 14h5", kalinlik = 1.7f)),
    Kisayol(Ekran.NAMAZ, R.string.ana_namaz, cizgiSimge("namaz", "M5 21V12a7 7 0 0 1 14 0v9", "M12 5V2M2 21h20", "M9.5 21v-4a2.5 2.5 0 0 1 5 0v4", kalinlik = 1.7f)),
    Kisayol(Ekran.ELIFBA, R.string.ana_elifba, null, "ا ب"),
    Kisayol(Ekran.KAZA, R.string.ana_kaza, cizgiSimge("kaza", "M10 6h10M10 12h10M10 18h10", "M4 6l1 1 2-2M4 12l1 1 2-2M4 18l1 1 2-2", kalinlik = 1.7f)),
    Kisayol(Ekran.AYARLAR, R.string.ana_ayarlar, cizgiSimge("ayarlar", "M4 6h9M17 6h3M4 12h3M11 12h9M4 18h11M19 18h1", "M15 4a2 2 0 1 1 0 4a2 2 0 1 1 0-4z", "M9 10a2 2 0 1 1 0 4a2 2 0 1 1 0-4z", "M17 16a2 2 0 1 1 0 4a2 2 0 1 1 0-4z", kalinlik = 1.7f))
)

private data class GununAyeti(val sure: Int, val ayet: Int, val arapca: String, val meal: String?)
private data class AnaVeri(val mushaf: MushafVerisi?, val gunun: GununAyeti?)

/** AnaSayfa.dc.html — tüm değerler cihazdan: hicri tarih, konum, vakitler, kaldığın yer, günün âyeti. */
@Composable
fun AnaSayfaEkrani(git: (Ekran) -> Unit) {
    val c = LocalContext.current
    val r = LocalTemaRenkleri.current
    val o = okuyucuRenkleri()
    val depo = remember(c) { KaldigimYer(c.applicationContext) }
    val konum by depo.mushaf.collectAsState(initial = MushafKonumu())
    val hatim by depo.hatim.collectAsState(initial = HatimDurumu())
    val mealKaynagi by depo.meal.collectAsState(initial = MealKaynagi.VARSAYILAN)
    val simdi by produceState(Instant.now()) { while (true) { value = Instant.now(); delay(1000) } }
    val bolge = ZoneId.systemDefault()
    val anlik = simdi.atZone(bolge)
    val tarih = anlik.toLocalDate()
    val veri by produceState(AnaVeri(null, null), c, tarih, mealKaynagi) {
        value = withContext(Dispatchers.IO) {
            val d = IcerikDeposu(c.applicationContext)
            val m = d.mushaf()
            val liste = d.ezanSonrasiAyetler().flatMap { a -> a.ayetler.map { a.sure to it } }.filter { (s, a) -> m?.ayet(s, a) != null }
            val g = liste.takeIf { it.isNotEmpty() }?.get(Math.floorMod(tarih.toEpochDay(), liste.size.toLong()).toInt())?.let { (s, a) ->
                GununAyeti(s, a, m!!.ayet(s, a)!!.arapca, MealDeposu.oku(c, mealKaynagi)?.meal(s, a))
            }
            AnaVeri(m, g)
        }
    }
    val vakitRev by VakitAyarlari.degisim.collectAsState()
    val sehir = remember(vakitRev) { VakitAyarlari.konum(c) }
    val gecikme = VakitAyarlari.sabahEzaniGecikmeDk(c)
    val vakitler = remember(tarih, sehir, vakitRev) { VakitHesaplayici.gunluk(c, sehir.enlem, sehir.boylam, tarih) }
    val ezanlar = remember(tarih, sehir, gecikme, vakitRev) {
        (vakitler.toList() + VakitHesaplayici.gunluk(c, sehir.enlem, sehir.boylam, tarih.plusDays(1)).toList())
            .filter { it.first != Vakit.GUNES }
            .map { (v, t) -> v to EzanZamanlayici.ezanZamani(c, v, t) }.sortedBy { it.second }
    }
    val sonraki = ezanlar.firstOrNull { it.second.isAfter(simdi) }
    val saniye = sonraki?.let { Duration.between(simdi, it.second).seconds.coerceAtLeast(0) }
    val saatFmt = remember { DateTimeFormatter.ofPattern("HH:mm", tr) }
    fun saat(z: Instant?) = z?.atZone(bolge)?.format(saatFmt) ?: "—"
    val vakitAdi = sonraki?.let { stringResource(if (it.first == Vakit.IMSAK) R.string.ana_sabah else it.first.adRes) } ?: "—"
    val geriSayim = saniye?.let { String.format(Locale.ROOT, "%02d:%02d:%02d", it / 3600, (it % 3600) / 60, it % 60) } ?: "--:--:--"
    val selam = stringResource(when (anlik.hour) { in 5..10 -> R.string.ana_selam_sabah; in 11..16 -> R.string.ana_selam_gun; in 17..20 -> R.string.ana_selam_aksam; else -> R.string.ana_selam_gece })
    val gunAdi = tarih.format(DateTimeFormatter.ofPattern("EEEE", tr)).replaceFirstChar { it.titlecase(tr) }
    val kart = if (r.gece) r.kart else Renk.Beyaz
    val kenar = if (r.gece) r.kenar else Renk.KumKenar

    Column(Modifier.fillMaxSize().background(if (r.gece) r.zemin else Renk.Fildisi)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // Koyu başlık: tarih, selam, konum, geri sayım, 6 vakit
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(Renk.Murekkep)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("$gunAdi · " + runCatching { HicriTakvim.metin(tarih) }.getOrDefault("—"), fontFamily = Manrope, fontSize = 12.sp, color = Renk.SisYesil, maxLines = 1)
                        Text(selam, fontFamily = Manrope, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Renk.Fildisi)
                    }
                    val sehirAciklama = stringResource(R.string.ana_konum_aciklama, sehir.ad)
                    Row(Modifier.heightIn(min = 34.dp).clip(RoundedCornerShape(17.dp)).border(1.dp, Renk.KonumKenar, RoundedCornerShape(17.dp))
                        .clickable(role = Role.Button) { git(Ekran.VAKITLER) }.semantics { contentDescription = sehirAciklama }
                        .padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Simge.Konum, null, tint = Renk.TezhipAltinAcik, modifier = Modifier.size(13.dp))
                        Text(sehir.ad, fontFamily = Manrope, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Renk.TezhipAltinAcik, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 140.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.ana_vaktine, vakitAdi.uppercase(tr)), fontFamily = Manrope, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp, color = Renk.TezhipAltinAcik)
                        Text(geriSayim, style = TextStyle(fontFamily = Manrope, fontSize = 44.sp, lineHeight = 46.sp, fontWeight = FontWeight.ExtraBold,
                            color = Renk.Fildisi, letterSpacing = (-0.9).sp, fontFeatureSettings = "tnum"), maxLines = 1)
                    }
                    Text(stringResource(R.string.ana_ezan_saat, saat(sonraki?.second)), Modifier.padding(bottom = 6.dp), fontFamily = Manrope, fontSize = 13.sp, color = Renk.SisYesil)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Vakit.entries.forEach { v ->
                        val vz = vakitler[v]
                        val aktif = sonraki?.first == v
                        val gecmis = !aktif && vz != null && vz.isBefore(simdi)
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (aktif) Renk.TezhipAltinAcik else Renk.Murekkep)
                            .padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(v.adRes), fontFamily = Manrope, fontSize = 10.5.sp, fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
                                color = if (aktif) Renk.Murekkep else if (gecmis) Renk.GeceIkincil else Renk.SisYesil, maxLines = 1)
                            Text(saat(vz), fontFamily = Manrope, fontSize = 13.sp, fontWeight = if (aktif) FontWeight.ExtraBold else FontWeight.Bold,
                                color = if (aktif) Renk.Murekkep else if (gecmis) Renk.GeceIkincil else Renk.Fildisi, maxLines = 1)
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Kaldığın yer
                val m = veri.mushaf
                val sureAdi = SureAdlari.ad(konum.sure)
                val cuz = m?.cuzNo(konum.sure, konum.ayet) ?: 1
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(kart).border(1.dp, kenar, RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button) { git(Ekran.MUSHAF) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(56.dp).semantics { contentDescription = "Hatim yüzde ${hatim.yuzde}" }, contentAlignment = Alignment.Center) {
                        val iz = if (r.gece) r.kenar else Renk.KumSegment
                        Canvas(Modifier.fillMaxSize()) {
                            val w = 5.dp.toPx(); val rr = 24.dp.toPx()
                            val tl = Offset(size.width / 2 - rr, size.height / 2 - rr)
                            drawArc(iz, 0f, 360f, false, tl, Size(rr * 2, rr * 2), style = Stroke(w))
                            drawArc(Renk.TezhipAltin, -90f, 360f * hatim.oran.coerceIn(0f, 1f), false, tl, Size(rr * 2, rr * 2), style = Stroke(w, cap = StrokeCap.Round))
                        }
                        Text("${hatim.yuzde}%", fontFamily = Manrope, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (r.gece) r.baslik else Renk.Murekkep)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.ana_kaldigin_yer), fontFamily = Manrope, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp,
                            color = if (r.gece) Renk.TezhipAltin else Renk.AltinYaziKoyu)
                        Text(stringResource(R.string.ana_kaldigin_ayet, sureAdi, konum.ayet), fontFamily = Manrope, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (r.gece) r.baslik else Renk.Murekkep, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.ana_kaldigin_alt, konum.sayfa, cuz, hatim.yuzde), fontFamily = Manrope, fontSize = 12.sp, color = if (r.gece) r.ikincil else Renk.Kul)
                    }
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Renk.Murekkep).semantics { contentDescription = "Okumaya devam et" }, contentAlignment = Alignment.Center) {
                        Icon(Simge.Oynat, null, tint = Renk.TezhipAltinAcik, modifier = Modifier.size(16.dp))
                    }
                }

                // Günün âyeti
                veri.gunun?.let { g ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (r.gece) Renk.GeceKart else Renk.AyetVurgu)
                        .clickable(role = Role.Button) { git(Ekran.MUSHAF) }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.ana_gunun_ayeti), fontFamily = Manrope, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp,
                                color = if (r.gece) Renk.TezhipAltin else Renk.AltinYaziKoyu)
                            Text(stringResource(R.string.ana_gunun_ayeti_yer, SureAdlari.ad(g.sure), g.ayet), fontFamily = Manrope, fontSize = 11.5.sp,
                                color = if (r.gece) Renk.TezhipAltin else Renk.AltinYaziKoyu)
                        }
                        Text(g.arapca, Modifier.fillMaxWidth(), style = TextStyle(fontFamily = MushafYazi, fontSize = 30.sp, lineHeight = 51.sp,
                            textAlign = TextAlign.Center, textDirection = TextDirection.Rtl, color = if (r.gece) Renk.Fildisi else Renk.Murekkep))
                        g.meal?.let {
                            Text(it, Modifier.fillMaxWidth(), fontFamily = Lora, fontStyle = FontStyle.Italic, fontSize = 15.5.sp, lineHeight = 24.sp,
                                textAlign = TextAlign.Center, color = if (r.gece) Renk.GeceMeal else Renk.MealMetin)
                        }
                    }
                }

                KisayolSatiri(kisayollar, kart, kenar, r, o, git)
                Text(stringResource(R.string.ana_diger), Modifier.padding(top = 4.dp), fontFamily = Manrope, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                    color = if (r.gece) r.baslik else Renk.Murekkep)
                digerleri.chunked(4).forEach { KisayolSatiri(it, kart, kenar, r, o, git) }
            }
        }
        AltSekmeCubugu(Ekran.ANA, git)
    }
}

@Composable
private fun KisayolSatiri(liste: List<Kisayol>, kart: androidx.compose.ui.graphics.Color, kenar: androidx.compose.ui.graphics.Color,
                          r: TemaRenkleri, o: OkuyucuRenkleri, git: (Ekran) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        liste.forEach { k ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { git(k.ekran) }.padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(kart).border(1.dp, kenar, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center) {
                    val renk = if (r.gece) Renk.TezhipAltinAcik else Renk.ZumrutDerin
                    if (k.ikon != null) Icon(k.ikon, null, tint = renk, modifier = Modifier.size(24.dp))
                    else Text(k.hat ?: "", fontFamily = if (k.ekran == Ekran.ESMA) MushafYazi else Amiri, fontSize = if (k.ekran == Ekran.ESMA) 24.sp else 19.sp, color = renk)
                }
                Text(stringResource(k.etiket), fontFamily = Manrope, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (r.gece) r.metin else Renk.ArapcaMetin,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        repeat(4 - liste.size) { Spacer(Modifier.weight(1f)) }
    }
}
