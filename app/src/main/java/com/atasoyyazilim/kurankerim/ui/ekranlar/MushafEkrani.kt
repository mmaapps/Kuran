package com.atasoyyazilim.kurankerim.ui.ekranlar

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.atasoyyazilim.kurankerim.R
import com.atasoyyazilim.kurankerim.data.*
import com.atasoyyazilim.kurankerim.ses.EzanServisi
import com.atasoyyazilim.kurankerim.ses.HarfSesi
import com.atasoyyazilim.kurankerim.ses.MealSesPaketi
import com.atasoyyazilim.kurankerim.ses.OynatmaModu
import com.atasoyyazilim.kurankerim.ses.TilavetKontrol
import com.atasoyyazilim.kurankerim.ses.TilavetKurallari
import com.atasoyyazilim.kurankerim.ui.bilesenler.*
import com.atasoyyazilim.kurankerim.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class Yuklenen(val veri: MushafVerisi?, val konum: MushafKonumu, val harfler: List<Harf>,
                            val gorunum: OkumaGorunumu, val boyut: Int, val meal: MealKaynagi)
private data class SeciliKelime(val sure: Int, val ayet: Int, val sira: Int, val metin: String)
private data class AyetKimlik(val sure: Int, val ayet: Int)
private val kelimeDeseni = Regex("\\S+")
private val trYerel = Locale("tr", "TR")

/** Liste görünümünün satırları: sûre kartuşu, besmele, âyet (genel indeks). */
private sealed interface Satir {
    data class Kartus(val sure: Int) : Satir
    data class Besmele(val sure: Int, val metin: String) : Satir
    data class Ayet(val i: Int) : Satir
}

/** Okuyucu (Okuyucu.dc.html, MushafSayfa.dc.html, OkumaAyar.dc.html, GeceOkuyucu.dc.html). */
@Composable
fun MushafEkrani(geri: () -> Unit, hedefSayfa: Int? = null) {
    val c = LocalContext.current.applicationContext
    val depo = remember(c) { KaldigimYer(c) }
    val y by produceState<Yuklenen?>(null, c, hedefSayfa) {
        value = withContext(Dispatchers.IO) {
            val kaynak = IcerikDeposu(c)
            val v = kaynak.mushaf()
            val k = hedefSayfa?.let { v?.sayfa(it) }?.let { p -> val a = p.ayetler.first(); MushafKonumu(p.no, a.sure, a.no) } ?: depo.mushaf.first()
            Yuklenen(v, k, kaynak.harfler(), depo.gorunum.first(), depo.mushafYaziBoyutu.first(), depo.meal.first())
        }
    }
    val yy = y
    if (yy == null || yy.veri == null) {
        val r = okuyucuRenkleri()
        Column(Modifier.fillMaxSize().background(r.zemin).windowInsetsPadding(WindowInsets.safeDrawing)) {
            IkonDugme(Simge.Geri, stringResource(R.string.mushaf_geri), r.ikon, tikla = geri)
            if (yy != null) BosDurum(Simge.Ara)
        }
    } else Okuyucu(yy.veri, yy, depo, geri)
}

