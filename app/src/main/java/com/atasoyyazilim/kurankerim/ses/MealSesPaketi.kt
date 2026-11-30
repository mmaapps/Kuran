package com.atasoyyazilim.kurankerim.ses

import android.content.Context
import android.net.Uri
import com.atasoyyazilim.kurankerim.data.IcerikDeposu
import com.atasoyyazilim.kurankerim.data.MealKaynagi
import com.atasoyyazilim.kurankerim.guncelleme.GuncellemeKurallari
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * Diyanet meali seslendirme paketi (tr-TR-AhmetNeural, Opus). Yalnız mmaapps/Kuran "meal-ses-v1"
 * yayın dosyası ya da kullanıcının seçtiği aynı ZIP kabul edilir. İndirme kaldığı yerden sürer;
 * paket bütün dosya SHA-256'sı (GitHub digest) ve her ses dosyası manifest SHA-256'sı ile doğrulanmadan kurulmaz.
 */
object MealSesPaketi {
    sealed interface Durum {
        data object Kontrol : Durum
        data class Yok(val boyut: Long?) : Durum
        data class Indiriliyor(val indirilen: Long, val toplam: Long) : Durum
        data class Dogrulaniyor(val oran: Float) : Durum
        data class Kurulu(val adet: Int, val boyut: Long) : Durum
        data class Hata(val neden: Neden, val boyut: Long?) : Durum
    }
    enum class Neden { AG, YER, DOGRULAMA, YAYIN_YOK, DOSYA }

    private data class Uzak(val url: String, val boyut: Long, val sha256: String)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _durum = MutableStateFlow<Durum>(Durum.Kontrol)
    val durum = _durum.asStateFlow()
    private var is_: Job? = null
    @Volatile private var kuruluMu: Boolean? = null
    @Volatile private var uzakBoyut: Long? = null

    private fun kok(c: Context) = File(c.noBackupFilesDir, "meal_ses")
    private fun klasor(c: Context) = File(kok(c), MealSesKurallari.KAYNAK)
    private fun isaret(c: Context) = File(klasor(c), "kurulu.json")
    private fun parca(c: Context) = File(kok(c), "paket.part")
    private fun parcaBilgi(c: Context) = File(kok(c), "paket.part.json")

    fun kurulu(c: Context): Boolean = kuruluMu ?: isaret(c.applicationContext).isFile.also { kuruluMu = it }

    /** Kurulu paketteki âyet meali sesi; yoksa null. */
    fun dosya(c: Context, sure: Int, ayet: Int): File? {
        if (!kurulu(c)) return null
        val f = File(klasor(c.applicationContext), MealSesKurallari.dosyaAdi(sure, ayet))
        return f.takeIf { it.isFile && it.length() > 0 }
    }

    /** Ayarlar açılınca: kurulu mu, değilse yayındaki paket boyutu. */
    fun yenile(c: Context) {
        val a = c.applicationContext
        if (is_?.isActive == true) return
        is_ = scope.launch {
            temizle(a)
            val i = isaret(a)
            if (i.isFile) {
                kuruluMu = true
                val j = runCatching { JSONObject(i.readText()) }.getOrNull()
                _durum.value = Durum.Kurulu(j?.optInt("adet") ?: 6236, j?.optLong("boyut") ?: 0L)
                return@launch
            }
            kuruluMu = false
            _durum.value = Durum.Yok(uzakBoyut)
            val u = runCatching { uzak() }.getOrNull()
            uzakBoyut = u?.boyut
            if (_durum.value is Durum.Yok) _durum.value = Durum.Yok(u?.boyut)
        }
    }

