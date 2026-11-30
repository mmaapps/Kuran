package com.atasoyyazilim.kurankerim.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.atasoyyazilim.kurankerim.ui.theme.TemaSecimi
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kaldigimYerDeposu: DataStore<Preferences> by preferencesDataStore(name = "kaldigim_yer")

data class MushafKonumu(val sayfa: Int = 1, val sure: Int = 1, val ayet: Int = 1)
data class TilavetKonumu(val sure: Int = 1, val ayet: Int = 1, val ms: Long = 0L)

/** Okuyucu görünümü (OkumaAyar.dc.html): klasik sayfa, âyet + meal, yalnız meal. */
enum class OkumaGorunumu { MUSHAF, AYET_MEAL, MEAL }

/**
 * "Kaldığın yerden devam" (Main.dc.html kartı, Mushaf ekranı ve tilâvet).
 *
 * KURAL: Ekranlar konumu şu anlarda kaydeder:
 *  - her sayfa/âyet değişiminde,
 *  - uygulama arka plana giderken (Lifecycle ON_STOP),
 *  - oynatıcı duraklatıldığında ve her 5 saniyede bir çalarken (tilâvet ms).
 * Açılışta ekranlar buradan okuyup aynı sayfa/âyet/ms'den başlar.
 */
class KaldigimYer(private val context: Context) {

    private object Anahtar {
        val tema=stringPreferencesKey("tema_secimi")
        val hatimOkunan = stringSetPreferencesKey("hatim_okunan_sayfalar")
        val hatimHedef = intPreferencesKey("hatim_gunluk_hedef")
        val mushafIm = stringSetPreferencesKey("mushaf_yer_imleri")
        val mushafBoyut = intPreferencesKey("mushaf_yazi_boyutu")
        val mushafSayfa = intPreferencesKey("mushaf_sayfa")
        val mushafSure = intPreferencesKey("mushaf_sure")
        val mushafAyet = intPreferencesKey("mushaf_ayet")
        val tilavetSure = intPreferencesKey("tilavet_sure")
        val tilavetAyet = intPreferencesKey("tilavet_ayet")
        val tilavetMs = longPreferencesKey("tilavet_ms")
        val gorunum = stringPreferencesKey("okuma_gorunumu")
        val meal = stringPreferencesKey("meal_kaynagi")
        val ayetIm = stringSetPreferencesKey("ayet_yer_imleri")
    }

    val gorunum: Flow<OkumaGorunumu> = context.kaldigimYerDeposu.data.map { p ->
        runCatching { OkumaGorunumu.valueOf(p[Anahtar.gorunum] ?: "AYET_MEAL") }.getOrDefault(OkumaGorunumu.AYET_MEAL)
    }
    suspend fun gorunumKaydet(g: OkumaGorunumu) { context.kaldigimYerDeposu.edit { it[Anahtar.gorunum] = g.name } }

    val meal: Flow<MealKaynagi> = context.kaldigimYerDeposu.data.map { MealKaynagi.bul(it[Anahtar.meal]) }
    suspend fun mealKaydet(m: MealKaynagi) {
        require(m.hazir)
        context.kaldigimYerDeposu.edit { it[Anahtar.meal] = m.kimlik }
    }

    /** Âyet yer imleri "sûre:âyet" biçiminde. */
    val ayetYerImleri: Flow<Set<String>> = context.kaldigimYerDeposu.data.map { it[Anahtar.ayetIm] ?: emptySet() }
    /**
     * Âyet yer imi; Hatim ekranındaki sayfa yer imleri de güncel tutulur: sayfada en az bir âyet
     * işaretliyse sayfa listede kalır. [sayfaBul] âyetin Mushaf sayfasını verir.
     */
    suspend fun ayetYerImiDegistir(sure: Int, ayet: Int, sayfaBul: (Int, Int) -> Int?) {
        require(sure in 1..114 && ayet in 1..286)
        context.kaldigimYerDeposu.edit {
            val once = it[Anahtar.ayetIm] ?: emptySet()
            val id = "$sure:$ayet"
            val yeni = if (id in once) once - id else once + id
            it[Anahtar.ayetIm] = yeni
            val sayfa = sayfaBul(sure, ayet) ?: return@edit
            val sayfadaVar = yeni.any { k -> k.split(':').let { p -> p.size == 2 && sayfaBul(p[0].toInt(), p[1].toInt()) == sayfa } }
            val sayfalar = it[Anahtar.mushafIm] ?: emptySet()
            it[Anahtar.mushafIm] = if (sayfadaVar) sayfalar + sayfa.toString() else if (id in once) sayfalar - sayfa.toString() else sayfalar
        }
    }