@Composable
private fun Okuyucu(veri: MushafVerisi, ilk: Yuklenen, depo: KaldigimYer, geri: () -> Unit) {
    val r = okuyucuRenkleri()
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    val gorunum by depo.gorunum.collectAsState(initial = ilk.gorunum)
    val boyut by depo.mushafYaziBoyutu.collectAsState(initial = ilk.boyut)
    val mealKaynagi by depo.meal.collectAsState(initial = ilk.meal)
    val meal by produceState<MealVerisi?>(null, mealKaynagi) { value = withContext(Dispatchers.IO) { MealDeposu.oku(c, mealKaynagi) } }
    val yerImleri by depo.ayetYerImleri.collectAsState(initial = emptySet())
    val sesRev by SesAyarlari.degisim.collectAsState()
    val hafiz = remember(sesRev) { SesAyarlari.hafiz(c) }
    val mealSesli = remember(sesRev) { SesAyarlari.mealSesli(c) }
    val ayetler = veri.tumAyetler
    val ilkIndeks = (veri.indeks(ilk.konum.sure, ilk.konum.ayet) ?: 0)
    // Görünen (kaldığın yer) ve kullanıcının seçtiği âyet.
    var gorunen by remember { mutableIntStateOf(ilkIndeks) }
    var secili by remember { mutableStateOf<Int?>(null) }

    // --- ses: tilâvet servisi, kelime ve harf ---
    val tilavet = remember(c, veri) { TilavetKontrol(c, veri) }
    val td by tilavet.durum.collectAsState()
    val tilavetKayit by depo.tilavet.collectAsState(initial = TilavetKonumu())
    val harfSesi = remember(c) { HarfSesi(c) }
    val ezan by EzanServisi.durum.collectAsState()
    LaunchedEffect(ezan?.oturum) { if (ezan != null) { tilavet.duraklat(); harfSesi.durdur() } }
    DisposableEffect(harfSesi) { onDispose { harfSesi.kapat() } }
    var kelime by remember { mutableStateOf<SeciliKelime?>(null) }
    var kelimePaneli by remember { mutableStateOf(false) }
    var seciliHarf by remember { mutableStateOf<Int?>(null) }
    var harfDurum by remember { mutableIntStateOf(0) }
    var kelimeOynatiyor by remember { mutableStateOf(false) }
    fun kelimeyiCal(k: SeciliKelime) {
        tilavet.duraklat(); seciliHarf = null; kelimeOynatiyor = true
        harfSesi.kelimeCal(k.sure, k.ayet, k.sira + 1, k.metin) { harfDurum = it }
    }
    val calanIndeks = if (td.sure > 0) veri.indeks(td.sure, td.ayet) else null
    val calisiyor = td.caliyor || td.hazirlaniyor
    val aktif = if (calanIndeks != null && calisiyor) calanIndeks else secili

    // --- pencereler ---
    var ayarAcik by remember { mutableStateOf(false) }
    var araAcik by remember { mutableStateOf(false) }
    var ayetSayfasi by remember { mutableStateOf(false) }
    var mealPaketSor by remember { mutableStateOf(false) }
    var hatimSayfa by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(td.hata, td.mealYok) { if (td.hata && td.mealYok) mealPaketSor = true }

    fun oynatAyet(i: Int, mod: OynatmaModu, tek: Boolean = false) {
        val a = ayetler[i]
        harfSesi.durdur()
        if (mod == OynatmaModu.MEAL && !MealSesPaketi.kurulu(c)) { mealPaketSor = true; return }
        val ms = if (mod == OynatmaModu.TILAVET && !tek && tilavetKayit.sure == a.sure && tilavetKayit.ayet == a.no) tilavetKayit.ms else 0L
        tilavet.oynat(a.sure, a.no, ms, mod, tek)
    }

    // --- konum kaydı ---
    LaunchedEffect(gorunen) {
        delay(500)
        val a = ayetler[gorunen]
        withContext(NonCancellable) { depo.mushafKaydet(MushafKonumu(veri.sayfaNo(a.sure, a.no) ?: 1, a.sure, a.no)) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val sonGorunen by rememberUpdatedState(gorunen)
    DisposableEffect(lifecycle) {
        val o = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_STOP) {
                harfSesi.durdur(); harfDurum = 0
                val a = ayetler[sonGorunen]
                scope.launch { withContext(NonCancellable) { depo.mushafKaydet(MushafKonumu(veri.sayfaNo(a.sure, a.no) ?: 1, a.sure, a.no)) } }
            }
        }
        lifecycle.addObserver(o); onDispose { lifecycle.removeObserver(o) }
    }

    // --- liste ve sayfa durumları ---
    val satirlar = remember(veri) {
        val l = ArrayList<Satir>(6236 + 228)
        var i = 0
        veri.sureler.forEach { s ->
            l += Satir.Kartus(s.no)
            veri.ayet(s.no, 1)?.besmele?.takeIf { it.isNotBlank() }?.let { l += Satir.Besmele(s.no, it) }
            repeat(s.ayetSayisi) { l += Satir.Ayet(i++) }
        }
        l
    }
    val satirNo = remember(satirlar) { IntArray(6236).also { d -> satirlar.forEachIndexed { k, s -> if (s is Satir.Ayet) d[s.i] = k } } }
    fun satirBasi(i: Int): Int { val a = ayetler[i]; return if (a.no == 1) satirNo[i] - (if (veri.ayet(a.sure, 1)?.besmele.isNullOrBlank()) 1 else 2) else satirNo[i] }
    val liste = rememberLazyListState(initialFirstVisibleItemIndex = satirBasi(ilkIndeks))
    val pager = rememberPagerState(initialPage = ((veri.sayfaNo(ilk.konum.sure, ilk.konum.ayet) ?: 1) - 1)) { veri.sayfalar.size }
    val mushafModu = gorunum == OkumaGorunumu.MUSHAF

    // Görünüm değişince aynı âyete git.
    LaunchedEffect(gorunum) {
        val a = ayetler[gorunen]
        if (mushafModu) pager.scrollToPage((veri.sayfaNo(a.sure, a.no) ?: 1) - 1)
        else liste.scrollToItem(satirBasi(gorunen))
    }
    if (mushafModu) {
        LaunchedEffect(pager.settledPage) {
            val p = veri.sayfalar[pager.settledPage]
            val ilkA = veri.indeks(p.ayetler.first().sure, p.ayetler.first().no) ?: return@LaunchedEffect
            val sonA = ilkA + p.ayetler.size - 1
            if (gorunen !in ilkA..sonA) gorunen = ilkA
        }
    } else {
        LaunchedEffect(liste) {
            snapshotFlow { liste.firstVisibleItemIndex to liste.firstVisibleItemScrollOffset }.collect { (k, _) ->
                val bul = (k until minOf(k + 4, satirlar.size)).firstNotNullOfOrNull { (satirlar[it] as? Satir.Ayet)?.i }
                if (bul != null) gorunen = bul
            }
        }
    }
    // Çalan âyeti takip et.
    LaunchedEffect(calanIndeks, td.caliyor) {
        val i = calanIndeks ?: return@LaunchedEffect
        if (!td.caliyor) return@LaunchedEffect
        if (mushafModu) {
            val p = (veri.sayfaNo(td.sure, td.ayet) ?: return@LaunchedEffect) - 1
            if (pager.currentPage != p) pager.animateScrollToPage(p)
        } else {
            val k = satirNo[i]
            val gorunur = liste.layoutInfo.visibleItemsInfo
            val tam = gorunur.any { it.index == k && it.offset >= 0 && it.offset + it.size <= liste.layoutInfo.viewportEndOffset }
            if (!tam) liste.animateScrollToItem(k, -24)
        }
    }

    fun git(s: Int, a: Int) {
        val i = veri.indeks(s, a) ?: return
        gorunen = i; secili = if (a > 1) i else null
        scope.launch {
            if (mushafModu) pager.scrollToPage((veri.sayfaNo(s, a) ?: 1) - 1) else liste.scrollToItem(if (a == 1) satirBasi(i) else satirNo[i])
        }
    }

    val gA = ayetler[gorunen]
    val sayfaNo = veri.sayfaNo(gA.sure, gA.no) ?: 1
    val mealAdi = stringResource(mealAdi(mealKaynagi))

    fun kopyala(i: Int, pano: androidx.compose.ui.platform.ClipboardManager) {
        val a = ayetler[i]
        pano.setText(AnnotatedString(c.getString(R.string.ok_paylas_metin, a.arapca, meal?.meal(a.sure, a.no) ?: "", SureAdlari.ad(a.sure), a.no, mealAdi)))
        Toast.makeText(c, R.string.ok_kopyalandi, Toast.LENGTH_SHORT).show()
    }
    fun paylas(i: Int) {
        val a = ayetler[i]
        val metin = c.getString(R.string.ok_paylas_metin, a.arapca, meal?.meal(a.sure, a.no) ?: "", SureAdlari.ad(a.sure), a.no, mealAdi)
        runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, metin), null)) }
    }
    fun yerImi(i: Int) {
        val a = ayetler[i]
        scope.launch { withContext(NonCancellable) { depo.ayetYerImiDegistir(a.sure, a.no) { s, n -> veri.sayfaNo(s, n) } } }
    }
    val pano = LocalClipboardManager.current

    BackHandler(enabled = kelimePaneli || ayetSayfasi) {
        if (kelimePaneli) { kelimePaneli = false; harfSesi.durdur(); kelime = null } else ayetSayfasi = false
    }

    hatimSayfa?.let { n -> HatimOnay(depo, n) { hatimSayfa = null } }
    if (mealPaketSor) AlertDialog(onDismissRequest = { mealPaketSor = false },
        title = { Text(stringResource(R.string.meal_ses_baslik)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.meal_ses_yok_metin)); MealSesPaketSatiri(GunduzOkuyucu.takeIf { !r.gece } ?: r)
        } },
        confirmButton = { TextButton(onClick = { mealPaketSor = false }) { Text(stringResource(R.string.kapat)) } })

    val sure = veri.sureler[gA.sure - 1]
    Box(Modifier.fillMaxSize().background(if (mushafModu) r.sayfaZemin else r.zemin)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            OkuyucuBaslik(SureAdlari.ad(gA.sure), stringResource(R.string.ok_alt_baslik, sayfaNo, veri.cuzNo(gA.sure, gA.no) ?: 1, veri.hizbNo(gA.sure, gA.no) ?: 1), r,
                geri = geri, ara = { araAcik = true },
                temaDegistir = { scope.launch { depo.temaKaydet(if (r.gece) TemaSecimi.ACIK else TemaSecimi.GECE) } },
                ayarlar = { ayarAcik = true }, basligaDokun = { hatimSayfa = sayfaNo },
                basligaAciklama = stringResource(R.string.hatim_sayfa_etiket, sayfaNo))
            if (mushafModu) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1) { p ->
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            MushafSayfasi(veri, veri.sayfalar[p], r, boyut, aktif, kelime?.takeIf { kelimePaneli }) { i, k ->
                                secili = i; gorunen = i
                                if (k != null) { kelime = k; kelimeyiCal(k) } else kelime = null
                                kelimePaneli = false
                                ayetSayfasi = true
                            }
                        }
                    }
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = liste, contentPadding = PaddingValues(bottom = 110.dp)) {
                    itemsIndexed(satirlar, key = { _, s -> when (s) { is Satir.Kartus -> "k${s.sure}"; is Satir.Besmele -> "b${s.sure}"; is Satir.Ayet -> s.i } },
                        contentType = { _, s -> s::class }) { _, s ->
                        when (s) {
                            is Satir.Kartus -> {
                                val su = veri.sureler[s.sure - 1]
                                SureKartusu("سورة " + su.arapcaAd, stringResource(R.string.ok_sure_bilgi,
                                    stringResource(if (su.tur == "Meccan") R.string.mushaf_mekki else R.string.mushaf_medeni), su.ayetSayisi), r,
                                    Modifier.padding(start = 16.dp, end = 16.dp, top = if (s.sure == 1) 6.dp else 22.dp))
                            }
                            is Satir.Besmele -> if (gorunum != OkumaGorunumu.MEAL) Text(s.metin, Modifier.fillMaxWidth().padding(top = 8.dp),
                                style = TextStyle(fontFamily = MushafYazi, fontSize = 27.sp, lineHeight = 48.sp, color = r.besmele,
                                    textAlign = TextAlign.Center, textDirection = TextDirection.Rtl)) else Spacer(Modifier.height(8.dp))
                            is Satir.Ayet -> {
                                val a = ayetler[s.i]
                                val kelimeler = remember(a) { kelimeDeseni.findAll(a.arapca).map { it.value }.toList() }
                                val okunuyor = if (calanIndeks == s.i && (calisiyor || td.ms > 0)) (if (td.faz == TilavetKurallari.Faz.MEAL) 2 else 1) else 0
                                AyetBlok(r, gorunum, a.sure, a.no, kelimeler, meal?.meal(a.sure, a.no), meal?.grup(a.sure, a.no), boyut, aktif == s.i, okunuyor, td.caliyor,
                                    "${a.sure}:${a.no}" in yerImleri, kelime?.takeIf { kelimePaneli && it.sure == a.sure && it.ayet == a.no }?.sira,
                                    sec = { secili = if (secili == s.i) null else s.i; gorunen = s.i },
                                    kelime = { j -> val k = SeciliKelime(a.sure, a.no, j, kelimeler[j]); secili = s.i; kelime = k; kelimePaneli = true; kelimeyiCal(k) },
                                    yerImi = { yerImi(s.i) }, kopyala = { kopyala(s.i, pano) }, paylas = { paylas(s.i) })
                            }
                        }
                    }
                }
            }
        }

        // Yüzen oynatıcı
        if (!ayetSayfasi && !kelimePaneli) {
            val calanSure = if (td.sure > 0) td.sure else gA.sure
            val adet = veri.sureler[calanSure - 1].ayetSayisi
            val ayetNo = if (td.sure > 0) td.ayet else gA.no
            val oran = if (td.sure > 0) ((td.ayet - 1) + (if (td.toplam > 0) td.ms.toFloat() / td.toplam else 0f)) / adet else 0f
            val ad = when {
                td.hata && td.mealYok -> stringResource(R.string.meal_ses_yok_kisa)
                td.hata -> stringResource(R.string.tilavet_hata)
                td.sure > 0 && td.faz == TilavetKurallari.Faz.MEAL -> stringResource(R.string.meal_ses_okuyan)
                td.sure > 0 -> td.hafiz.ad
                gorunum == OkumaGorunumu.MEAL -> stringResource(R.string.meal_ses_okuyan)
                else -> hafiz.ad
            }
            val sag = stringResource(if (mealSesli && gorunum != OkumaGorunumu.MEAL) R.string.ok_ilerleme_meal else R.string.ok_ilerleme, ayetNo, adet)
            MiniOynatici(r, ad, sag, oran, calisiyor, td.tekrar,
                oynatDuraklat = {
                    harfSesi.durdur()
                    if (td.sure > 0 && !(td.hata && td.mealYok)) tilavet.degistir()
                    else oynatAyet(aktif ?: gorunen, if (gorunum == OkumaGorunumu.MEAL) OynatmaModu.MEAL else OynatmaModu.TILAVET)
                },
                tekrarla = { if (td.sure > 0) tilavet.tekrar() else Toast.makeText(c, R.string.ok_tekrar, Toast.LENGTH_SHORT).show() },
                sonraki = {
                    harfSesi.durdur()
                    if (td.sure > 0) tilavet.sonraki()
                    else oynatAyet(((aktif ?: gorunen) + 1).coerceAtMost(6235), if (gorunum == OkumaGorunumu.MEAL) OynatmaModu.MEAL else OynatmaModu.TILAVET)
                },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }

        // Mushaf modu: seçili âyetin meali
        val sec = secili
        if (ayetSayfasi && sec != null && !kelimePaneli) {
            val a = ayetler[sec]
            val g = meal?.grup(a.sure, a.no)
            AyetAltSayfasi(r, a.no, if (g != null && g.first != g.last) stringResource(R.string.ok_ayet_baslik_grup, SureAdlari.ad(a.sure), g.first, g.last)
                else stringResource(R.string.ok_ayet_baslik, SureAdlari.ad(a.sure), a.no),
                stringResource(R.string.ok_meal_kaynak, mealAdi), meal?.meal(a.sure, a.no),
                kapat = { ayetSayfasi = false },
                degistir = { ayarAcik = true },
                ayetiDinle = { oynatAyet(sec, OynatmaModu.TILAVET, tek = true) },
                mealiDinle = { oynatAyet(sec, OynatmaModu.MEAL, tek = true) },
                kelimeKelime = {
                    val k = kelime?.takeIf { it.sure == a.sure && it.ayet == a.no }
                        ?: kelimeDeseni.find(a.arapca)?.let { SeciliKelime(a.sure, a.no, 0, it.value) }
                    if (k != null) { kelime = k; kelimePaneli = true }
                },
                modifier = Modifier.align(Alignment.BottomCenter))
        }

        // Kelime ve harf paneli (mevcut kelime/harf sesi özelliği)
        val k = kelime
        if (kelimePaneli && k != null) {
            val harfler = ilk.harfler
            val eslesmeler = remember(k, harfler) {
                k.metin.mapNotNull { ch -> val ar = if (ch in "ٱأإآ") 'ا' else ch; harfler.firstOrNull { it.harf == ar.toString() }?.let { ch to it } }
            }
            val h = remember(eslesmeler) { eslesmeler.map { (ch, harf) -> KelimeHarf(ch.toString(), harf.ad, harfSesi.varMi(harf)) } }
            val kelimeVar = remember(k) { harfSesi.kelimeVar(k.sure, k.ayet, k.sira + 1, k.metin) }
            val durum = stringResource(when (harfDurum) {
                1 -> R.string.elifba_yukleniyor
                2 -> R.string.elifba_baslatildi
                3 -> R.string.elifba_ses_hata
                4 -> if (kelimeOynatiyor) R.string.kelime_sesi_yok else R.string.elifba_ses_yok
                else -> if (h.any { it.sesHazir }) R.string.harfe_dokun else R.string.elifba_ses_yok
            })
            KelimeAltSayfasi(k.ayet, k.metin, null, h, seciliHarf, kelimeVar, durum,
                kapat = { harfSesi.durdur(); kelimePaneli = false; seciliHarf = null; harfDurum = 0 },
                kelimeyiDinle = { kelimeyiCal(k) },
                harfiDinle = { i -> eslesmeler.getOrNull(i)?.let { (_, harf) -> seciliHarf = i; kelimeOynatiyor = false; tilavet.duraklat(); harfSesi.cal(harf) { harfDurum = it } } },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }

    if (ayarAcik) OkumaAyarSayfasi(r, veri.ayet(1, 1)?.arapca, gorunum, boyut, mealKaynagi, hafiz, mealSesli,
        kapat = { ayarAcik = false },
        gorunumSec = { g -> scope.launch { depo.gorunumKaydet(g) } },
        boyutSec = { b -> scope.launch { depo.mushafYaziBoyutuKaydet(b) } },
        mealSec = { m -> if (m.hazir) scope.launch { depo.mealKaydet(m) } },
        hafizSec = { h -> SesAyarlari.hafizKaydet(c, h) },
        mealSesliSec = { v -> SesAyarlari.mealSesliKaydet(c, v); if (v && !MealSesPaketi.kurulu(c)) MealSesPaketi.yenile(c) })
    if (araAcik) SureAraSayfasi(r, veri.sureler, kapat = { araAcik = false }) { s, a -> araAcik = false; git(s, a) }
}

@Composable
private fun HatimOnay(depo: KaldigimYer, n: Int, kapat: () -> Unit) {
    val scope = rememberCoroutineScope()
    val hatim by depo.hatim.collectAsState(initial = HatimDurumu())
    val okundu = n in hatim.okunan
    AlertDialog(onDismissRequest = kapat,
        title = { Text(stringResource(R.string.hatim_sayfa_onay, n)) },
        text = { Text(stringResource(if (okundu) R.string.hatim_sayfa_kaldir_aciklama else R.string.hatim_sayfa_okundu_aciklama)) },
        confirmButton = { TextButton(onClick = {
            kapat(); scope.launch { withContext(NonCancellable) { depo.hatimSayfaIsaretle(n, !okundu) } }
        }) { Text(stringResource(if (okundu) R.string.hatim_isareti_kaldir else R.string.hatim_okundu)) } },
        dismissButton = { TextButton(onClick = kapat) { Text(stringResource(R.string.kapat)) } })
}

private data class Parca(val bas: Int, val son: Int, val indeks: Int, val kelime: SeciliKelime?)

/**
 * MushafSayfa.dc.html: çift altın çerçeve, köşe rozetleri, kartuş, iki yana yaslı Hafs metni, baklava sayfa no.
 * Kelimeye dokunmak kelimeyi seslendirir ve âyetin meal panelini açar; âyet sonu işaretine dokunmak yalnız âyeti seçer.
 */
@Composable
private fun MushafSayfasi(veri: MushafVerisi, p: KuranSayfa, r: OkuyucuRenkleri, boyut: Int, aktif: Int?, kelime: SeciliKelime?,
                          sec: (Int, SeciliKelime?) -> Unit) {
    val ilkA = p.ayetler.first()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 110.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("CÜZ ${p.cuz} · HİZB ${veri.hizbNo(ilkA.sure, ilkA.no) ?: 1}", fontFamily = Manrope, fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp, color = r.sayfaUst)
            Text(SureAdlari.ad(ilkA.sure).uppercase(trYerel), fontFamily = Manrope, fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp, color = r.sayfaUst)
        }
        Box(Modifier.padding(horizontal = 12.dp).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().shadow(if (r.gece) 0.dp else 3.dp, RoundedCornerShape(4.dp)).background(r.kagit, RoundedCornerShape(4.dp))
                .ciftCerceve(Renk.TezhipAltin).padding(10.dp)) {
                Column(Modifier.fillMaxWidth().border(1.dp, if (r.gece) Renk.AltinYazi else Renk.MushafIcCerceve)
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    p.ayetler.groupBy { it.sure }.forEach { (s, liste) ->
                        val su = veri.sureler[s - 1]
                        if (liste.first().no == 1) {
                            SureKartusu("سورة " + su.arapcaAd, null, r, Modifier.padding(horizontal = 4.dp), yukseklik = 56.dp, yazi = 24.sp, yildiz = false)
                            liste.first().besmele?.takeIf { it.isNotBlank() }?.let {
                                Text(it, Modifier.fillMaxWidth(), style = TextStyle(fontFamily = MushafYazi, fontSize = boyut.sp, lineHeight = (boyut * 1.9f).sp,
                                    textDirection = TextDirection.Rtl, textAlign = TextAlign.Center, color = r.arapca))
                            }
                        }
                        SayfaMetni(veri, liste, r, boyut, aktif, kelime, sec)
                    }
                    ElmasSayfaNo(p.no, r)
                }
            }
            KoseRozeti(Modifier.align(Alignment.TopStart).offset((-4).dp, (-4).dp))
            KoseRozeti(Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp))
            KoseRozeti(Modifier.align(Alignment.BottomStart).offset((-4).dp, 4.dp))
            KoseRozeti(Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp))
        }
    }
}

