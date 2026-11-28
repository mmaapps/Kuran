package com.atasoyyazilim.kurankerim.data

import java.time.LocalDate
import java.util.Locale

object HadisKurallari {
    val konular=listOf("İman","İbadet","Ahlak","Aile")
    private val tr=Locale("tr","TR")
    fun onayli(durum:String,kontrolEden:String,tarih:String):Boolean =
        durum=="onaylandi" && kontrolEden.isNotBlank() &&
            runCatching{LocalDate.parse(tarih)}.isSuccess
    fun goster(onay:Boolean,debug:Boolean)=onay||debug
    fun filtre(liste:List<Hadis>,konu:String?,arama:String):List<Hadis>{
        val q=arama.trim().lowercase(tr)
        return liste.filter{h->
            (konu==null||h.kategori==konu) &&
            (q.isEmpty()||listOf(h.turkce,h.arapca,h.kaynak,h.kategori,h.derece).any{it.lowercase(tr).contains(q)})
        }
    }
    fun gunun(liste:List<Hadis>,sira:List<String>,gun:LocalDate):Hadis? {
        val sirali=sira.distinct().mapNotNull{id->liste.firstOrNull{it.id==id}}
        if(sirali.isEmpty())return null
        return sirali[Math.floorMod(gun.toEpochDay(),sirali.size.toLong()).toInt()]
    }
}