    fun indir(c: Context) {
        val a = c.applicationContext
        if (is_?.isActive == true && (_durum.value is Durum.Indiriliyor || _durum.value is Durum.Dogrulaniyor)) return
        is_?.cancel()
        is_ = scope.launch {
            try {
                val u = try { uzak() } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
                if (u == null) { _durum.value = Durum.Hata(Neden.YAYIN_YOK, uzakBoyut); return@launch }
                uzakBoyut = u.boyut
                kok(a).mkdirs()
                val gerekli = u.boyut * 2 + 64L * 1024 * 1024 - parca(a).length()
                if (kok(a).usableSpace < gerekli) { _durum.value = Durum.Hata(Neden.YER, u.boyut); return@launch }
                try { indirParca(a, u) } catch (e: CancellationException) { throw e } catch (_: IOException) {
                    _durum.value = Durum.Hata(Neden.AG, u.boyut); return@launch
                }
                _durum.value = Durum.Dogrulaniyor(0f)
                if (sha(parca(a)) != u.sha256) {
                    parca(a).delete(); parcaBilgi(a).delete()
                    _durum.value = Durum.Hata(Neden.DOGRULAMA, u.boyut); return@launch
                }
                kur(a, parca(a), u.boyut)
            } catch (e: CancellationException) {
                _durum.value = Durum.Yok(uzakBoyut)
                throw e
            } catch (_: Exception) {
                _durum.value = Durum.Hata(Neden.DOGRULAMA, uzakBoyut)
            }
        }
    }

    /** Kullanıcının cihazdaki aynı ZIP dosyasını seçmesi (SAF). Her ses dosyası manifest ile doğrulanır. */
    fun iceAktar(c: Context, uri: Uri) {
        val a = c.applicationContext
        is_?.cancel()
        is_ = scope.launch {
            val gecici = File(kok(a).apply { mkdirs() }, "ice.part")
            try {
                _durum.value = Durum.Dogrulaniyor(0f)
                a.contentResolver.openInputStream(uri)?.use { input ->
                    gecici.outputStream().use { out ->
                        val buf = ByteArray(256 * 1024); var toplam = 0L
                        while (true) {
                            ensureActive()
                            val n = input.read(buf); if (n < 0) break
                            toplam += n
                            check(toplam <= MealSesKurallari.MAX_PAKET)
                            out.write(buf, 0, n)
                        }
                        out.fd.sync()
                    }
                } ?: throw IOException("açılamadı")
                kur(a, gecici, gecici.length())
            } catch (e: CancellationException) {
                _durum.value = Durum.Yok(uzakBoyut); throw e
            } catch (_: Exception) {
                _durum.value = Durum.Hata(Neden.DOSYA, uzakBoyut)
            } finally { gecici.delete() }
        }
    }

    fun iptal() {
        is_?.cancel()
        _durum.value = Durum.Yok(uzakBoyut)
    }

    fun sil(c: Context) {
        val a = c.applicationContext
        is_?.cancel()
        is_ = scope.launch {
            kuruluMu = false
            klasor(a).deleteRecursively()
            parca(a).delete(); parcaBilgi(a).delete()
            _durum.value = Durum.Yok(uzakBoyut)
        }
    }

    private fun temizle(c: Context) {
        kok(c).listFiles()?.filter { it.name.startsWith("kur-") || it.name == "ice.part" }?.forEach { it.deleteRecursively() }
    }

