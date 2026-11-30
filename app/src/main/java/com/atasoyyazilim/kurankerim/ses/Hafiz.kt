package com.atasoyyazilim.kurankerim.ses

import java.util.Locale

/**
 * Çevrimiçi âyet âyet tilâvet kaynakları. Adresler CI'da gerçek istek + ffprobe ile doğrulanır
 * (.github/workflows/android.yml "Hâfız kaynakları").
 * Abdulbasit mücevved kaydı Al Quran Cloud CDN'de âyet âyet bulunmadığından EveryAyah kullanılır.
 */
enum class Hafiz(val kimlik: String, val ad: String, val kisaAd: String, val mucevved: Boolean) {
    ALAFASY("ar.alafasy", "Mishary Rashid Alafasy", "Alafasy", false),
    ABDULBASIT("ar.abdulbasitmujawwad", "Abdulbasit Abdussamed", "Abdulbasit", true),
    HUSARI("ar.husary", "Mahmud Halil el-Husarî", "Husarî", false);

    /** [genelNo] 1..6236 genel sıra; sûre/âyet EveryAyah dosya adı içindir. */
    fun adres(genelNo: Int, sure: Int, ayet: Int): String? {
        if (genelNo !in 1..6236 || sure !in 1..114 || ayet !in 1..286) return null
        return when (this) {
            ALAFASY -> "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$genelNo.mp3"
            HUSARI -> "https://cdn.islamic.network/quran/audio/128/ar.husary/$genelNo.mp3"
            ABDULBASIT -> String.format(Locale.ROOT, "https://everyayah.com/data/Abdul_Basit_Mujawwad_128kbps/%03d%03d.mp3", sure, ayet)
        }
    }

    companion object {
        val VARSAYILAN = ALAFASY
        fun bul(kimlik: String?): Hafiz = entries.firstOrNull { it.kimlik == kimlik } ?: VARSAYILAN
    }
}
