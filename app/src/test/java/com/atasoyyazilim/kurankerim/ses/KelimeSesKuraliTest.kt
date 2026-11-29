package com.atasoyyazilim.kurankerim.ses
import org.junit.Assert.*
import org.junit.Test
class KelimeSesKuraliTest {
    @Test fun id(){assertEquals("001_001_002",KelimeSesKurali.kimlik(1,1,2));assertNull(KelimeSesKurali.kimlik(0,1,2));assertNull(KelimeSesKurali.kimlik(1,1,0))}
    @Test fun ayniMetin(){assertTrue(KelimeSesKurali.uygun("اللَّهِ","اللَّهِ","001_001_002","001_001_002.mp3"))}
    @Test fun yanlisEslesme(){assertFalse(KelimeSesKurali.uygun("اللَّهِ","بِسْمِ","001_001_002","001_001_002.mp3"));assertFalse(KelimeSesKurali.uygun("اللَّهِ","اللَّهِ","001_001_002","../001_001_002.mp3"))}
}
