package com.atasoyyazilim.kurankerim.data
import org.junit.Assert.*
import org.junit.Test
class HatimDurumuTest {
    @Test fun bos(){val d=HatimDurumu();assertEquals(0,d.yuzde);assertEquals(121,d.kalanGun)}
    @Test fun hedef(){val d=HatimDurumu(setOf(1,2,3,4,5),20);assertEquals(30,d.kalanGun);assertEquals(5,d.sayi)}
    @Test fun tamam(){val d=HatimDurumu((1..604).toSet());assertEquals(100,d.yuzde);assertEquals(0,d.kalanGun);assertTrue(d.tamamlandi(setOf(1,604)));assertFalse(d.tamamlandi(emptySet()))}
    @Test fun kirliKayit(){val d=HatimDurumu.oku(setOf("1","604","0","605","hata"),3);assertEquals(setOf(1,604),d.okunan);assertEquals(5,d.hedef);assertFalse(d.tamamlandi(setOf(1,2)))}
}
