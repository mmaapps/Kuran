package com.atasoyyazilim.kurankerim.data

import java.io.InputStream

/** Uygulamadaki meal seçenekleri. dosya=null: açık lisanslı/erişilebilir metin bulunamadı. */
enum class MealKaynagi(val kimlik: String, val dosya: String?) {
    DIYANET("tr.diyanet", "content/meal/tr.diyanet.txt"),
    ELMALILI("tr.yazir", "content/meal/tr.yazir.txt"),
    BILMEN("tr.bilmen", null);

    val hazir: Boolean get() = dosya != null

    companion object {
        val VARSAYILAN = DIYANET
        fun bul(kimlik: String?): MealKaynagi = entries.firstOrNull { it.kimlik == kimlik && it.hazir } ?: VARSAYILAN
    }
}

/**
 * Tanzil çeviri metni (txt-2 biçimi: `sûre|âyet|meal`, sonda `#` ile başlayan atıf satırları).
 * Dosya değiştirilmeden paketlenir; okurken her âyetin sırası ve sayısı Mushaf metadata'sına göre doğrulanır.
 */
class MealVerisi private constructor(private val metinler: Array<String>, private val baslangic: IntArray) {
    fun meal(sure: Int, ayet: Int): String? {
        if (sure !in 1..114) return null
        val i = baslangic[sure - 1] + ayet - 1
        val son = if (sure == 114) metinler.size else baslangic[sure]
        return if (ayet >= 1 && i < son) metinler[i] else null
    }

    val adet: Int get() = metinler.size

    /**
     * Mütercimin birlikte çevirdiği ardışık âyetler (kaynakta aynı metin her âyete tekrar yazılmış).
     * Aynı sûrede ardışık ve birebir aynı metinli âyetlerin aralığını verir; tek âyet için a..a.
     */
    fun grup(sure: Int, ayet: Int): IntRange? {
        val m = meal(sure, ayet) ?: return null
        var bas = ayet
        while (bas > 1 && meal(sure, bas - 1) == m) bas--
        var son = ayet
        while (meal(sure, son + 1) == m) son++
        return bas..son
    }

    companion object {
        private val ARAPCA = Regex("[؀-ۿݐ-ݿࢠ-ࣿﭐ-﷿ﹰ-﻿]")

        fun oku(girdi: InputStream, ayetSayilari: List<Int>): MealVerisi =
            coz(girdi.readBytes().toString(Charsets.UTF_8), ayetSayilari)

        fun coz(metin: String, ayetSayilari: List<Int>): MealVerisi {
            require(ayetSayilari.size == 114 && ayetSayilari.all { it > 0 } && ayetSayilari.sum() == 6236) { "Âyet sayıları geçersiz" }
            val baslangic = IntArray(114)
            for (i in 1 until 114) baslangic[i] = baslangic[i - 1] + ayetSayilari[i - 1]
            val sonuc = arrayOfNulls<String>(6236)
            var beklenen = 0
            for (ham in metin.split('\n')) {
                val satir = ham.removeSuffix("\r")
                if (satir.isBlank() || satir.startsWith("#")) continue
                val p = satir.split('|', limit = 3)
                require(p.size == 3) { "Biçim hatası: $satir" }
                val s = p[0].toInt()
                val a = p[1].toInt()
                require(s in 1..114 && a in 1..ayetSayilari[s - 1]) { "Geçersiz âyet $s:$a" }
                val i = baslangic[s - 1] + a - 1
                require(i == beklenen) { "Sıra hatası $s:$a" }
                val m = p[2].trim()
                require(m.isNotEmpty()) { "Boş meal $s:$a" }
                require(!ARAPCA.containsMatchIn(m)) { "Mealde Arapça yazı $s:$a" }
                sonuc[i] = m
                beklenen++
            }
            require(beklenen == 6236) { "Eksik meal: $beklenen/6236" }
            @Suppress("UNCHECKED_CAST")
            return MealVerisi(sonuc as Array<String>, baslangic)
        }
    }
}
