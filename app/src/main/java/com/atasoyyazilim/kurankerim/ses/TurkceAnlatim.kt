package com.atasoyyazilim.kurankerim.ses

import com.atasoyyazilim.kurankerim.data.Dua
import com.atasoyyazilim.kurankerim.data.DuaKurallari
import com.atasoyyazilim.kurankerim.data.Esma
import com.atasoyyazilim.kurankerim.data.Hadis
import com.atasoyyazilim.kurankerim.data.IlmihalBolumu
import com.atasoyyazilim.kurankerim.data.NamazAdimi

/** Ekranların okuduğu Türkçe bölümler. scripts/turkce_ses_uret.py ham_bolumler() ile birebir aynı alanlar. */
object TurkceAnlatim {
    fun hadis(h:Hadis)=listOf(h.turkce,h.kaynak)
    fun esma(e:Esma)=listOf(e.okunus,e.anlam)
    fun dua(d:Dua)=DuaKurallari.sesliBolumler(d)
    fun namaz(a:NamazAdimi)=listOf(a.aciklama)
    fun ilmihal(b:IlmihalBolumu)=listOf(b.baslik)+b.maddeler
}
