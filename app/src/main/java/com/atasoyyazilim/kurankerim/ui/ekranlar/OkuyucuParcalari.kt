package com.atasoyyazilim.kurankerim.ui.ekranlar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.KuranSure
import com.atasoyyazilim.kurankerim.data.MealKaynagi
import com.atasoyyazilim.kurankerim.data.OkumaGorunumu
import com.atasoyyazilim.kurankerim.data.SureAdlari
import com.atasoyyazilim.kurankerim.ses.Hafiz
import com.atasoyyazilim.kurankerim.ses.MealSesKurallari
import com.atasoyyazilim.kurankerim.ses.MealSesPaketi
import com.atasoyyazilim.kurankerim.ui.bilesenler.*
import com.atasoyyazilim.kurankerim.ui.theme.*
import kotlin.math.roundToInt

@Composable
internal fun IkonDugme(ikon: ImageVector, aciklama: String, renk: Color, boyut: Dp = 44.dp, ikonBoyut: Dp = 20.dp, tikla: () -> Unit) {
    Box(Modifier.size(boyut).clip(CircleShape).clickable(role = Role.Button, onClick = tikla).semantics { contentDescription = aciklama },
        contentAlignment = Alignment.Center) {
        Icon(ikon, null, tint = renk, modifier = Modifier.size(ikonBoyut))
    }
}

/** Okuyucu.dc.html başlığı: geri, sûre adı + sayfa/cüz/hizb, ara, gece/gündüz, Aa. */
@Composable
internal fun OkuyucuBaslik(baslik: String, alt: String, r: OkuyucuRenkleri, geri: () -> Unit, ara: () -> Unit,
                           temaDegistir: () -> Unit, ayarlar: () -> Unit, basligaDokun: () -> Unit, basligaAciklama: String) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IkonDugme(Simge.Geri, stringResource(R.string.mushaf_geri), r.ikon, ikonBoyut = 22.dp, tikla = geri)
        Column(Modifier.weight(1f).heightIn(min = 44.dp).clickable(role = Role.Button, onClick = basligaDokun)
            .semantics { contentDescription = basligaAciklama }, verticalArrangement = Arrangement.Center) {
            Text(baslik, fontFamily = Manrope, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = r.baslik, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(alt, fontFamily = Manrope, fontSize = 11.5.sp, color = r.ikincil, maxLines = 1)
        }
        IkonDugme(Simge.Ara, stringResource(R.string.ok_ara), r.ikon, tikla = ara)
        IkonDugme(if (r.gece) Simge.Gunes else Simge.Ay, stringResource(if (r.gece) R.string.ok_gunduz else R.string.ok_gece), r.ikon, tikla = temaDegistir)
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = ayarlar)
            .semantics { contentDescription = "Okuma ayarları" }, contentAlignment = Alignment.Center) {
            Text("Aa", fontFamily = Manrope, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = r.ikon)
        }
    }
}

