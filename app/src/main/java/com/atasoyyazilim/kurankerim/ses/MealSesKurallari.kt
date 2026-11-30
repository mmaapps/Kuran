package com.atasoyyazilim.kurankerim.ses

import org.json.JSONObject
import java.util.Locale

/**
 * Meal seslendirme paketinin (GitHub Release "meal-ses-v1") saf doğrulama kuralları.
 * Paket: ZIP (STORED), ilk girdi manifest.json, ardından 6236 adet SSSAAA.opus.
 */
object MealSesKurallari {
    const val ETIKET = "meal-ses-v1"
    const val DOSYA = "meal-ses-diyanet-v1.zip"
    const val API = "https://api.github.com/repos/mmaapps/Kuran/releases/tags/$ETIKET"
    const val ADRES = "https://github.com/mmaapps/Kuran/releases/download/$ETIKET/$DOSYA"
    const val KAYNAK = "tr.diyanet"
    const val SES = "tr-TR-AhmetNeural"
    const val MAX_PAKET = 1536L * 1024 * 1024
    const val MAX_SES = 4L * 1024 * 1024
    const val MAX_MANIFEST = 8 * 1024 * 1024
    private val adDeseni = Regex("([0-9]{3})([0-9]{3})\\.opus")
    private val shaDeseni = Regex("[0-9a-f]{64}")

    fun dosyaAdi(sure: Int, ayet: Int): String = String.format(Locale.ROOT, "%03d%03d.opus", sure, ayet)

    fun tumAdlar(ayetSayilari: List<Int>): List<String> {
        require(ayetSayilari.size == 114 && ayetSayilari.sum() == 6236)
        return ayetSayilari.flatMapIndexed { i, n -> (1..n).map { dosyaAdi(i + 1, it) } }
    }

    fun adGecerli(ad: String, ayetSayilari: List<Int>): Boolean {
        val m = adDeseni.matchEntire(ad) ?: return false
        val s = m.groupValues[1].toInt()
        val a = m.groupValues[2].toInt()
        return s in 1..114 && a in 1..ayetSayilari[s - 1]
    }

    data class Girdi(val sha256: String, val boyut: Long)
    data class Manifest(val dosyalar: Map<String, Girdi>, val toplam: Long)

    /** Manifest yalnız birebir beklenen kaynak, ses ve 6236 dosyayla kabul edilir. */
    fun manifestCoz(metin: String, mealSha256: String, ayetSayilari: List<Int>): Manifest {
        val j = JSONObject(metin)
        require(j.getInt("schema") == 1) { "schema" }
        require(j.getString("kaynak") == KAYNAK) { "kaynak" }
        require(j.getString("meal_sha256") == mealSha256) { "meal_sha256" }
        require(j.getString("ses") == SES) { "ses" }
        require(j.getInt("adet") == 6236) { "adet" }
        val d = j.getJSONObject("dosyalar")
        val beklenen = tumAdlar(ayetSayilari)
        require(d.length() == beklenen.size) { "dosya sayısı" }
        var toplam = 0L
        val sonuc = LinkedHashMap<String, Girdi>(beklenen.size * 2)
        for (ad in beklenen) {
            val g = d.getJSONObject(ad)
            val sha = g.getString("sha256")
            val boyut = g.getLong("boyut")
            require(shaDeseni.matches(sha) && boyut in 1..MAX_SES) { ad }
            toplam += boyut
            sonuc[ad] = Girdi(sha, boyut)
        }
        return Manifest(sonuc, toplam)
    }

    /** GitHub API "digest" alanı. */
    fun ozet(digest: String): String? = digest.takeIf { it.matches(Regex("sha256:[0-9a-fA-F]{64}")) }?.substringAfter(':')?.lowercase()

    fun mb(bayt: Long): String = String.format(Locale.ROOT, "%.0f MB", bayt / 1048576.0)
}
