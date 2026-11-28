package com.atasoyyazilim.kurankerim.data
import org.junit.Assert.*
import org.junit.Test
class KazaDurumuTest{
    @Test fun bos(){val d=KazaDurumu();assertEquals(0L,d.toplam);assertEquals(d,d.degistir(0,false));assertFalse(d.hatirlatma)}
    @Test fun azalt(){val d=KazaDurumu().ayarla(0,40).degistir(0,false);assertEquals(39L,d.toplam);assertEquals(1,d.bugun)}
    @Test fun duzelt(){val d=KazaDurumu().ayarla(5,30).degistir(5,true).ayarla(5,8);assertEquals(8L,d.toplam);assertEquals(0,d.bugun)}
    @Test fun gunDegisimi(){val d=KazaDurumu().gun("a").ayarla(2,3).degistir(2,false).gun("b");assertEquals(2L,d.toplam);assertEquals(0,d.bugun)}
    @Test fun sinir(){val d=KazaDurumu().ayarla(1,Int.MAX_VALUE).degistir(1,true);assertEquals(KazaDurumu.MAX,d.sayaclar[1]);assertEquals(0,d.ayarla(1,-1).sayaclar[1])}
}