/** Okuyucu.dc.html yüzen koyu oynatıcı: hâfız, ilerleme, tekrar, oynat/duraklat, sonraki. */
@Composable
internal fun MiniOynatici(r: OkuyucuRenkleri, ad: String, sag: String, oran: Float, caliyor: Boolean, tekrar: Boolean,
                          oynatDuraklat: () -> Unit, tekrarla: () -> Unit, sonraki: () -> Unit, modifier: Modifier = Modifier) {
    val sekil = RoundedCornerShape(22.dp)
    Row(modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
        .shadow(if (r.gece) 0.dp else 14.dp, sekil, ambientColor = Renk.Murekkep, spotColor = Renk.Murekkep)
        .clip(sekil).background(r.oynatici)
        .then(if (r.oynaticiKenar != null) Modifier.border(1.dp, r.oynaticiKenar, sekil) else Modifier)
        .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!r.gece) Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Renk.ZumrutDerin)
            .border(1.dp, Renk.TezhipAltin, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Text("ع", fontFamily = MushafYazi, fontSize = 20.sp, color = Renk.TezhipAltinAcik)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(ad, Modifier.weight(1f, fill = false), fontFamily = Manrope, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                    color = r.oynaticiMetin, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(8.dp))
                Text(sag, fontFamily = Manrope, fontSize = 12.sp, color = r.oynaticiIkincil, maxLines = 1)
            }
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(r.ilerlemeZemin)) {
                Box(Modifier.fillMaxWidth(oran.coerceIn(0f, 1f)).fillMaxHeight().background(Renk.TezhipAltinAcik, RoundedCornerShape(2.dp)))
            }
        }
        IkonDugme(Simge.Tekrar, stringResource(if (tekrar) R.string.ok_tekrar_acik else R.string.ok_tekrar),
            if (tekrar) Renk.TezhipAltinAcik else r.oynaticiIkincil, boyut = 40.dp, ikonBoyut = 18.dp, tikla = tekrarla)
        Box(Modifier.size(46.dp).clip(CircleShape).background(Renk.TezhipAltinAcik)
            .clickable(role = Role.Button, onClick = oynatDuraklat)
            .semantics { contentDescription = if (caliyor) "Duraklat" else "Oynat" }, contentAlignment = Alignment.Center) {
            Icon(if (caliyor) Simge.Duraklat else Simge.Oynat, null, tint = r.dugmeIcon, modifier = Modifier.size(18.dp))
        }
        IkonDugme(Simge.Sonraki, stringResource(R.string.sonraki_ayet), Renk.TezhipAltinAcik, boyut = 40.dp, ikonBoyut = 18.dp, tikla = sonraki)
    }
}

