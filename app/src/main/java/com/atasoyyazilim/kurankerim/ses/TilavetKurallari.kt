package com.atasoyyazilim.kurankerim.ses

object TilavetKurallari {
    fun genelNo(ayetSayilari:List<Int>,sure:Int,ayet:Int):Int?{
        if(ayetSayilari.size!=114||ayetSayilari.any{it<=0}||ayetSayilari.sum()!=6236)return null
        if(sure !in 1..114||ayet !in 1..ayetSayilari[sure-1])return null
        return ayetSayilari.take(sure-1).sum()+ayet
    }
    fun adres(no:Int):String?=no.takeIf{it in 1..6236}?.let{"https://cdn.islamic.network/quran/audio/128/ar.alafasy/$it.mp3"}
}
