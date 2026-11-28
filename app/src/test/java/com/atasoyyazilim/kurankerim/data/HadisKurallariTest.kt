package com.atasoyyazilim.kurankerim.data
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
class HadisKurallariTest {
    private val a=Hadis("a","İman","","İyilik","Kaynak 1","Sahih")
    private val b=Hadis("b","Ahlak","","Güzel söz","Kaynak 2","Sahih")
    @Test fun onayKapisi(){assertFalse(HadisKurallari.goster(false,false));assertTrue(HadisKurallari.goster(false,true));assertTrue(HadisKurallari.goster(true,false));assertFalse(HadisKurallari.onayli("onaylandi","","2026-11-29"));assertTrue(HadisKurallari.onayli("onaylandi","kontrol","2026-11-29"))}
    @Test fun filtre(){assertEquals(listOf(a),HadisKurallari.filtre(listOf(a,b),null,"İYİLİK"));assertEquals(listOf(b),HadisKurallari.filtre(listOf(a,b),"Ahlak","kaynak"));assertTrue(HadisKurallari.filtre(listOf(a,b),"İman","söz").isEmpty())}
    @Test fun gunDegisimi(){val d=LocalDate.of(2026,11,29);val l=listOf(a,b);assertNotEquals(HadisKurallari.gunun(l,listOf("a","b"),d),HadisKurallari.gunun(l,listOf("a","b"),d.plusDays(1)));assertNull(HadisKurallari.gunun(l,listOf("yok"),d))}
}