/** Âyet + meal satırı (Okuyucu.dc.html). Arapça kelimeler dokunulabilir; Kur'an metni değiştirilmez. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AyetBlok(r: OkuyucuRenkleri, gorunum: OkumaGorunumu, sure: Int, no: Int, kelimeler: List<String>, meal: String?, grup: IntRange?,
                      boyut: Int, aktif: Boolean, okunuyor: Int, caliyor: Boolean, yerImli: Boolean, seciliKelime: Int?,
                      sec: () -> Unit, kelime: (Int) -> Unit, yerImi: () -> Unit, kopyala: () -> Unit, paylas: () -> Unit) {
    val sekil = RoundedCornerShape(16.dp)
    val ayirici = r.ayirici
    Column(Modifier.fillMaxWidth()
        .padding(horizontal = if (aktif) 8.dp else 16.dp, vertical = if (aktif) 6.dp else 0.dp)
        .then(if (aktif) Modifier.clip(sekil).background(r.aktifZemin)
            .then(if (r.aktifKenar != null) Modifier.border(1.dp, r.aktifKenar, sekil) else Modifier) else Modifier)
        .clickable(role = Role.Button, onClick = sec)
        .then(if (!aktif) Modifier.drawBehind {
            drawLine(ayirici, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx())
        } else Modifier)
        .padding(start = if (aktif) 14.dp else 6.dp, end = if (aktif) 14.dp else 6.dp, top = if (aktif) 14.dp else 16.dp, bottom = if (aktif) 12.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (gorunum != OkumaGorunumu.MEAL) {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(0.dp), verticalArrangement = Arrangement.Center) {
                    kelimeler.forEachIndexed { j, k ->
                        val secili = seciliKelime == j
                        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (secili) Renk.KelimeSecili else Color.Transparent)
                            .clickable(role = Role.Button) { kelime(j) }.padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
                            Text(k, style = TextStyle(fontFamily = MushafYazi, fontSize = (boyut + 3).sp, lineHeight = ((boyut + 3) * 1.85f).sp,
                                textDirection = TextDirection.Rtl, color = if (secili) Renk.Murekkep else r.arapca))
                        }
                    }
                    Box(Modifier.heightIn(min = ((boyut + 3) * 1.85f).dp.coerceAtMost(64.dp)).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.semantics { contentDescription = "$no. âyetin sonu" }) { AyetNumarasi(no, aktif, r) }
                    }
                }
            }
        }
        if (meal != null) {
            val m = if (gorunum == OkumaGorunumu.MEAL) 17f else 15.5f
            val birlikte = grup != null && grup.first != grup.last
            if (birlikte && no != grup!!.last) {
                Text(stringResource(R.string.ok_meal_birlikte, grup.last), fontFamily = Lora, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontSize = 13.5.sp, color = r.ikincil)
            } else Text(buildAnnotatedString {
                withStyle(SpanStyle(fontFamily = Manrope, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = r.numara)) {
                    append(if (birlikte) "${grup!!.first}–${grup.last}  " else "$no  ")
                }
                append(meal)
            }, fontFamily = Lora, fontSize = m.sp, lineHeight = (m * 1.6f).sp, color = r.meal)
        }
        if (aktif) Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (okunuyor > 0) {
                SesDalgasi(r.okunuyor, caliyor)
                Text(stringResource(if (okunuyor == 2) R.string.ok_meal_okunuyor else R.string.ok_okunuyor), Modifier.weight(1f),
                    fontFamily = Manrope, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = r.okunuyor)
            } else Spacer(Modifier.weight(1f))
            IkonDugme(if (yerImli) Simge.YerImiDolu else Simge.YerImi, stringResource(if (yerImli) R.string.ok_yer_imi_kayitli else R.string.ok_yer_imi),
                if (yerImli) Renk.TezhipAltin else r.ikincil, boyut = 40.dp, ikonBoyut = 17.dp, tikla = yerImi)
            IkonDugme(Simge.Kopyala, stringResource(R.string.ok_kopyala), r.ikincil, boyut = 40.dp, ikonBoyut = 17.dp, tikla = kopyala)
            IkonDugme(Simge.Paylas, stringResource(R.string.ok_paylas), r.ikincil, boyut = 40.dp, ikonBoyut = 17.dp, tikla = paylas)
        }
    }
}

/** MushafSayfa.dc.html alt sayfası: seçili âyetin meali, dinleme ve kelime kelime. */
@Composable
internal fun AyetAltSayfasi(r: OkuyucuRenkleri, no: Int, baslik: String, mealAdi: String, meal: String?,
                            kapat: () -> Unit, degistir: () -> Unit, ayetiDinle: () -> Unit, mealiDinle: () -> Unit,
                            kelimeKelime: () -> Unit, modifier: Modifier = Modifier) {
    val sekil = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    Column(modifier.fillMaxWidth().shadow(18.dp, sekil, ambientColor = Renk.Murekkep, spotColor = Renk.Murekkep).clip(sekil)
        .background(r.sayfa).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(width = 64.dp, height = 20.dp).clickable(role = Role.Button, onClick = kapat)
            .semantics { contentDescription = "Kapat" }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(40.dp, 4.dp).background(r.tutamac, RoundedCornerShape(2.dp)))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(34.dp).border(1.5.dp, Renk.TezhipAltin, CircleShape), contentAlignment = Alignment.Center) {
                Text(no.toString(), fontFamily = Manrope, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = r.numara)
            }
            Column(Modifier.weight(1f)) {
                Text(baslik, fontFamily = Manrope, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = r.baslik)
                Text(mealAdi, fontFamily = Manrope, fontSize = 11.5.sp, color = r.ikincil)
            }
            Box(Modifier.heightIn(min = 32.dp).clip(RoundedCornerShape(16.dp)).background(r.dugmeAcik)
                .clickable(role = Role.Button, onClick = degistir).padding(horizontal = 12.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.ok_degistir), fontFamily = Manrope, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = r.dugmeAcikMetin)
            }
        }
        Text(meal ?: stringResource(R.string.ok_meal_yuklenemedi), Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
            fontFamily = Lora, fontSize = 17.sp, lineHeight = 27.sp, color = r.meal)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(if (r.gece) Renk.TezhipAltinAcik else Renk.Murekkep)
                .clickable(role = Role.Button, onClick = ayetiDinle), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Simge.Oynat, null, tint = if (r.gece) Renk.GeceZemin else Renk.TezhipAltinAcik, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ok_ayeti_dinle), fontFamily = Manrope, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                    color = if (r.gece) Renk.GeceZemin else Renk.Fildisi)
            }
            Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(r.dugmeAcik)
                .clickable(role = Role.Button, onClick = mealiDinle), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.ok_meali_dinle), fontFamily = Manrope, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = r.baslik)
            }
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(r.dugmeAcik)
                .clickable(role = Role.Button, onClick = kelimeKelime).semantics { contentDescription = "Kelime kelime" }, contentAlignment = Alignment.Center) {
                Text("ح", fontFamily = MushafYazi, fontSize = 20.sp, color = r.baslik)
            }
        }
    }
}

