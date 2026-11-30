package com.atasoyyazilim.kurankerim.ses
import org.junit.Assert.*
import org.junit.Test
class TurkceSesKuraliTest{
    private fun a(ad:String,kalite:Int,ag:Boolean=false,kurulu:Boolean=true,dil:String="tr")=
        TurkceSesAdayi(ad,dil,"TR",kalite,100,ag,kurulu)
    @Test fun yerelOncelik(){
        val sesler=listOf(a("low",100),a("high",400),a("net",500,true),a("missing",500,false,false),a("wrong",500,false,true,"ar"))
        assertEquals(listOf("high","low"),TurkceSesKurali.sirala(sesler,false).map{it.ad})
        assertEquals(listOf("net","high","low"),TurkceSesKurali.sirala(sesler,true).map{it.ad})
    }
    @Test fun arapcaReddedilir(){
        assertTrue(TurkceSesKurali.uygun("Türkçe açıklama."))
        assertFalse(TurkceSesKurali.uygun("Türkçe بِسْمِ"))
        assertFalse(TurkceSesKurali.uygun("ﷲ"))
        assertFalse(TurkceSesKurali.uygun(" "))
    }
    @Test fun metinKorunur(){
        val x="İlk cümle. İkinci cümle, uzun bir açıklama. Üçüncü cümle."
        val p=TurkceSesKurali.parcalar(x,20)
        assertEquals(x,p.joinToString(""))
        assertTrue(p.all{it.length<=20})
    }
    @Test fun unicodeKorunur(){
        val x="aaaa😀bbbb"
        val p=TurkceSesKurali.parcalar(x,5)
        assertEquals(x,p.joinToString(""))
        assertTrue(p.all{it.length<=5&&!Character.isHighSurrogate(it.last())})
    }
}
