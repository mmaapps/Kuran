package com.atasoyyazilim.kurankerim.ses
import org.junit.Assert.*
import org.junit.Test
class TilavetKurallariTest{
    private val sayilar=listOf(7,286)+List(111){1}+5832
    @Test fun ids(){
        assertEquals(1,TilavetKurallari.genelNo(sayilar,1,1))
        assertEquals(8,TilavetKurallari.genelNo(sayilar,2,1))
        assertEquals(6236,TilavetKurallari.genelNo(sayilar,114,5832))
        assertNull(TilavetKurallari.genelNo(sayilar,1,8))
        assertNull(TilavetKurallari.genelNo(listOf(7),1,1))
    }
    @Test fun addresses(){
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3",TilavetKurallari.adres(1))
        assertNull(TilavetKurallari.adres(0))
        assertNull(TilavetKurallari.adres(6237))
    }
}
