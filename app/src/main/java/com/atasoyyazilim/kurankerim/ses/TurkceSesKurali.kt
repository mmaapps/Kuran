package com.atasoyyazilim.kurankerim.ses

import java.text.BreakIterator
import java.util.Locale

data class TurkceSesAdayi(val ad:String,val dil:String,val ulke:String,val kalite:Int,val gecikme:Int,val ag:Boolean,val kurulu:Boolean)
object TurkceSesKurali {
    fun sirala(adaylar:List<TurkceSesAdayi>,agIzin:Boolean):List<TurkceSesAdayi> =
        adaylar.filter{it.dil=="tr"&&it.kurulu&&(agIzin||!it.ag)}
            .sortedWith(compareByDescending<TurkceSesAdayi>{it.kalite}
                .thenByDescending{it.ulke=="TR"}.thenBy{it.ag}.thenBy{it.gecikme}.thenBy{it.ad})

    /** Reject mixed Arabic too; do not silently omit or alter religious text. */
    fun uygun(metin:String):Boolean {
        if(metin.isBlank()||metin.length>200_000)return false
        var i=0
        while(i<metin.length){
            val cp=metin.codePointAt(i)
            if(Character.UnicodeScript.of(cp)==Character.UnicodeScript.ARABIC ||
                cp in 0x0600..0x06FF || cp in 0x0750..0x077F || cp in 0x0870..0x08FF ||
                cp in 0xFB50..0xFDFF || cp in 0xFE70..0xFEFF || cp in 0x1EE00..0x1EEFF)return false
            i+=Character.charCount(cp)
        }
        return true
    }

    /** Exact text, sentence boundary first; never split a UTF-16 surrogate pair. */
    fun parcalar(metin:String,limit:Int):List<String>{
        require(limit>=2)
        if(!uygun(metin))return emptyList()
        val cumle=BreakIterator.getSentenceInstance(Locale.forLanguageTag("tr-TR")).apply{setText(metin)}
        val sonuc=mutableListOf<String>()
        var bas=0
        while(bas<metin.length){
            var son=minOf(metin.length,bas+limit)
            if(son<metin.length){
                val sinir=cumle.preceding(son+1)
                if(sinir>bas)son=sinir
                else{
                    val bosluk=(son-1 downTo bas+1).firstOrNull{metin[it].isWhitespace()}
                    if(bosluk!=null)son=bosluk+1
                }
                if(son<metin.length&&Character.isHighSurrogate(metin[son-1])&&Character.isLowSurrogate(metin[son]))son--
            }
            check(son>bas)
            sonuc.add(metin.substring(bas,son));bas=son
        }
        return sonuc
    }
}