    private fun mealSha(c: Context): String {
        val d = MealKaynagi.DIYANET.dosya ?: error("meal")
        return c.assets.open(d).use { i ->
            val md = MessageDigest.getInstance("SHA-256"); val b = ByteArray(65536)
            while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) }
            hex(md.digest())
        }
    }

    private suspend fun kur(c: Context, zip: File, boyut: Long) {
        val mushaf = IcerikDeposu(c).mushaf() ?: error("mushaf")
        val sayilar = mushaf.sureler.map { it.ayetSayisi }
        val hedef = File(kok(c), "kur-" + System.nanoTime())
        try {
            ZipFile(zip).use { z ->
                val me = z.getEntry("manifest.json") ?: error("manifest")
                require(me.size in 1..MealSesKurallari.MAX_MANIFEST.toLong())
                val metin = z.getInputStream(me).use { it.readBytes() }.toString(Charsets.UTF_8)
                val m = MealSesKurallari.manifestCoz(metin, mealSha(c), sayilar)
                require(z.size() == m.dosyalar.size + 1) { "fazla girdi" }
                hedef.mkdirs()
                var i = 0
                for ((ad, g) in m.dosyalar) {
                    currentCoroutineContext().ensureActive()
                    val e = z.getEntry(ad) ?: error(ad)
                    require(!e.isDirectory && e.size == g.boyut)
                    val md = MessageDigest.getInstance("SHA-256")
                    val cikti = File(hedef, ad)
                    z.getInputStream(e).use { input ->
                        cikti.outputStream().use { out ->
                            val b = ByteArray(65536); var t = 0L
                            while (true) {
                                val n = input.read(b); if (n < 0) break
                                t += n; check(t <= g.boyut)
                                md.update(b, 0, n); out.write(b, 0, n)
                            }
                            check(t == g.boyut)
                        }
                    }
                    check(hex(md.digest()) == g.sha256) { ad }
                    if (++i % 64 == 0) _durum.value = Durum.Dogrulaniyor(i / m.dosyalar.size.toFloat())
                }
                File(hedef, "manifest.json").writeText(metin)
                File(hedef, "kurulu.json").writeText(JSONObject().put("adet", m.dosyalar.size).put("boyut", m.toplam)
                    .put("paket_boyut", boyut).toString())
                val eski = klasor(c)
                eski.deleteRecursively()
                check(hedef.renameTo(eski))
                kuruluMu = true
                _durum.value = Durum.Kurulu(m.dosyalar.size, m.toplam)
            }
            zip.delete(); parcaBilgi(c).delete()
        } catch (t: Throwable) {
            hedef.deleteRecursively()
            throw t
        }
    }

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun sha(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(256 * 1024); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
        return hex(md.digest())
    }

    private fun baglan(url: String, json: Boolean, aralik: Long = 0L): HttpURLConnection {
        var hedef = url
        repeat(6) {
            require(GuncellemeKurallari.yonlendirmeGecerli(hedef))
            val conn = URL(hedef).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            conn.setRequestProperty("User-Agent", "KuranKerim-MealSes")
            conn.setRequestProperty("Accept", if (json) "application/vnd.github+json" else "application/octet-stream")
            if (aralik > 0) conn.setRequestProperty("Range", "bytes=$aralik-")
            val status = conn.responseCode
            if (status in 300..399) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                hedef = URL(URL(hedef), next ?: throw IOException("Redirect")).toString()
            } else return conn
        }
        throw IOException("Too many redirects")
    }

    private fun uzak(): Uzak? {
        val conn = baglan(MealSesKurallari.API, true)
        try {
            if (conn.responseCode == 404) return null
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            val raw = conn.inputStream.use { it.readBytes() }
            check(raw.size < 4 * 1024 * 1024)
            val j = JSONObject(raw.toString(Charsets.UTF_8))
            if (j.optBoolean("draft") || j.optString("tag_name") != MealSesKurallari.ETIKET) return null
            val assets = j.getJSONArray("assets")
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name") != MealSesKurallari.DOSYA) continue
                val sha = MealSesKurallari.ozet(a.optString("digest")) ?: return null
                val boyut = a.optLong("size")
                if (a.optString("state") != "uploaded" || boyut !in 1..MealSesKurallari.MAX_PAKET ||
                    a.optString("browser_download_url") != MealSesKurallari.ADRES) return null
                return Uzak(MealSesKurallari.ADRES, boyut, sha)
            }
            return null
        } finally { conn.disconnect() }
    }

    private suspend fun indirParca(c: Context, u: Uzak) {
        val p = parca(c); val bilgi = parcaBilgi(c)
        val kimlik = u.sha256 + ":" + u.boyut
        if (!bilgi.isFile || bilgi.readText() != kimlik) { p.delete(); bilgi.writeText(kimlik) }
        var mevcut = p.length().coerceAtMost(u.boyut)
        if (mevcut == u.boyut) return
        val conn = baglan(u.url, false, mevcut)
        try {
            when (conn.responseCode) {
                206 -> {}
                200 -> { mevcut = 0L }
                else -> throw IOException("HTTP ${conn.responseCode}")
            }
            RandomAccessFile(p, "rw").use { raf ->
                raf.setLength(mevcut); raf.seek(mevcut)
                conn.inputStream.use { input ->
                    val b = ByteArray(256 * 1024); var son = 0L
                    _durum.value = Durum.Indiriliyor(mevcut, u.boyut)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(b); if (n < 0) break
                        mevcut += n
                        if (mevcut > u.boyut) throw IOException("fazla veri")
                        raf.write(b, 0, n)
                        if (mevcut - son >= 512 * 1024) { son = mevcut; _durum.value = Durum.Indiriliyor(mevcut, u.boyut) }
                    }
                    raf.fd.sync()
                }
            }
            if (mevcut != u.boyut) throw IOException("eksik indirme")
        } finally { conn.disconnect() }
    }
}