@Composable
internal fun BolumBasligi(id: Int, r: OkuyucuRenkleri) {
    Text(stringResource(id), fontFamily = Manrope, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp, color = r.sayfaUst)
}

/** Meal ses paketi durumu ve eylemleri (okuma ayarları ve Ayarlar ekranı ortak). */
@Composable
internal fun MealSesPaketSatiri(r: OkuyucuRenkleri, iceAktar: (() -> Unit)? = null) {
    val c = LocalContext.current
    val durum by MealSesPaketi.durum.collectAsState()
    LaunchedEffect(Unit) { MealSesPaketi.yenile(c) }
    var silOnay by remember { mutableStateOf(false) }
    if (silOnay) AlertDialog(onDismissRequest = { silOnay = false }, text = { Text(stringResource(R.string.meal_ses_sil_onay)) },
        confirmButton = { TextButton(onClick = { silOnay = false; MealSesPaketi.sil(c) }) { Text(stringResource(R.string.meal_ses_sil)) } },
        dismissButton = { TextButton(onClick = { silOnay = false }) { Text(stringResource(R.string.kapat)) } })
    val d = durum
    val metin = when (d) {
        MealSesPaketi.Durum.Kontrol -> stringResource(R.string.meal_ses_kontrol)
        is MealSesPaketi.Durum.Yok -> d.boyut?.let { stringResource(R.string.meal_ses_durum_yok_boyut, MealSesKurallari.mb(it)) } ?: stringResource(R.string.meal_ses_durum_yok)
        is MealSesPaketi.Durum.Indiriliyor -> stringResource(R.string.meal_ses_indiriliyor, MealSesKurallari.mb(d.indirilen), MealSesKurallari.mb(d.toplam))
        is MealSesPaketi.Durum.Dogrulaniyor -> stringResource(R.string.meal_ses_dogrulaniyor, (d.oran * 100).roundToInt())
        is MealSesPaketi.Durum.Kurulu -> stringResource(R.string.meal_ses_kurulu, d.adet, MealSesKurallari.mb(d.boyut))
        is MealSesPaketi.Durum.Hata -> stringResource(when (d.neden) {
            MealSesPaketi.Neden.AG -> R.string.meal_ses_hata_ag
            MealSesPaketi.Neden.YER -> R.string.meal_ses_hata_yer
            MealSesPaketi.Neden.DOGRULAMA -> R.string.meal_ses_hata_dogrulama
            MealSesPaketi.Neden.YAYIN_YOK -> R.string.meal_ses_hata_yayin
            MealSesPaketi.Neden.DOSYA -> R.string.meal_ses_hata_dosya
        })
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(metin, fontFamily = Manrope, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = r.ikincil)
        if (d is MealSesPaketi.Durum.Indiriliyor) LinearProgressIndicator(progress = { if (d.toplam > 0) d.indirilen.toFloat() / d.toplam else 0f },
            modifier = Modifier.fillMaxWidth(), color = Renk.TezhipAltin, trackColor = r.kartKenar)
        if (d is MealSesPaketi.Durum.Dogrulaniyor) LinearProgressIndicator(progress = { d.oran }, modifier = Modifier.fillMaxWidth(),
            color = Renk.TezhipAltin, trackColor = r.kartKenar)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (d) {
                is MealSesPaketi.Durum.Indiriliyor, is MealSesPaketi.Durum.Dogrulaniyor ->
                    KucukDugme(stringResource(R.string.meal_ses_iptal), r, false) { MealSesPaketi.iptal() }
                is MealSesPaketi.Durum.Kurulu -> KucukDugme(stringResource(R.string.meal_ses_sil), r, false) { silOnay = true }
                MealSesPaketi.Durum.Kontrol -> {}
                else -> {
                    val boyut = (d as? MealSesPaketi.Durum.Yok)?.boyut ?: (d as? MealSesPaketi.Durum.Hata)?.boyut
                    KucukDugme(boyut?.let { stringResource(R.string.meal_ses_indir_boyut, MealSesKurallari.mb(it)) } ?: stringResource(R.string.meal_ses_indir), r, true) { MealSesPaketi.indir(c) }
                    if (iceAktar != null) KucukDugme(stringResource(R.string.meal_ses_ice_aktar), r, false, iceAktar)
                }
            }
        }
    }
}