    val tema:Flow<TemaSecimi> = context.kaldigimYerDeposu.data.map { p ->
        runCatching{TemaSecimi.valueOf(p[Anahtar.tema] ?: "OTOMATIK")}.getOrDefault(TemaSecimi.OTOMATIK)
    }
    suspend fun temaKaydet(secim:TemaSecimi){context.kaldigimYerDeposu.edit{it[Anahtar.tema]=secim.name}}

    val mushaf: Flow<MushafKonumu> = context.kaldigimYerDeposu.data.map { p ->
        MushafKonumu(
            sayfa = p[Anahtar.mushafSayfa] ?: 1,
            sure = p[Anahtar.mushafSure] ?: 1,
            ayet = p[Anahtar.mushafAyet] ?: 1
        )
    }

    val hatim: Flow<HatimDurumu> = context.kaldigimYerDeposu.data.map { p ->
        HatimDurumu.oku(p[Anahtar.hatimOkunan] ?: emptySet(),p[Anahtar.hatimHedef] ?: 5)
    }

    suspend fun hatimHedefKaydet(hedef:Int) {
        require(hedef in HatimDurumu.HEDEFLER)
        context.kaldigimYerDeposu.edit{it[Anahtar.hatimHedef]=hedef}
    }

    /** Sadece kullanıcı açıkça işaretlediğinde; sayfa ziyareti okuma kabul edilmez. */
    suspend fun hatimSayfaIsaretle(sayfa:Int,okundu:Boolean){
        require(sayfa in 1..604)
        context.kaldigimYerDeposu.edit{
            val once=it[Anahtar.hatimOkunan]?:emptySet()
            val id=sayfa.toString()
            it[Anahtar.hatimOkunan]=if(okundu)once+id else once-id
        }
    }

    val mushafYerImleri: Flow<Set<String>> = context.kaldigimYerDeposu.data.map { it[Anahtar.mushafIm] ?: emptySet() }
    val mushafYaziBoyutu: Flow<Int> = context.kaldigimYerDeposu.data.map { (it[Anahtar.mushafBoyut] ?: 28).coerceIn(22,40) }

    suspend fun mushafYerImiDegistir(sayfa: Int) {
        require(sayfa in 1..604)
        context.kaldigimYerDeposu.edit {
            val once = it[Anahtar.mushafIm] ?: emptySet()
            val id = sayfa.toString()
            it[Anahtar.mushafIm] = if (id in once) once - id else once + id
        }
    }

    suspend fun mushafYaziBoyutuKaydet(boyut: Int) {
        context.kaldigimYerDeposu.edit { it[Anahtar.mushafBoyut] = boyut.coerceIn(22,40) }
    }

    val tilavet: Flow<TilavetKonumu> = context.kaldigimYerDeposu.data.map { p ->
        TilavetKonumu(
            sure = p[Anahtar.tilavetSure] ?: 1,
            ayet = p[Anahtar.tilavetAyet] ?: 1,
            ms = p[Anahtar.tilavetMs] ?: 0L
        )
    }

    suspend fun mushafKaydet(k: MushafKonumu) {
        context.kaldigimYerDeposu.edit {
            it[Anahtar.mushafSayfa] = k.sayfa
            it[Anahtar.mushafSure] = k.sure
            it[Anahtar.mushafAyet] = k.ayet
        }
    }

    suspend fun tilavetKaydet(k: TilavetKonumu) {
        context.kaldigimYerDeposu.edit {
            it[Anahtar.tilavetSure] = k.sure
            it[Anahtar.tilavetAyet] = k.ayet
            it[Anahtar.tilavetMs] = k.ms
        }
    }
}
