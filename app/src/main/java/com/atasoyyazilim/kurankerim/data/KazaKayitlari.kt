package com.atasoyyazilim.kurankerim.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

object KazaKayitlari{
    private val _degisim=MutableStateFlow(0L)
    val degisim=_degisim.asStateFlow()
    private fun sp(c:Context)=c.getSharedPreferences("kaza_takibi",Context.MODE_PRIVATE)
    @Synchronized fun oku(c:Context):KazaDurumu{
        val p=sp(c)
        return KazaDurumu(List(6){p.getInt("sayac_$it",0).coerceIn(0,KazaDurumu.MAX)},p.getString("tarih","").orEmpty(),p.getInt("bugun",0).coerceAtLeast(0),p.getBoolean("hatirlatma",false)).gun(LocalDate.now().toString())
    }
    @Synchronized private fun guncelle(c:Context,f:(KazaDurumu)->KazaDurumu){
        val d=f(oku(c))
        sp(c).edit().apply{
            d.sayaclar.forEachIndexed{i,n->putInt("sayac_$i",n)}
            putString("tarih",d.tarih);putInt("bugun",d.bugun);putBoolean("hatirlatma",d.hatirlatma)
        }.apply()
        _degisim.value++
    }
    fun degistir(c:Context,i:Int,artis:Boolean)=guncelle(c){it.degistir(i,artis)}
    fun ayarla(c:Context,i:Int,n:Int)=guncelle(c){it.ayarla(i,n)}
    fun hatirlat(c:Context,acik:Boolean)=guncelle(c){it.copy(hatirlatma=acik)}
    @Synchronized fun bildirimUygun(c:Context,vakit:String,zaman:Long,simdi:Long):Boolean{
        val d=oku(c)
        if(!d.hatirlatma||d.toplam==0L||simdi-zaman !in 0L..1800000L)return false
        val p=sp(c)
        val key="son_bildirim_$vakit"
        if(p.getLong(key,0L)>=zaman)return false
        p.edit().putLong(key,zaman).apply()
        return true
    }
}