@Composable
internal fun KucukDugme(metin: String, r: OkuyucuRenkleri, birincil: Boolean, tikla: () -> Unit) {
    Box(Modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(18.dp))
        .background(if (birincil) (if (r.gece) Renk.TezhipAltinAcik else Renk.Murekkep) else r.dugmeAcik)
        .clickable(role = Role.Button, onClick = tikla).padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(metin, fontFamily = Manrope, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            color = if (birincil) (if (r.gece) Renk.GeceZemin else Renk.Fildisi) else r.dugmeAcikMetin)
    }
}

/** OkumaAyar.dc.html: görünüm, yazı boyutu (besmele önizleme), meal, hâfız ve meal seslendirmesi. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OkumaAyarSayfasi(r: OkuyucuRenkleri, besmele: String?, gorunum: OkumaGorunumu, boyut: Int, meal: MealKaynagi,
                              hafiz: Hafiz, mealSesli: Boolean, kapat: () -> Unit, gorunumSec: (OkumaGorunumu) -> Unit,
                              boyutSec: (Int) -> Unit, mealSec: (MealKaynagi) -> Unit, hafizSec: (Hafiz) -> Unit, mealSesliSec: (Boolean) -> Unit) {
    val durum = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var surukle by remember { mutableStateOf<Float?>(null) }
    val gorunen = surukle?.roundToInt() ?: boyut
    ModalBottomSheet(onDismissRequest = kapat, sheetState = durum, containerColor = r.sayfa,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), scrimColor = Renk.PerdeGolge.copy(alpha = .6f),
        dragHandle = { Box(Modifier.padding(top = 10.dp).size(40.dp, 4.dp).background(r.tutamac, RoundedCornerShape(2.dp))) }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.ok_ayarlar), fontFamily = Manrope, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = r.baslik)
                KucukDugme(stringResource(R.string.ok_bitti), r, true, kapat)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BolumBasligi(R.string.ok_gorunum, r)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(r.segment).padding(4.dp).selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(OkumaGorunumu.MUSHAF to R.string.ok_mushaf, OkumaGorunumu.AYET_MEAL to R.string.ok_ayet_meal, OkumaGorunumu.MEAL to R.string.ok_sadece_meal).forEach { (g, ad) ->
                        val secili = g == gorunum
                        Box(Modifier.weight(1f).height(40.dp).then(if (secili) Modifier.shadow(1.dp, RoundedCornerShape(11.dp)) else Modifier)
                            .clip(RoundedCornerShape(11.dp)).background(if (secili) r.sayfa else Color.Transparent)
                            .selectable(secili, role = Role.Tab) { gorunumSec(g) }, contentAlignment = Alignment.Center) {
                            Text(stringResource(ad), fontFamily = Manrope, fontSize = 13.sp, fontWeight = if (secili) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (secili) r.baslik else r.ikincil, maxLines = 1)
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BolumBasligi(R.string.ok_yazi_boyutu, r)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(r.kart).border(1.dp, r.kartKenar, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (besmele != null) Text(besmele, Modifier.fillMaxWidth(), style = TextStyle(fontFamily = MushafYazi, fontSize = (gorunen + 2).sp,
                        lineHeight = ((gorunen + 2) * 1.6f).sp, textAlign = TextAlign.Center, textDirection = TextDirection.Rtl, color = r.arapca))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("A", fontFamily = Manrope, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = r.ikincil)
                        Slider(value = gorunen.toFloat(), onValueChange = { surukle = it }, onValueChangeFinished = {
                            boyutSec(gorunen); surukle = null
                        }, valueRange = 22f..40f, steps = 17, modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = Renk.TezhipAltin, activeTrackColor = Renk.TezhipAltin, inactiveTrackColor = r.kartKenar,
                                activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent))
                        Text("A", fontFamily = Manrope, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = r.ikincil)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BolumBasligi(R.string.ok_meal, r)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(r.kart).border(1.dp, r.kartKenar, RoundedCornerShape(16.dp)).selectableGroup()) {
                    MealKaynagi.entries.forEachIndexed { i, m ->
                        val secili = m == meal
                        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).selectable(secili, enabled = m.hazir, role = Role.RadioButton) { mealSec(m) }
                            .then(if (i < MealKaynagi.entries.lastIndex) Modifier.drawBehind {
                                drawLine(r.kartAyirici, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                            } else Modifier).padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(mealAdi(m)), fontFamily = Manrope, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                    color = if (m.hazir) r.arapca else r.ikincil)
                                Text(stringResource(mealAlt(m)), fontFamily = Manrope, fontSize = 11.5.sp, color = r.ikincil)
                            }
                            if (secili) Box(Modifier.size(20.dp).clip(CircleShape).background(Renk.ZumrutDerin), contentAlignment = Alignment.Center) {
                                Icon(Simge.Onay, null, tint = Renk.Fildisi, modifier = Modifier.size(16.dp))
                            } else Box(Modifier.size(20.dp).border(1.5.dp, r.radyo, CircleShape))
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BolumBasligi(R.string.ok_hafiz, r)
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Hafiz.entries.forEach { h ->
                        val secili = h == hafiz
                        val sekil = RoundedCornerShape(14.dp)
                        Column(Modifier.weight(1f).height(64.dp).clip(sekil).background(if (secili) (if (r.gece) Renk.TezhipAltinAcik else Renk.Murekkep) else r.kart)
                            .then(if (!secili) Modifier.border(1.dp, r.kartKenar, sekil) else Modifier)
                            .selectable(secili, role = Role.RadioButton) { hafizSec(h) },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(h.kisaAd, fontFamily = Manrope, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                                color = if (secili) (if (r.gece) Renk.GeceZemin else Renk.Fildisi) else r.arapca)
                            Text(stringResource(if (h.mucevved) R.string.hafiz_mucevved else R.string.hafiz_murattal), fontFamily = Manrope, fontSize = 11.sp,
                                color = if (secili) (if (r.gece) Renk.GeceKart else Renk.SisYesil) else r.ikincil)
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BolumBasligi(R.string.ok_meal_ses, r)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(r.kart).border(1.dp, r.kartKenar, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.ok_ayet_meal_sesli), fontFamily = Manrope, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = r.arapca)
                            Text(stringResource(R.string.ok_ayet_meal_sesli_alt), fontFamily = Manrope, fontSize = 11.5.sp, color = r.ikincil)
                        }
                        Switch(checked = mealSesli, onCheckedChange = mealSesliSec, colors = SwitchDefaults.colors(checkedTrackColor = Renk.ZumrutDerin))
                    }
                    MealSesPaketSatiri(r)
                }
            }
        }
    }
}

internal fun mealAdi(m: MealKaynagi) = when (m) { MealKaynagi.DIYANET -> R.string.meal_diyanet; MealKaynagi.ELMALILI -> R.string.meal_elmalili; MealKaynagi.BILMEN -> R.string.meal_bilmen }
internal fun mealAlt(m: MealKaynagi) = when (m) { MealKaynagi.DIYANET -> R.string.meal_diyanet_alt; MealKaynagi.ELMALILI -> R.string.meal_elmalili_alt; MealKaynagi.BILMEN -> R.string.meal_bilmen_alt }

/** Sûre listesi ve "2:255" biçiminde doğrudan âyete gitme. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SureAraSayfasi(r: OkuyucuRenkleri, sureler: List<KuranSure>, kapat: () -> Unit, git: (Int, Int) -> Unit) {
    var sorgu by remember { mutableStateOf("") }
    val durum = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dogrudan = remember(sorgu) {
        Regex("\\s*([0-9]{1,3})\\s*[:.]\\s*([0-9]{1,3})\\s*").matchEntire(sorgu)?.let { m ->
            val s = m.groupValues[1].toInt(); val a = m.groupValues[2].toInt()
            sureler.getOrNull(s - 1)?.takeIf { a in 1..it.ayetSayisi }?.let { s to a }
        }
    }
    val liste = remember(sorgu) {
        val q = SureAdlari.sade(sorgu)
        if (q.isEmpty()) sureler else sureler.filter { s ->
            s.no.toString() == q || SureAdlari.sade(SureAdlari.ad(s.no)).contains(q) || SureAdlari.sade(s.latinAd).contains(q)
        }
    }
    ModalBottomSheet(onDismissRequest = kapat, sheetState = durum, containerColor = r.sayfa,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp).size(40.dp, 4.dp).background(r.tutamac, RoundedCornerShape(2.dp))) }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.85f).padding(horizontal = 16.dp)) {
            OutlinedTextField(sorgu, { sorgu = it.take(40) }, Modifier.fillMaxWidth().padding(top = 12.dp),
                placeholder = { Text(stringResource(R.string.ok_sure_ara_ipucu), fontFamily = Manrope) }, singleLine = true,
                leadingIcon = { Icon(Simge.Ara, null, tint = r.ikincil, modifier = Modifier.size(20.dp)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Renk.TezhipAltin, unfocusedBorderColor = r.kartKenar,
                    focusedTextColor = r.arapca, unfocusedTextColor = r.arapca, cursorColor = Renk.TezhipAltin))
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                if (dogrudan != null) item {
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button) { git(dogrudan.first, dogrudan.second) }
                        .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.ok_ayet_baslik, SureAdlari.ad(dogrudan.first), dogrudan.second), fontFamily = Manrope,
                            fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = r.okunuyor)
                    }
                }
                items(liste, key = { it.no }) { s ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).clickable(role = Role.Button) { git(s.no, 1) }
                        .drawBehind { drawLine(r.kartAyirici, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                        .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AyetNumarasi(s.no, false, r, 34.dp)
                        Column(Modifier.weight(1f)) {
                            Text(SureAdlari.ad(s.no), fontFamily = Manrope, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = r.baslik)
                            Text(stringResource(R.string.ok_sure_satir, stringResource(if (s.tur == "Meccan") R.string.mushaf_mekki else R.string.mushaf_medeni), s.ayetSayisi),
                                fontFamily = Manrope, fontSize = 12.sp, color = r.ikincil)
                        }
                        Text(s.arapcaAd, style = TextStyle(fontFamily = MushafYazi, fontSize = 20.sp, color = r.besmele, textDirection = TextDirection.Rtl))
                    }
                }
            }
        }
    }
}
