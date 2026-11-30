package com.atasoyyazilim.kurankerim.ses

import com.atasoyyazilim.kurankerim.data.MushafVerisi
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class MealSesKurallariTest {
    private fun dosya(yol: String): File {
        val rel = "src/main/assets/$yol"
        return listOf(File(rel), File("app/$rel")).first { it.isFile }
    }
    private val sayilar: List<Int> by lazy {
        dosya("content/quran/quran-uthmani.xml").inputStream().use { m ->
            dosya("content/quran/quran-data.xml").inputStream().use { d -> MushafVerisi.oku(m, d) }
        }.sureler.map { it.ayetSayisi }
    }
    private val sha = "a".repeat(64)
    private fun manifest(adlar: List<String> = MealSesKurallari.tumAdlar(sayilar), kaynak: String = "tr.diyanet", mealSha: String = sha): String {
        val d = JSONObject()
        adlar.forEach { d.put(it, JSONObject().put("sha256", "b".repeat(64)).put("boyut", 1000)) }
        return JSONObject().put("schema", 1).put("kaynak", kaynak).put("meal_sha256", mealSha).put("ses", "tr-TR-AhmetNeural")
            .put("adet", 6236).put("dosyalar", d).toString()
    }

    @Test fun dosyaAdlari() {
        val adlar = MealSesKurallari.tumAdlar(sayilar)
        assertEquals(6236, adlar.size)
        assertEquals(6236, adlar.toSet().size)
        assertEquals("001001.opus", adlar.first())
        assertEquals("114006.opus", adlar.last())
        assertTrue(MealSesKurallari.adGecerli("002286.opus", sayilar))
        assertFalse(MealSesKurallari.adGecerli("002287.opus", sayilar))
        assertFalse(MealSesKurallari.adGecerli("../001001.opus", sayilar))
        assertFalse(MealSesKurallari.adGecerli("115001.opus", sayilar))
    }

    @Test fun manifestKabulVeRed() {
        val m = MealSesKurallari.manifestCoz(manifest(), sha, sayilar)
        assertEquals(6236, m.dosyalar.size)
        assertEquals(6236_000L, m.toplam)
        assertThrows(IllegalArgumentException::class.java) { MealSesKurallari.manifestCoz(manifest(), "c".repeat(64), sayilar) }
        assertThrows(IllegalArgumentException::class.java) { MealSesKurallari.manifestCoz(manifest(kaynak = "tr.yazir"), sha, sayilar) }
        assertThrows(Exception::class.java) { MealSesKurallari.manifestCoz(manifest(MealSesKurallari.tumAdlar(sayilar).drop(1)), sha, sayilar) }
    }

    @Test fun ozetVeBoyut() {
        assertEquals("ab".repeat(32), MealSesKurallari.ozet("sha256:" + "AB".repeat(32)))
        assertNull(MealSesKurallari.ozet("sha1:abc"))
        assertEquals("150 MB", MealSesKurallari.mb(150L * 1048576))
    }

    @Test fun ayetSonuDavranisi() {
        val t = TilavetKurallari.Faz.TILAVET
        val m = TilavetKurallari.Faz.MEAL
        assertEquals(TilavetKurallari.Sonraki.MealCal, TilavetKurallari.ayetSonu(t, true, true, false, false, false))
        assertEquals(TilavetKurallari.Sonraki.SonrakiAyet, TilavetKurallari.ayetSonu(t, true, false, false, false, false))
        assertEquals(TilavetKurallari.Sonraki.SonrakiAyet, TilavetKurallari.ayetSonu(m, true, true, false, false, false))
        assertEquals(TilavetKurallari.Sonraki.Tekrarla, TilavetKurallari.ayetSonu(m, true, true, true, false, false))
        assertEquals(TilavetKurallari.Sonraki.Bitir, TilavetKurallari.ayetSonu(t, false, true, false, true, false))
        assertEquals(TilavetKurallari.Sonraki.Bitir, TilavetKurallari.ayetSonu(t, false, false, false, false, true))
    }

    @Test fun hafizAdresleri() {
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3", Hafiz.ALAFASY.adres(1, 1, 1))
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.husary/262.mp3", Hafiz.HUSARI.adres(262, 2, 255))
        assertEquals("https://everyayah.com/data/Abdul_Basit_Mujawwad_128kbps/002255.mp3", Hafiz.ABDULBASIT.adres(262, 2, 255))
        assertNull(Hafiz.ALAFASY.adres(6237, 114, 7))
        assertEquals(Hafiz.ALAFASY, Hafiz.bul("bilinmeyen"))
        assertEquals(Hafiz.HUSARI, Hafiz.bul("ar.husary"))
    }
}