@Composable
private fun SayfaMetni(veri: MushafVerisi, liste: List<KuranAyet>, r: OkuyucuRenkleri, boyut: Int, aktif: Int?, kelime: SeciliKelime?,
                       sec: (Int, SeciliKelime?) -> Unit) {
    val parcalar = remember(liste) { ArrayList<Parca>() }
    val metin = remember(liste, aktif, kelime, r) {
        parcalar.clear()
        buildAnnotatedString {
            liste.forEach { a ->
                val i = veri.indeks(a.sure, a.no) ?: return@forEach
                val vurgu = aktif == i
                val bas = length
                if (vurgu) pushStyle(SpanStyle(background = r.seciliAyet))
                kelimeDeseni.findAll(a.arapca).forEachIndexed { j, m ->
                    val k = SeciliKelime(a.sure, a.no, j, m.value)
                    val b = length
                    if (k == kelime) withStyle(SpanStyle(background = Renk.KelimeSecili, color = Renk.Murekkep)) { append(m.value) } else append(m.value)
                    parcalar += Parca(b, length, i, k)
                    append(' ')
                }
                val b = length
                withStyle(SpanStyle(color = r.numara)) { append("۝" + arapcaRakam(a.no)) }
                parcalar += Parca(b, length, i, null)
                if (vurgu) pop()
                if (bas >= 0) append(' ')
            }
        }
    }
    var duzen by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(metin, Modifier.fillMaxWidth().pointerInput(metin) {
        detectTapGestures { o ->
            val d = duzen ?: return@detectTapGestures
            val off = d.getOffsetForPosition(o)
            val p = parcalar.firstOrNull { off in it.bas until it.son } ?: parcalar.minByOrNull { minOf(kotlin.math.abs(it.bas - off), kotlin.math.abs(it.son - off)) }
            if (p != null) sec(p.indeks, p.kelime)
        }
    }, style = TextStyle(fontFamily = MushafYazi, fontSize = boyut.sp, lineHeight = (boyut * 2.1f).sp, color = r.arapca,
        textDirection = TextDirection.Rtl, textAlign = TextAlign.Justify), onTextLayout = { duzen = it })
}
