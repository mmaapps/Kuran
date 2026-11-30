package com.atasoyyazilim.kurankerim.data

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class MealVerisiTest {
    private fun dosya(yol: String): File {
        val rel = "src/main/assets/$yol"
        return listOf(File(rel), File("app/$rel")).first { it.isFile }
    }
    private val sayilar: List<Int> by lazy {
        dosya("content/quran/quran-uthmani.xml").inputStream().use { m ->
            dosya("content/quran/quran-data.xml").inputStream().use { d -> MushafVerisi.oku(m, d) }
        }.sureler.map { it.ayetSayisi }
    }
    private fun sha(f: File) = MessageDigest.getInstance("SHA-256").digest(f.readBytes()).joinToString("") { "%02x".format(it) }

    @Test fun pinliTanzilDosyalari() {
        assertEquals("a9be7b4f291d8cf6f72dbd22dbc4b58f4716c137e56dbdc562aee3fc8c4bc4af", sha(dosya("content/meal/tr.diyanet.txt")))
        assertEquals("4c9a6bea6a1a093dde296c60fe22b7c5c06cdaedf808fb052c0589bd9910f926", sha(dosya("content/meal/tr.yazir.txt")))
    }

    @Test fun butunMealler6236Ayet() {
        for (k in MealKaynagi.entries.filter { it.hazir }) {
            val m = dosya(k.dosya!!).inputStream().use { MealVerisi.oku(it, sayilar) }
            assertEquals(6236, m.adet)
            assertNotNull(m.meal(114, 6))
            assertNull(m.meal(114, 7))
            assertNull(m.meal(1, 0))
        }
        val d = dosya("content/meal/tr.diyanet.txt").inputStream().use { MealVerisi.oku(it, sayilar) }
        assertEquals("Hamd, Alemlerin Rabbi Allah'a mahsustur.", d.meal(1, 2))
        assertTrue(d.meal(2, 255)!!.startsWith("Allah"))
        // Birlikte çevrilmiş ardışık âyetler (Python meal_kaynak.gruplar ile aynı kural).
        assertEquals(26..27, d.grup(2, 26))
        assertEquals(26..27, d.grup(2, 27))
        assertEquals(2..2, d.grup(1, 2))
        assertEquals(1..1, d.grup(3, 1))
    }

    @Test fun eksikSiraHatasiVeArapcaReddedilir() {
        val tam = dosya("content/meal/tr.diyanet.txt").readText()
        val satirlar = tam.split('\n').filter { it.isNotBlank() && !it.startsWith("#") }
        assertThrows(IllegalArgumentException::class.java) { MealVerisi.coz(satirlar.drop(1).joinToString("\n"), sayilar) }
        assertThrows(IllegalArgumentException::class.java) { MealVerisi.coz(satirlar.dropLast(1).joinToString("\n"), sayilar) }
        val ters = listOf(satirlar[1], satirlar[0]) + satirlar.drop(2)
        assertThrows(IllegalArgumentException::class.java) { MealVerisi.coz(ters.joinToString("\n"), sayilar) }
        val arapca = listOf("1|1|بسم الله") + satirlar.drop(1)
        assertThrows(IllegalArgumentException::class.java) { MealVerisi.coz(arapca.joinToString("\n"), sayilar) }
        val bos = listOf("1|1| ") + satirlar.drop(1)
        assertThrows(IllegalArgumentException::class.java) { MealVerisi.coz(bos.joinToString("\n"), sayilar) }
    }

    @Test fun varsayilanDiyanetVeBilmenSecilemez() {
        assertEquals(MealKaynagi.DIYANET, MealKaynagi.bul(null))
        assertEquals(MealKaynagi.DIYANET, MealKaynagi.bul("tr.bilmen"))
        assertEquals(MealKaynagi.ELMALILI, MealKaynagi.bul("tr.yazir"))
    }

    @Test fun sureAdlari114() {
        assertEquals(114, SureAdlari.liste.size)
        assertEquals(114, SureAdlari.liste.toSet().size)
        assertEquals("Fâtiha", SureAdlari.ad(1))
        assertEquals("Nâs", SureAdlari.ad(114))
        assertEquals("ihlas", SureAdlari.sade("İhlâs"))
    }
}
