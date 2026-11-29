package com.atasoyyazilim.kurankerim.ses

import java.util.Locale

/** Kaynak Tanzil kelimesi değiştirilmez; ses eşlemesi ancak aynı ham metinle geçerli. */
object KelimeSesKurali {
    fun kimlik(sure:Int,ayet:Int,sira:Int):String? {
        if(sure !in 1..114 || ayet !in 1..286 || sira !in 1..286)return null
        return String.format(Locale.ROOT,"%03d_%03d_%03d",sure,ayet,sira)
    }
    fun uygun(beklenen:String,kayitMetni:String,kimlik:String,dosya:String):Boolean =
        beklenen.isNotBlank() && beklenen==kayitMetni &&
        kimlik.matches(Regex("[0-9]{3}_[0-9]{3}_[0-9]{3}")) &&
        dosya=="$kimlik.mp3"
}
